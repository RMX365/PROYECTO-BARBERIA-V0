package controller;

import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import java.io.File;
import java.time.LocalDate;
import java.util.List;
import model.Reporte;
import service.ReporteService;
import util.CSVExporter;

/**
 * Consulta reportes de ingresos y servicios y permite exportarlos.
 */
public class ReportesController {

    private final ReporteService service = new ReporteService();
    @javafx.fxml.FXML
    private DatePicker inicio, fin;
    @javafx.fxml.FXML
    private CheckBox mensual;
    @javafx.fxml.FXML
    private TableView<Reporte.Ingreso> ingresos;
    @javafx.fxml.FXML
    private TableView<Reporte.Servicio> servicios;
    @javafx.fxml.FXML
    private Label rango;

    public Pane vista() {
        return VistaFXML.cargar(this, "reportes");
    }

    @javafx.fxml.FXML
    private void initialize() {
        inicio.setValue(LocalDate.now().withDayOfMonth(1));
        fin.setValue(LocalDate.now());
        TablaUtil.columna(ingresos, "Período", Reporte.Ingreso::periodo);
        TablaUtil.columna(ingresos, "Servicios S/", r -> r.servicios().toPlainString());
        TablaUtil.columna(ingresos, "Productos S/", r -> r.productos().toPlainString());
        TablaUtil.columna(ingresos, "Total S/", r -> r.total().toPlainString());
        TablaUtil.columna(servicios, "Servicio / combo", Reporte.Servicio::nombre);
        TablaUtil.columna(servicios, "Cantidad", r -> Long.toString(r.cantidad()));
    }

    @javafx.fxml.FXML
    private void consultar() {
        OperacionVista.ejecutar(ingresos, prepararCarga());
    }

    @javafx.fxml.FXML
    private void exportarIngresos() {
        TablaUtil.hacer(() -> exportar("ingresos.csv", List.of("Periodo", "Servicios", "Productos", "Total"), ingresos.getItems().stream().map(r -> List.of(r.periodo(), r.servicios().toPlainString(), r.productos().toPlainString(), r.total().toPlainString())).toList()));
    }

    @javafx.fxml.FXML
    private void exportarServicios() {
        TablaUtil.hacer(() -> exportar("servicios.csv", List.of("Servicio", "Cantidad"), servicios.getItems().stream().map(r -> List.of(r.nombre(), Long.toString(r.cantidad()))).toList()));
    }

    private void exportar(String nombre, List<String> cabecera, List<List<String>> filas) throws Exception {
        FileChooser fc = new FileChooser();
        fc.setInitialFileName(nombre);
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
        File f = fc.showSaveDialog(ingresos.getScene().getWindow());
        if (f != null) {
            CSVExporter.exportar(f.toPath(), cabecera, filas);
        }
    }

    public java.util.concurrent.Callable<Runnable> prepararCarga() {
        var desde = inicio.getValue();
        var hasta = fin.getValue();
        boolean mes = mensual.isSelected();
        return () -> {
            var i = service.ingresos(desde, hasta, mes);
            var s = service.servicios(desde, hasta);
            return () -> {
                ingresos.getItems().setAll(i);
                servicios.getItems().setAll(s);
                rango.setText("Resultados: " + desde + " a " + hasta + (mes ? " · mensual" : " · diario"));
            };
        };
    }
}
