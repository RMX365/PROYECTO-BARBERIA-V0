package controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.Pane;
import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.Callable;
import model.Producto;
import model.enums.TipoProducto;
import model.enums.UnidadMedida;
import service.ProductoService;
import util.AlertUtil;

/**
 * Gestiona catálogo, presentaciones, estado y movimientos de stock.
 */
public class ProductosController {

    private final ProductoService service = new ProductoService();
    @FXML
    private TableView<Producto> tabla;
    @FXML
    private TextField buscar, marca, nombre, contenido, precio, stock, minimo, cantidad;
    @FXML
    private ComboBox<TipoProducto> tipo;
    @FXML
    private ComboBox<UnidadMedida> unidad;
    @FXML
    private CheckBox mostrarInactivos;
    @FXML
    private Label titulo;
    @FXML
    private Button desactivar, reactivar, entrada, consumo;

    public Pane vista() {
        return VistaFXML.cargar(this, "productos");
    }

    @FXML
    private void initialize() {
        TablaUtil.columna(tabla, "Marca", p -> p.marca().isBlank() ? "—" : p.marca());
        TablaUtil.columna(tabla, "Producto", Producto::nombre);
        TablaUtil.columna(tabla, "Contenido", Producto::presentacion);
        TablaUtil.columna(tabla, "Tipo", p -> p.tipo().name());
        TablaUtil.columna(tabla, "Precio S/", p -> p.precio().toPlainString());
        TablaUtil.columna(tabla, "Stock", p -> "" + p.stock());
        TablaUtil.columna(tabla, "Mínimo", p -> "" + p.stockMinimo());
        TablaUtil.columna(tabla, "Estado", p -> p.activo() ? "Activo" : "Inactivo");
        TablaUtil.columna(tabla, "Aviso", p -> !p.activo() ? "—" : p.estaEnMinimo() ? "Stock bajo" : "OK");
        int[] anchos = {145, 200, 100, 80, 85, 60, 65, 75, 95};
        for (int i = 0; i < anchos.length; i++) {
            tabla.getColumns().get(i).setPrefWidth(anchos[i]);
        }
        tipo.getItems().setAll(TipoProducto.values());
        unidad.getItems().setAll(UnidadMedida.values());
        tabla.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> cargarFormulario(b));
        cargarFormulario(null);
    }

    private void cargarFormulario(Producto p) {
        titulo.setText(p == null ? "Registrar producto" : "Editar producto");
        marca.setText(p == null ? "" : p.marca());
        nombre.setText(p == null ? "" : p.nombre());
        contenido.setText(p == null || p.contenido() == null ? "" : p.contenido().stripTrailingZeros().toPlainString());
        unidad.setValue(p == null ? null : p.unidadMedida());
        tipo.setValue(p == null ? TipoProducto.VENTA : p.tipo());
        precio.setText(p == null ? "0" : p.precio().toPlainString());
        stock.setText(p == null ? "0" : Integer.toString(p.stock()));
        minimo.setText(p == null ? "0" : Integer.toString(p.stockMinimo()));
        tipo.setDisable(p != null);
        stock.setDisable(p != null);
        desactivar.setDisable(p == null || !p.activo());
        reactivar.setDisable(p == null || p.activo());
        entrada.setDisable(p == null || !p.activo());
        consumo.setDisable(p == null || !p.activo() || p.tipo() != TipoProducto.INSUMO);
    }

    @FXML
    private void nuevo() {
        tabla.getSelectionModel().clearSelection();
        cargarFormulario(null);
    }

    @FXML
    private void sinPresentacion() {
        contenido.clear();
        unidad.setValue(null);
    }

    @FXML
    private void actualizar() {
        OperacionVista.ejecutar(tabla, prepararCarga());
    }

    @FXML
    private void guardar() {
        TablaUtil.hacer(() -> {
            Producto anterior = tabla.getSelectionModel().getSelectedItem();
            BigDecimal medida = contenido.getText().isBlank() ? null : util.ValidadorUtil.leerDecimal(contenido.getText().trim().replace(',', '.'), "Contenido");
            Producto producto = new Producto(anterior == null ? UUID.randomUUID().toString() : anterior.codigo(), nombre.getText(), tipo.getValue(), util.ValidadorUtil.leerDecimal(precio.getText().trim().replace(',', '.'), "Precio"), anterior == null ? util.ValidadorUtil.leerEntero(stock.getText(), "Stock inicial") : anterior.stock(), util.ValidadorUtil.leerEntero(minimo.getText(), "Stock mínimo"), anterior == null || anterior.activo(), marca.getText(), medida, unidad.getValue());
            OperacionVista.guardar(tabla, () -> {
                if (anterior == null) {
                    service.crear(producto);
                } else {
                    service.editar(producto);
                }
            }, prepararCarga(), this::nuevo);
        });
    }

    @FXML
    private void desactivar() {
        estado(false);
    }

    @FXML
    private void reactivar() {
        estado(true);
    }

    private void estado(boolean activo) {
        TablaUtil.hacer(() -> {
            Producto p = TablaUtil.elegido(tabla);
            if (AlertUtil.confirmar((activo ? "¿Reactivar " : "¿Desactivar ") + p.descripcion() + " sin eliminar su historial?")) {
                OperacionVista.guardar(tabla, () -> service.cambiarEstado(p.codigo(), activo), prepararCarga(), this::nuevo);
            }
        });
    }

    @FXML
    private void entrada() {
        ajustar(false);
    }

    @FXML
    private void consumo() {
        ajustar(true);
    }

    private void ajustar(boolean consumir) {
        TablaUtil.hacer(() -> {
            String id = TablaUtil.elegido(tabla).codigo();
            int unidades = util.ValidadorUtil.leerEntero(cantidad.getText(), "Cantidad");
            OperacionVista.guardar(tabla, () -> service.ajustar(id, unidades, consumir), prepararCarga(), () -> {
                cantidad.setText("1");
                nuevo();
            });
        });
    }

    public Callable<Runnable> prepararCarga() {
        String texto = buscar.getText();
        boolean todos = mostrarInactivos.isSelected();
        return () -> {
            var filas = service.buscar(texto, todos);
            return () -> {
                tabla.getItems().setAll(filas);
                nuevo();
            };
        };
    }
}
