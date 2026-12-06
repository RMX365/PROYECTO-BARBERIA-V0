package controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.Pane;
import java.time.LocalDate;
import java.util.concurrent.Callable;
import dao.CitaDAO;
import service.CitaService;
import util.SessionManager;

/**
 * Presenta la agenda personal del barbero según la sesión.
 */
public class AgendaBarberoController {

    @FXML
    private TableView<CitaDAO.Fila> tabla;
    @FXML
    private DatePicker fecha;

    public Pane vista() {
        return VistaFXML.cargar(this, "agenda_barbero");
    }

    @FXML
    private void initialize() {
        fecha.setValue(LocalDate.now());
        TablaUtil.columna(tabla, "Inicio", f -> f.inicio().toString());
        TablaUtil.columna(tabla, "Fin", f -> f.fin().toString());
        TablaUtil.columna(tabla, "Cliente", CitaDAO.Fila::cliente);
        TablaUtil.columna(tabla, "Estado", f -> f.estado().name());
    }

    @FXML
    private void actualizar() {
        if (tabla.getScene() != null) {
            OperacionVista.ejecutar(tabla, prepararCarga());
        }
    }

    public Callable<Runnable> prepararCarga() {
        var dia = fecha.getValue();
        var usuario = SessionManager.actual();
        String id = usuario == null ? null : usuario.barbero();
        return () -> {
            var filas = dia == null ? java.util.List.<CitaDAO.Fila>of() : new CitaService().listar(dia, id);
            return () -> tabla.getItems().setAll(filas);
        };
    }
}
