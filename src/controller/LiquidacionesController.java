package controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.Pane;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.*;
import model.*;
import service.*;
import util.AlertUtil;

/**
 * Coordina el listado y liquidación diaria por barbero.
 */
public class LiquidacionesController {

    private final LiquidacionService service = new LiquidacionService();
    @FXML
    private TableView<Liquidacion> tabla;
    @FXML
    private ComboBox<Barbero> barbero;
    @FXML
    private DatePicker fecha;
    @FXML
    private TextField porcentaje;
    private final Map<String, String> nombres = new HashMap<>();

    public Pane vista() {
        return VistaFXML.cargar(this, "liquidaciones");
    }

    @FXML
    private void initialize() {
        fecha.setValue(LocalDate.now());
        TablaUtil.columna(tabla, "Fecha", l -> l.fecha().toString());
        TablaUtil.columna(tabla, "Barbero", l -> nombres.getOrDefault(l.barbero(), l.barbero()));
        TablaUtil.columna(tabla, "Atenciones", l -> "" + l.cantidad());
        TablaUtil.columna(tabla, "Servicios", l -> l.total().toString());
        TablaUtil.columna(tabla, "%", l -> l.porcentaje().toString());
        TablaUtil.columna(tabla, "Barbero S/", l -> l.montoBarbero().toString());
        TablaUtil.columna(tabla, "Dueño S/", l -> l.montoDueno().toString());
    }

    @FXML
    private void actualizar() {
        OperacionVista.ejecutar(tabla, prepararCarga());
    }

    @FXML
    private void liquidar() {
        TablaUtil.hacer(() -> {
            if (barbero.getValue() == null || fecha.getValue() == null) {
                throw new IllegalArgumentException("Seleccione barbero y fecha.");
            }
            String id = barbero.getValue().getCodigo();
            var dia = fecha.getValue();
            var p = util.ValidadorUtil.leerDecimal(porcentaje.getText(), "Porcentaje");
            if (!AlertUtil.confirmar("¿Liquidar definitivamente los servicios pagados del día seleccionado?")) {
                return;
            }
            OperacionVista.ejecutar(tabla, () -> {
                var l = service.cerrar(id, dia, p);
                return () -> {
                    new Alert(Alert.AlertType.INFORMATION, "Barbero: S/ " + l.montoBarbero() + "\nDueño: S/ " + l.montoDueno()).showAndWait();
                    actualizar();
                };
            });
        });
    }

    public java.util.concurrent.Callable<Runnable> prepararCarga() {
        return () -> {
            var lista = new BarberoService().listar();
            var filas = service.listar();
            return () -> {
                nombres.clear();
                for (Barbero b : lista) {
                    nombres.put(b.getCodigo(), b.obtenerNombreCompleto());
                }
                barbero.getItems().setAll(lista);
                tabla.getItems().setAll(filas);
            };
        };
    }
}
