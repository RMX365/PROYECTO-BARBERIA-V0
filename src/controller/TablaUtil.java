package controller;

import javafx.scene.control.*;
import javafx.beans.property.ReadOnlyStringWrapper;
import java.util.function.Function;
import util.AlertUtil;

/**
 * Reúne operaciones comunes de tablas y tratamiento de errores en formularios.
 */
final class TablaUtil {

    private static final java.util.Set<String> COLUMNAS_ANCHAS = java.util.Set.of("Nombre", "Cliente", "Barbero", "Servicios", "Servicio / combo", "Producto");
    private static final String SIN_REGISTROS = "No hay registros para mostrar.";

    private TablaUtil() {
    }

    // Interfaz funcional propia: bloque de código que puede lanzar Exception.
    interface Tarea {

        void ejecutar() throws Exception;
    }

    static void hacer(Tarea t) {
        try {
            t.ejecutar();
        } catch (Exception e) {
            AlertUtil.error(e);
        }
    }

    static <T> void columna(TableView<T> tabla, String titulo, Function<T, String> f) {
        TableColumn<T, String> c = new TableColumn<>(titulo);
        c.setCellValueFactory(v -> new ReadOnlyStringWrapper(f.apply(v.getValue())));
        c.setCellFactory(col -> new TableCell<T, String>() {
            private final Tooltip detalle = new Tooltip();

            @Override
            protected void updateItem(String valor, boolean vacia) {
                super.updateItem(valor, vacia);
                setText(vacia ? null : valor);
                if (vacia || valor == null || valor.isBlank()) {
                    setTooltip(null);
                } else {
                    detalle.setText(valor);
                    setTooltip(detalle);
                }
            }
        });
        if (COLUMNAS_ANCHAS.contains(titulo)) {
            c.setPrefWidth(180);
        }
        tabla.getColumns().add(c);
        tabla.setPlaceholder(new Label(SIN_REGISTROS));
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }

    static <T> T elegido(TableView<T> t) {
        T v = t.getSelectionModel().getSelectedItem();
        if (v == null) {
            throw new IllegalArgumentException("Seleccione un registro.");
        }
        return v;
    }
}
