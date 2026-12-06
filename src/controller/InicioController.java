package controller;

import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.*;
import java.time.LocalDateTime;
import java.util.concurrent.Callable;
import model.ResumenInicio;
import service.InicioService;

/**
 * Muestra indicadores y próximas citas obtenidos de la base de datos.
 */
public class InicioController {

    @FXML
    private Label fecha, ingresos, atenciones, citas, caja, stock, barberos, liquidaciones, detalleIngresos;
    @FXML
    private TableView<ResumenInicio.ProximaCita> tabla;
    @FXML
    private Button actualizar;

    public Parent vista() {
        return VistaFXML.cargar(this, "inicio");
    }

    @FXML
    private void initialize() {
        TablaUtil.columna(tabla, "Hora", c -> c.hora().toString());
        TablaUtil.columna(tabla, "Cliente", ResumenInicio.ProximaCita::cliente);
        TablaUtil.columna(tabla, "Barbero", ResumenInicio.ProximaCita::barbero);
        tabla.setPlaceholder(new Label("No hay próximas citas pendientes."));
        actualizar.setOnAction(e -> OperacionVista.ejecutar(actualizar, prepararCarga()));
    }

    public Callable<Runnable> prepararCarga() {
        var momento = LocalDateTime.now();
        return () -> {
            var r = new InicioService().consultar(momento);
            return () -> {
                fecha.setText("Jornada: " + momento.toLocalDate());
                ingresos.setText("S/ " + r.ingresos().toPlainString());
                detalleIngresos.setText("Servicios S/ " + r.servicios() + " · Productos S/ " + r.productos());
                atenciones.setText(Integer.toString(r.atenciones()));
                citas.setText(Integer.toString(r.citasPendientes()));
                caja.setText(r.cajaCerrada() ? "Cerrada" : "Abierta");
                stock.setText(r.stockBajo() + " productos / insumos");
                barberos.setText(Integer.toString(r.barberosActivos()));
                liquidaciones.setText(r.liquidacionesPendientes() + " barberos");
                tabla.getItems().setAll(r.proximas());
            };
        };
    }
}
