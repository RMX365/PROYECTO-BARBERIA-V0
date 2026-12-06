package controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.Pane;
import java.util.*;
import model.*;
import model.enums.*;
import service.*;
import dao.VentaDAO;

/**
 * Gestiona el carrito, selección de productos, cliente opcional y registro de venta.
 */
public class VentasController {

    private final VentaService service = new VentaService();
    @FXML
    private TableView<VentaDAO.Fila> historial;
    @FXML
    private TableView<DetalleVenta> carrito;
    private final SelectorProducto producto = new SelectorProducto();
    @FXML
    private javafx.scene.layout.VBox productoPanel;
    private final SelectorCliente cliente = new SelectorCliente();
    @FXML
    private javafx.scene.layout.VBox clientePanel;
    @FXML
    private ComboBox<MetodoPago> metodo;
    @FXML
    private TextField cantidad;
    @FXML
    private Label total;

    public Pane vista() {
        return VistaFXML.cargar(this, "ventas");
    }

    @FXML
    private void initialize() {
        productoPanel.getChildren().add(producto.vista());
        clientePanel.getChildren().add(cliente.vista());
        cliente.opcional();
        TablaUtil.columna(historial, "Fecha", VentaDAO.Fila::fecha);
        TablaUtil.columna(historial, "Pago", VentaDAO.Fila::metodo);
        TablaUtil.columna(historial, "Total", f -> f.total().toString());
        TablaUtil.columna(carrito, "Producto", d -> d.producto().descripcion());
        TablaUtil.columna(carrito, "Cantidad", d -> "" + d.cantidad());
        TablaUtil.columna(carrito, "Subtotal", d -> d.subtotal().toString());
        metodo.getItems().setAll(MetodoPago.values());
        metodo.setValue(MetodoPago.EFECTIVO);
    }

    @FXML
    private void actualizar() {
        OperacionVista.ejecutar(historial, prepararCarga());
    }

    // Agregar al carrito: valida selección, cantidad, duplicados y stock disponible.
    @FXML
    private void agregar() {
        TablaUtil.hacer(() -> {
            Producto p = producto.getValue();
            int n = util.ValidadorUtil.leerEntero(cantidad.getText(), "Cantidad");
            if (p == null || n <= 0) {
                throw new IllegalArgumentException("Seleccione producto y cantidad positiva.");
            }
            if (carrito.getItems().stream().anyMatch(d -> d.producto().codigo().equals(p.codigo()))) {
                throw new IllegalArgumentException("Producto ya agregado; retire la línea para cambiar cantidad.");
            }
            if (n > p.stock()) {
                throw new IllegalArgumentException("Stock insuficiente.");
            }
            carrito.getItems().add(new DetalleVenta(p, n));
            producto.limpiar();
            cantidad.setText("1");
            total();
        });
    }

    @FXML
    private void retirar() {
        TablaUtil.hacer(() -> {
            carrito.getItems().remove(TablaUtil.elegido(carrito));
            total();
        });
    }

    @FXML
    private void registrar() {
        TablaUtil.hacer(() -> {
            Venta venta = new Venta(UUID.randomUUID().toString(), cliente.codigoOpcional(), metodo.getValue(), List.copyOf(carrito.getItems()));
            OperacionVista.guardar(historial, () -> service.guardar(venta), prepararCarga(), () -> {
                carrito.getItems().clear();
                total();
            });
        });
    }

    private void total() {
        total.setText("Total: S/ " + carrito.getItems().stream().map(DetalleVenta::subtotal).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add));
    }

    public java.util.concurrent.Callable<Runnable> prepararCarga() {
        var consulta = cliente.consultaSeleccionada();
        return () -> {
            var filas = service.listar();
            var seleccionado = consulta == null ? null : consulta.buscar();
            return () -> {
                historial.getItems().setAll(filas);
                producto.limpiar();
                if (consulta != null) {
                    cliente.aplicarResultado(seleccionado);
                }
            };
        };
    }
}
