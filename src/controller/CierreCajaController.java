package controller;

import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.time.LocalDate;
import model.CierreCaja;
import service.CajaService;
import util.AlertUtil;

/**
 * Coordina la consulta de totales y el cierre diario de caja.
 */
public class CierreCajaController {

    private final CajaService service = new CajaService();
    @javafx.fxml.FXML
    private DatePicker fecha;
    @javafx.fxml.FXML
    private TableView<CierreCaja.Linea> tabla;
    @javafx.fxml.FXML
    private Label estado, totales;
    @javafx.fxml.FXML
    private Button cerrar;

    public Pane vista() {
        return VistaFXML.cargar(this, "cierre_caja");
    }

    @javafx.fxml.FXML
    private void initialize() {
        fecha.setValue(LocalDate.now());
        TablaUtil.columna(tabla, "Tipo", CierreCaja.Linea::tipo);
        TablaUtil.columna(tabla, "Método", l -> l.metodo().name());
        TablaUtil.columna(tabla, "Total S/", l -> l.total().toPlainString());
        cerrar.setDisable(true);
    }

    @javafx.fxml.FXML
    private void actualizar() {
        if (tabla.getScene() == null) {
            return;
        }
        cerrar.setDisable(true);
        OperacionVista.ejecutar(tabla, prepararCarga());
    }

    @javafx.fxml.FXML
    private void cerrarCaja() {
        TablaUtil.hacer(() -> {
            if (AlertUtil.confirmar("¿Cerrar caja? No se admitirán nuevos cobros ni ventas en esa fecha.")) {
                var dia = fecha.getValue();
                OperacionVista.ejecutar(cerrar, () -> {
                    var datos = service.cerrar(dia);
                    return () -> mostrar(datos);
                });
            }
        });
    }

    private void mostrar(CierreCaja c) {
        tabla.getItems().setAll(c.lineas());
        estado.setText(c.cerrada() ? "CERRADA · totales guardados" : "ABIERTA · resumen provisional");
        cerrar.setDisable(c.cerrada());
        totales.setText("Servicios S/ " + c.totalTipo("SERVICIOS") + "    Productos S/ " + c.totalTipo("PRODUCTOS") + "    Total S/ " + c.total());
    }

    public java.util.concurrent.Callable<Runnable> prepararCarga() {
        var dia = fecha.getValue();
        return () -> {
            var datos = service.consultar(dia);
            return () -> mostrar(datos);
        };
    }
}
