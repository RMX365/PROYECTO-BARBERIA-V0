package controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import dao.AtencionDAO;
import model.enums.MetodoPago;
import service.AtencionService;
import service.DescuentoFidelidadService;
import util.AlertUtil;
import java.util.concurrent.Callable;

/**
 * Coordina registro, cobro, fidelización, historial y ticket desde la vista de atenciones.
 */
public class AtencionesController {

    private final AtencionService service = new AtencionService();
    private final DescuentoFidelidadService fidelidad = new DescuentoFidelidadService();
    private final SeleccionAtencion seleccion = new SeleccionAtencion();
    @FXML
    private TableView<AtencionDAO.Fila> tabla;
    @FXML
    private CheckBox historial, descuento;
    @FXML
    private ComboBox<MetodoPago> metodo;
    @FXML
    private Label aviso, avisoPago;
    @FXML
    private VBox formulario;
    private boolean cargando;

    public Pane vista() {
        return VistaFXML.cargar(this, "atenciones");
    }

    @FXML
    private void initialize() {
        formulario.getChildren().add(seleccion.vista());
        TablaUtil.columna(tabla, "Fecha", v -> v.fecha().toString());
        TablaUtil.columna(tabla, "Cliente", AtencionDAO.Fila::cliente);
        TablaUtil.columna(tabla, "Barbero", AtencionDAO.Fila::barbero);
        TablaUtil.columna(tabla, "Servicios", AtencionDAO.Fila::servicios);
        TablaUtil.columna(tabla, "Descuento", v -> v.descuento().toPlainString());
        TablaUtil.columna(tabla, "Total", v -> v.total().toString());
        TablaUtil.columna(tabla, "Pago", v -> v.pagada() ? v.metodo() : "Pendiente");
        metodo.getItems().setAll(MetodoPago.values());
        historial.setOnAction(e -> listarSeguro());
        seleccion.cliente.alCambiar(this::invalidarCliente, this::listarSeguro);
        limpiarDescuento();
        tabla.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> actualizarDescuento(b));
    }

    @FXML
    private void actualizar() {
        OperacionVista.ejecutar(tabla, prepararCarga());
    }

    @FXML
    private void registrar() {
        TablaUtil.hacer(() -> {
            seleccion.validar();
            var c = seleccion.cliente.getValue();
            var b = seleccion.barbero.getValue();
            var items = seleccion.servicios();
            OperacionVista.guardar(tabla, () -> service.registrar(c, b, items), prepararLista(), () -> seleccion.items.getSelectionModel().clearSelection());
        });
    }

    @FXML
    private void pagar() {
        TablaUtil.hacer(() -> {
            var f = TablaUtil.elegido(tabla);
            var m = metodo.getValue();
            boolean aplicar = descuento.isSelected();
            if (m == null || f.pagada()) {
                throw new IllegalArgumentException("Seleccione una atención pendiente y un método de pago.");
            }
            OperacionVista.guardar(tabla, () -> service.pagar(f.codigo(), m, aplicar), prepararCarga(), () -> {
                tabla.getSelectionModel().clearSelection();
                limpiarDescuento();
            });
        });
    }

    @FXML
    private void ticket() {
        TablaUtil.hacer(() -> {
            var id = TablaUtil.elegido(tabla).codigo();
            OperacionVista.ejecutar(tabla, () -> {
                var texto = service.ticket(id);
                return () -> TablaUtil.hacer(() -> mostrarTicket(texto));
            });
        });
    }

    @FXML
    private void cambiarBarbero() {
        TablaUtil.hacer(() -> {
            var fila = TablaUtil.elegido(tabla);
            if (fila.pagada()) {
                throw new IllegalStateException("La atención ya fue pagada.");
            }
            OperacionVista.ejecutar(tabla, () -> {
                var barberos = new service.BarberoService().listar().stream().filter(model.Barbero::isActivo).toList();
                return () -> TablaUtil.hacer(() -> {
                    if (barberos.isEmpty()) {
                        throw new IllegalStateException("No hay barberos activos.");
                    }
                    ChoiceDialog<model.Barbero> d = new ChoiceDialog<>(barberos.get(0), barberos);
                    d.setTitle("Cambiar barbero");
                    d.setHeaderText("Seleccione al barbero que realizó la atención");
                    var elegido = d.showAndWait();
                    if (elegido.isPresent() && AlertUtil.confirmar("¿Cambiar el barbero de la atención pendiente?")) {
                        OperacionVista.guardar(tabla, () -> service.cambiarBarbero(fila.codigo(), elegido.get().getCodigo()), prepararLista(), () -> {
                        });
                    }
                });
            });
        });
    }

    private void invalidarCliente() {
        aviso.setText("");
        if (historial.isSelected()) {
            tabla.getSelectionModel().clearSelection();
            tabla.getItems().clear();
            limpiarDescuento();
        }
    }

    private void listarSeguro() {
        if (!cargando) {
            OperacionVista.ejecutar(tabla, prepararLista());
        }
    }

    private void limpiarDescuento() {
        descuento.setSelected(false);
        descuento.setDisable(true);
        avisoPago.setText("");
    }

    private void actualizarDescuento(AtencionDAO.Fila f) {
        limpiarDescuento();
        if (cargando || f == null || f.pagada()) {
            return;
        }
        OperacionVista.ejecutar(tabla, () -> {
            var e = fidelidad.estado(f.clienteCodigo());
            return () -> {
                if (tabla.getSelectionModel().getSelectedItem() == f && e.disponible()) {
                    descuento.setDisable(false);
                    avisoPago.setText("Descuento disponible: S/ " + e.regla().calcularMonto(f.total()) + " (" + e.regla().porcentaje() + "%).");
                }
            };
        });
    }

    private Callable<Runnable> prepararLista() {
        var c = seleccion.cliente.getValue();
        String id = c == null ? null : c.getCodigo();
        boolean fil = historial.isSelected();
        return () -> {
            var filas = fil && id == null ? java.util.List.<AtencionDAO.Fila>of() : service.listar(fil ? id : null);
            var estado = id == null ? null : fidelidad.estado(id);
            return () -> {
                cargando = true;
                try {
                    tabla.getSelectionModel().clearSelection();
                    tabla.getItems().setAll(filas);
                    limpiarDescuento();
                    mostrarAviso(estado);
                } finally {
                    cargando = false;
                }
            };
        };
    }

    private void mostrarAviso(dao.DescuentoFidelidadDAO.Estado estado) {
        aviso.setText(estado == null ? "" : "Visitas pagadas: " + estado.visitas() + (estado.disponible() ? " · Descuento disponible: " + estado.regla().porcentaje() + "%" : ""));
    }

    public Callable<Runnable> prepararCarga() {
        var consulta = seleccion.cliente.consultaSeleccionada();
        boolean fil = historial.isSelected();
        return () -> {
            var datos = SeleccionAtencion.consultar();
            var cliente = consulta == null ? null : consulta.buscar();
            String id = cliente == null ? null : cliente.getCodigo();
            var filas = fil && id == null ? java.util.List.<AtencionDAO.Fila>of() : service.listar(fil ? id : null);
            var estado = id == null ? null : fidelidad.estado(id);
            return () -> {
                cargando = true;
                try {
                    seleccion.aplicar(datos);
                    if (consulta != null) {
                        seleccion.cliente.aplicarResultado(cliente);
                    }
                    tabla.getSelectionModel().clearSelection();
                    tabla.getItems().setAll(filas);
                    limpiarDescuento();
                    mostrarAviso(estado);
                } finally {
                    cargando = false;
                }
            };
        };
    }

    private void mostrarTicket(String texto) throws Exception {
        TextArea area = new TextArea(texto);
        area.setEditable(false);
        area.setPrefColumnCount(48);
        area.setPrefRowCount(18);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Ticket de atención");
        dialog.getDialogPane().setContent(area);
        ButtonType guardar = new ButtonType("Guardar TXT", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(guardar, ButtonType.CLOSE);
        if (dialog.showAndWait().orElse(ButtonType.CLOSE) == guardar) {
            javafx.stage.FileChooser fc = new javafx.stage.FileChooser();
            fc.setInitialFileName("ticket.txt");
            fc.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("Texto", "*.txt"));
            java.io.File f = fc.showSaveDialog(tabla.getScene().getWindow());
            if (f != null) {
                java.nio.file.Files.writeString(f.toPath(), texto, java.nio.charset.StandardCharsets.UTF_8);
            }
        }
    }
}
