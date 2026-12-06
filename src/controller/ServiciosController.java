package controller;

import javafx.scene.Parent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.math.BigDecimal;
import java.util.*;
import model.*;
import service.ServicioService;
import util.AlertUtil;

/**
 * Gestiona categorías, servicios individuales y combos.
 */
public class ServiciosController {

    private final ServicioService service = new ServicioService();
    @FXML
    private TableView<ItemServicio> tabla;
    @FXML
    private TextField nombre, precio, duracion;
    @FXML
    private ComboBox<String> tipo;
    @FXML
    private ComboBox<CategoriaServicio> categoria, filtro;
    @FXML
    private ListView<ServicioIndividual> miembros;
    @FXML
    private CheckBox soloActivos;
    private List<ItemServicio> datos = List.of();
    private ItemServicio seleccionado;

    public Parent vista() {
        return VistaFXML.cargar(this, "servicios");
    }

    @FXML
    private void initialize() {
        columna("Nombre", ItemServicio::getNombre);
        columna("Tipo", v -> v instanceof Combo ? "Combo" : "Individual");
        columna("Precio (S/)", v -> v.getPrecio().toPlainString());
        columna("Minutos", v -> "" + v.getDuracion());
        columna("Estado", v -> v.isActivo() ? "Activo" : "Inactivo");
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tipo.getItems().setAll("Individual", "Combo");
        tipo.setValue("Individual");
        miembros.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        miembros.setPrefHeight(140);
        soloActivos.setSelected(true);
        filtro.setPromptText("Todas las categorías");
        tipo.valueProperty().addListener((o, a, b) -> {
            boolean combo = "Combo".equals(b);
            categoria.setDisable(combo);
            miembros.setDisable(!combo);
        });
        miembros.setDisable(true);
        tabla.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            seleccionado = b;
            if (b == null) {
                return;
            }
            nombre.setText(b.getNombre());
            precio.setText(b.getPrecio().toPlainString());
            duracion.setText("" + b.getDuracion());
            tipo.setValue(b instanceof Combo ? "Combo" : "Individual");
            tipo.setDisable(true);
            miembros.getSelectionModel().clearSelection();
            if (b instanceof ServicioIndividual s) {
                categoria.setValue(s.getCategoria());
            } else if (b instanceof Combo c) {
                for (int i = 0; i < miembros.getItems().size(); i++) {
                    String id = miembros.getItems().get(i).getCodigo();
                    if (c.getServicios().stream().anyMatch(v -> v.getCodigo().equals(id))) {
                        miembros.getSelectionModel().select(i);
                    }
                }
            }
        });
        filtro.setOnAction(e -> filtrar());
        soloActivos.setOnAction(e -> filtrar());
    }

    @FXML
    private void actualizar() {
        OperacionVista.ejecutar(tabla, prepararCarga());
    }

    @FXML
    private void quitarFiltro() {
        filtro.setValue(null);
        filtrar();
    }

    @FXML
    private void nuevo() {
        limpiarForm();
    }

    @FXML
    private void nuevaCategoria() {
        TextInputDialog d = new TextInputDialog();
        d.setHeaderText("Nombre de la categoría");
        d.showAndWait().ifPresent(n -> TablaUtil.hacer(() -> {
            var cat = new CategoriaServicio(UUID.randomUUID().toString(), n);
            OperacionVista.guardar(tabla, () -> service.crearCategoria(cat), prepararCarga(), () -> {
            });
        }));
    }

    @FXML
    private void guardar() {
        TablaUtil.hacer(() -> {
            String id = seleccionado == null ? UUID.randomUUID().toString() : seleccionado.getCodigo();
            BigDecimal p = util.ValidadorUtil.leerDecimal(precio.getText(), "Precio");
            int m = util.ValidadorUtil.leerEntero(duracion.getText(), "Duración");
            boolean activo = seleccionado == null || seleccionado.isActivo();
            boolean nuevo = seleccionado == null;
            ItemServicio v = "Combo".equals(tipo.getValue()) ? new Combo(id, nombre.getText(), p, m, activo, List.copyOf(miembros.getSelectionModel().getSelectedItems())) : new ServicioIndividual(id, nombre.getText(), p, m, activo, categoria.getValue());
            OperacionVista.guardar(tabla, () -> service.guardar(v, nuevo), prepararCarga(), this::limpiarForm);
        });
    }

    @FXML
    private void desactivar() {
        TablaUtil.hacer(() -> {
            var elegido = TablaUtil.elegido(tabla);
            if (!elegido.isActivo()) {
                return;
            }
            String id = elegido.getCodigo();
            OperacionVista.ejecutar(tabla, () -> {
                var afectados = service.combosAfectados(id);
                return () -> {
                    String mensaje = afectados.isEmpty() ? "¿Desactivar este elemento?" : "También se desactivarán los combos activos:\n" + afectados.stream().map(dao.ItemServicioDAO.ComboAfectado::nombre).collect(java.util.stream.Collectors.joining("\n")) + "\n¿Continuar?";
                    if (AlertUtil.confirmar(mensaje)) {
                        OperacionVista.guardar(tabla, () -> service.desactivarConCombos(id, afectados), prepararCarga(), this::limpiarForm);
                    }
                };
            });
        });
    }

    private void columna(String titulo, java.util.function.Function<ItemServicio, String> f) {
        TablaUtil.columna(tabla, titulo, f);
    }

    private void filtrar() {
        CategoriaServicio cat = filtro.getValue();
        tabla.getItems().setAll(datos.stream().filter(v -> !soloActivos.isSelected() || v.isActivo()).filter(v -> cat == null || (v instanceof ServicioIndividual s && s.getCategoria().codigo().equals(cat.codigo()))).toList());
    }

    private void limpiarForm() {
        tabla.getSelectionModel().clearSelection();
        seleccionado = null;
        tipo.setDisable(false);
        tipo.setValue("Individual");
        nombre.clear();
        precio.clear();
        duracion.clear();
        categoria.setValue(null);
        miembros.getSelectionModel().clearSelection();
    }

    public java.util.concurrent.Callable<Runnable> prepararCarga() {
        return () -> {
            var filas = service.listar();
            var cats = service.categorias();
            return () -> {
                datos = filas;
                categoria.getItems().setAll(cats);
                filtro.getItems().setAll(cats);
                miembros.getItems().setAll(datos.stream().filter(v -> v instanceof ServicioIndividual && v.isActivo()).map(v -> (ServicioIndividual) v).toList());
                filtrar();
                limpiarForm();
            };
        };
    }
}
