package controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import dao.CitaDAO;
import service.*;
import java.time.*;
import java.util.concurrent.Callable;
import util.AlertUtil;

/**
 * Controla la agenda, selección de horarios y acciones sobre citas.
 */
public class CitasController {

    private final CitaService service = new CitaService();
    private final SeleccionAtencion seleccion = new SeleccionAtencion();
    @FXML
    private TableView<CitaDAO.Fila> tabla;
    @FXML
    private DatePicker fecha;
    @FXML
    private ComboBox<LocalTime> hora;
    @FXML
    private CheckBox filtro;
    @FXML
    private VBox formulario;
    private boolean cargando;

    public Pane vista() {
        return VistaFXML.cargar(this, "citas");
    }

    @FXML
    private void initialize() {
        formulario.getChildren().add(seleccion.vista());
        fecha.setValue(LocalDate.now());
        TablaUtil.columna(tabla, "Inicio", v -> v.inicio().toString());
        TablaUtil.columna(tabla, "Fin", v -> v.fin().toString());
        TablaUtil.columna(tabla, "Cliente", CitaDAO.Fila::cliente);
        TablaUtil.columna(tabla, "Barbero", CitaDAO.Fila::barbero);
        TablaUtil.columna(tabla, "Estado", v -> v.estado().name());
        TablaUtil.columna(tabla, "Total", v -> v.total().toString());
        TablaUtil.columna(tabla, "Motivo", v -> v.motivo() == null ? "" : v.motivo());
        fecha.setOnAction(e -> {
            hora.getItems().clear();
            listarSeguro();
        });
        seleccion.items.getSelectionModel().getSelectedItems().addListener((javafx.collections.ListChangeListener<model.ItemServicio>) cambio -> hora.getItems().clear());
        filtro.setOnAction(e -> listarSeguro());
        seleccion.barbero.setOnAction(e -> {
            hora.getItems().clear();
            listarSeguro();
        });
    }

    @FXML
    private void actualizar() {
        OperacionVista.ejecutar(tabla, prepararCarga());
    }

    @FXML
    private void disponibles() {
        TablaUtil.hacer(() -> {
            var b = seleccion.barbero.getValue();
            var dia = fecha.getValue();
            if (b == null || dia == null) {
                throw new IllegalArgumentException("Seleccione fecha y barbero.");
            }
            int min = seleccion.servicios().stream().mapToInt(model.ItemServicio::getDuracion).sum();
            hora.getItems().clear();
            OperacionVista.ejecutar(tabla, () -> {
                var horas = new AgendaService().disponibles(b, dia, min);
                return () -> {
                    hora.getItems().setAll(horas);
                    if (horas.isEmpty()) {
                        AlertUtil.error(new IllegalArgumentException("No hay horarios disponibles; revise los servicios y la fecha."));
                    } else {
                        hora.getSelectionModel().selectFirst();
                    }
                };
            });
        });
    }

    @FXML
    private void agendar() {
        TablaUtil.hacer(() -> {
            seleccion.validar();
            var h = hora.getValue();
            var dia = fecha.getValue();
            if (h == null || dia == null) {
                throw new IllegalArgumentException("Seleccione horario y fecha.");
            }
            var cl = seleccion.cliente.getValue();
            var b = seleccion.barbero.getValue();
            var servicios = seleccion.servicios();
            OperacionVista.guardar(tabla, () -> service.agendar(cl, b, dia, h, servicios), prepararLista(dia, idFiltro()), () -> hora.getItems().clear());
        });
    }

    @FXML
    private void atender() {
        TablaUtil.hacer(() -> {
            var fila = elegida();
            OperacionVista.guardar(tabla, () -> new AtencionService().atenderCita(fila.codigo()), prepararLista(fecha.getValue(), idFiltro()), () -> {
            });
        });
    }

    @FXML
    private void falta() {
        TablaUtil.hacer(() -> {
            var fila = elegida();
            OperacionVista.guardar(tabla, () -> service.inasistencia(fila.codigo()), prepararLista(fecha.getValue(), idFiltro()), () -> {
            });
        });
    }

    @FXML
    private void cancelar() {
        TablaUtil.hacer(() -> {
            var fila = elegida();
            TextInputDialog d = new TextInputDialog();
            d.setHeaderText("Motivo de cancelación");
            var motivo = d.showAndWait();
            if (motivo.isPresent()) {
                OperacionVista.guardar(tabla, () -> service.cancelar(fila.codigo(), motivo.get()), prepararLista(fecha.getValue(), idFiltro()), () -> {
                });
            }
        });
    }

    @FXML
    private void reprogramar() {
        TablaUtil.hacer(() -> {
            var fila = elegida();
            TextInputDialog d = new TextInputDialog(fila.fecha() + " " + fila.inicio());
            d.setHeaderText("Nueva fecha y hora (AAAA-MM-DD HH:mm)");
            var valor = d.showAndWait();
            if (valor.isPresent()) {
                var dt = util.ValidadorUtil.leerFechaHora(valor.get().trim().replace(' ', 'T'));
                OperacionVista.guardar(tabla, () -> service.reprogramar(fila, dt.toLocalDate(), dt.toLocalTime()), prepararLista(dt.toLocalDate(), idFiltro()), () -> {
                    cargando = true;
                    try {
                        fecha.setValue(dt.toLocalDate());
                        hora.getItems().clear();
                    } finally {
                        cargando = false;
                    }
                });
            }
        });
    }

    private String idFiltro() {
        return filtro.isSelected() && seleccion.barbero.getValue() != null ? seleccion.barbero.getValue().getCodigo() : null;
    }

    private Callable<Runnable> prepararLista(LocalDate dia, String id) {
        return () -> {
            var filas = dia == null ? java.util.List.<CitaDAO.Fila>of() : service.listar(dia, id);
            return () -> tabla.getItems().setAll(filas);
        };
    }

    private void listarSeguro() {
        if (!cargando) {
            OperacionVista.ejecutar(tabla, prepararLista(fecha.getValue(), idFiltro()));
        }
    }

    private CitaDAO.Fila elegida() {
        return TablaUtil.elegido(tabla);
    }

    public Callable<Runnable> prepararCarga() {
        var dia = fecha.getValue();
        String id = idFiltro();
        var consulta = seleccion.cliente.consultaSeleccionada();
        return () -> {
            var datos = SeleccionAtencion.consultar();
            var cliente = consulta == null ? null : consulta.buscar();
            var filas = dia == null ? java.util.List.<CitaDAO.Fila>of() : service.listar(dia, datos.barberos().stream().anyMatch(b -> b.getCodigo().equals(id)) ? id : null);
            return () -> {
                cargando = true;
                try {
                    seleccion.aplicar(datos);
                    if (consulta != null) {
                        seleccion.cliente.aplicarResultado(cliente);
                    }
                    hora.getItems().clear();
                    tabla.getItems().setAll(filas);
                } finally {
                    cargando = false;
                }
            };
        };
    }
}
