package controller;

import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.math.BigDecimal;
import model.DescuentoFidelidad;
import service.DescuentoFidelidadService;

/**
 * Presenta y guarda la regla configurable de fidelización.
 */
public class FidelizacionController {

    private final DescuentoFidelidadService service = new DescuentoFidelidadService();
    @javafx.fxml.FXML
    private TextField visitas, porcentaje;
    @javafx.fxml.FXML
    private CheckBox activo;
    @javafx.fxml.FXML
    private Label estado;

    public Pane vista() {
        return VistaFXML.cargar(this, "fidelizacion");
    }

    @javafx.fxml.FXML
    private void guardar() {
        TablaUtil.hacer(() -> {
            var regla = new DescuentoFidelidad(util.ValidadorUtil.leerEntero(visitas.getText().trim(), "Visitas requeridas"), util.ValidadorUtil.leerDecimal(porcentaje.getText().trim(), "Porcentaje"), activo.isSelected());
            OperacionVista.ejecutar(estado, () -> {
                service.guardar(regla);
                return () -> estado.setText("Configuración guardada.");
            });
        });
    }

    @javafx.fxml.FXML
    private void actualizar() {
        OperacionVista.ejecutar(estado, prepararCarga());
    }

    public java.util.concurrent.Callable<Runnable> prepararCarga() {
        return () -> {
            var d = service.obtener();
            return () -> {
                visitas.setText(String.valueOf(d.visitasRequeridas()));
                porcentaje.setText(d.porcentaje().toPlainString());
                activo.setSelected(d.activo());
                estado.setText("");
            };
        };
    }
}
