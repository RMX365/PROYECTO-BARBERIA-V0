package controller;

import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.time.LocalDate;
import java.util.UUID;
import model.Cliente;
import service.ClienteService;
import util.AlertUtil;

/**
 * Gestiona el listado, formulario, estado lógico e historial de clientes.
 */
public class ClientesController {

    private final ClienteService service = new ClienteService();
    @javafx.fxml.FXML
    private TableView<Cliente> tabla;
    @javafx.fxml.FXML
    private TextField buscar;
    private final FormularioPersona form = new FormularioPersona();
    private Cliente seleccionado;
    @javafx.fxml.FXML
    private CheckBox mostrarInactivos;
    @javafx.fxml.FXML
    private VBox formulario;
    @javafx.fxml.FXML
    private Button consultar, nuevo, guardar, desactivar, reactivar, historial;

    public Parent vista() {
        return VistaFXML.cargar(this, "clientes");
    }

    @javafx.fxml.FXML
    private void initialize() {
        formulario.getChildren().add(form);
        columna("Nombre", Cliente::obtenerNombreCompleto);
        columna("Documento", Cliente::getNumeroDocumento);
        columna("Celular", Cliente::getCelular);
        columna("Visitas", c -> "" + c.getVisitas());
        columna("Estado", c -> c.isActivo() ? "Activo" : "Inactivo");
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabla.getColumns().get(0).setPrefWidth(220);
        tabla.getColumns().get(1).setPrefWidth(105);
        tabla.getColumns().get(2).setPrefWidth(105);
        tabla.getColumns().get(3).setPrefWidth(65);
        tabla.getColumns().get(4).setPrefWidth(80);
        tabla.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            seleccionado = b;
            form.cargar(b);
        });
        mostrarInactivos.setOnAction(e -> cargar());
        buscar.setPromptText("Nombre o documento");
        consultar.setOnAction(e -> cargar());
        buscar.setOnAction(e -> cargar());
        nuevo.setOnAction(e -> {
            tabla.getSelectionModel().clearSelection();
            seleccionado = null;
            form.cargar(null);
        });
        // Evento Guardar: construye Cliente (el constructor valida) y delega: OperacionVista -> service -> dao.
        guardar.setOnAction(e -> {
            try {
                Cliente c = new Cliente(seleccionado == null ? UUID.randomUUID().toString() : seleccionado.getCodigo(), form.tipo.getValue(), form.doc.getText(), form.nombres.getText(), form.paterno.getText(), form.materno.getText(), form.celular.getText(), seleccionado == null || seleccionado.isActivo(), seleccionado == null ? 0 : seleccionado.getVisitas(), seleccionado == null ? LocalDate.now() : seleccionado.getFechaRegistro());
                boolean nuevoRegistro = seleccionado == null;
                var refresco = prepararCarga();
                OperacionVista.guardar(guardar, () -> service.guardar(c, nuevoRegistro), refresco, this::limpiar);
            } catch (Exception ex) {
                AlertUtil.error(ex);
            }
        });
        desactivar.setOnAction(e -> {
            if (seleccionado != null && AlertUtil.confirmar("¿Desactivar cliente sin eliminar sus datos?"))try {
                String id = seleccionado.getCodigo();
                var refresco = prepararCarga();
                OperacionVista.guardar(desactivar, () -> service.desactivar(id), refresco, this::limpiar);
            } catch (Exception ex) {
                AlertUtil.error(ex);
            }
        });
        reactivar.disableProperty().bind(javafx.beans.binding.Bindings.createBooleanBinding(() -> {
            Cliente c = tabla.getSelectionModel().getSelectedItem();
            return c == null || c.isActivo();
        }, tabla.getSelectionModel().selectedItemProperty()));
        desactivar.disableProperty().bind(javafx.beans.binding.Bindings.createBooleanBinding(() -> {
            Cliente c = tabla.getSelectionModel().getSelectedItem();
            return c == null || !c.isActivo();
        }, tabla.getSelectionModel().selectedItemProperty()));
        reactivar.setOnAction(e -> {
            if (seleccionado != null && !seleccionado.isActivo() && AlertUtil.confirmar("¿Reactivar cliente conservando su historial?"))try {
                String id = seleccionado.getCodigo();
                var refresco = prepararCarga();
                OperacionVista.guardar(reactivar, () -> service.reactivar(id), refresco, this::limpiar);
            } catch (Exception ex) {
                AlertUtil.error(ex);
            }
        });
        historial.setOnAction(e -> {
            if (seleccionado != null)try {
                var cliente = seleccionado;
                OperacionVista.ejecutar(historial, () -> {
                    var filas = new service.AtencionService().listar(cliente.getCodigo());
                    return () -> mostrarHistorial(cliente, filas);
                });
            } catch (Exception ex) {
                AlertUtil.error(ex);
            }
        });

    }

    private void limpiar() {
        tabla.getSelectionModel().clearSelection();
        seleccionado = null;
        form.cargar(null);
    }

    private void columna(String titulo, java.util.function.Function<Cliente, String> f) {
        TablaUtil.columna(tabla, titulo, f);
    }

    public void cargar() {
        OperacionVista.ejecutar(tabla, prepararCarga());
    }

    public java.util.concurrent.Callable<Runnable> prepararCarga() {
        var texto = buscar.getText();
        boolean todos = mostrarInactivos.isSelected();
        return () -> {
            var filas = service.buscar(texto).stream().filter(c -> todos || c.isActivo()).toList();
            return () -> {
                tabla.getItems().setAll(filas);
                tabla.getSelectionModel().clearSelection();
                seleccionado = null;
                form.cargar(null);
            };
        };
    }

    private void mostrarHistorial(Cliente cliente, java.util.List<dao.AtencionDAO.Fila> filas) {
        TableView<dao.AtencionDAO.Fila> t = new TableView<>();
        TablaUtil.columna(t, "Fecha", f -> f.fecha().toString());
        TablaUtil.columna(t, "Barbero", dao.AtencionDAO.Fila::barbero);
        TablaUtil.columna(t, "Servicios", dao.AtencionDAO.Fila::servicios);
        TablaUtil.columna(t, "Total S/", f -> f.total().toPlainString());
        TablaUtil.columna(t, "Pago", f -> f.pagada() ? f.metodo() : "Pendiente");
        t.getItems().setAll(filas);
        t.setPrefSize(760, 360);
        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("Historial · " + cliente.obtenerNombreCompleto());
        d.getDialogPane().setContent(t);
        d.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        d.showAndWait();
    }
}
