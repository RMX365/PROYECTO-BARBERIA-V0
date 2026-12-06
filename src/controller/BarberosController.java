package controller;

import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.time.LocalTime;
import java.util.UUID;
import model.Barbero;
import service.BarberoService;
import util.AlertUtil;

/**
 * Controla el formulario y listado de barberos y sus horarios.
 */
public class BarberosController {

    private final BarberoService service = new BarberoService();
    @javafx.fxml.FXML
    private TableView<Barbero> tabla;
    @javafx.fxml.FXML
    private VBox formulario;
    @javafx.fxml.FXML
    private Button actualizar, nuevo, guardar;
    private final FormularioPersona form = new FormularioPersona();
    private final TextField inicio = new TextField("09:00"), fin = new TextField("21:00");
    private Barbero seleccionado;

    public Parent vista() {
        return VistaFXML.cargar(this, "barberos");
    }

    @javafx.fxml.FXML
    private void initialize() {
        columna("Nombre", Barbero::obtenerNombreCompleto);
        columna("Documento", Barbero::getNumeroDocumento);
        columna("Horario", b -> b.getHoraInicio() + " – " + b.getHoraFin());
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        form.addRow(6, new Label("Inicio (HH:mm)"), inicio);
        form.addRow(7, new Label("Fin (HH:mm)"), fin);
        tabla.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            seleccionado = b;
            form.cargar(b);
            inicio.setText(b == null ? "09:00" : b.getHoraInicio().toString());
            fin.setText(b == null ? "21:00" : b.getHoraFin().toString());
        });
        formulario.getChildren().add(form);
        actualizar.setOnAction(e -> OperacionVista.ejecutar(tabla, prepararCarga()));
        nuevo.setOnAction(e -> {
            tabla.getSelectionModel().clearSelection();
            seleccionado = null;
            form.cargar(null);
            inicio.setText("09:00");
            fin.setText("21:00");
        });
        guardar.setOnAction(e -> {
            try {
                Barbero b = new Barbero(seleccionado == null ? UUID.randomUUID().toString() : seleccionado.getCodigo(), form.tipo.getValue(), form.doc.getText(), form.nombres.getText(), form.paterno.getText(), form.materno.getText(), form.celular.getText(), seleccionado == null || seleccionado.isActivo(), util.ValidadorUtil.leerHora(inicio.getText(), "Hora de inicio"), util.ValidadorUtil.leerHora(fin.getText(), "Hora de fin"));
                boolean nuevoRegistro = seleccionado == null;
                var refresco = prepararCarga();
                OperacionVista.guardar(guardar, () -> service.guardar(b, nuevoRegistro), refresco, () -> {
                    tabla.getSelectionModel().clearSelection();
                    seleccionado = null;
                    form.cargar(null);
                });
            } catch (Exception ex) {
                AlertUtil.error(ex);
            }
        });

    }

    private void columna(String titulo, java.util.function.Function<Barbero, String> f) {
        TablaUtil.columna(tabla, titulo, f);
    }

    public java.util.concurrent.Callable<Runnable> prepararCarga() {
        return () -> {
            var filas = service.listar();
            return () -> {
                tabla.getItems().setAll(filas);
                tabla.getSelectionModel().clearSelection();
                seleccionado = null;
                form.cargar(null);
            };
        };
    }
}
