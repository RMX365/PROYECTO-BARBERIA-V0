package controller;

import javafx.animation.PauseTransition;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import java.util.List;
import java.util.concurrent.*;
import model.Producto;
import service.ProductoService;
import util.SessionManager;

/**
 * Resultados limitados y búsqueda diferida; nunca carga el catálogo completo de
 * ventas.
 */
/**
 * Busca productos vendibles mediante consultas acotadas y selección explícita.
 */
public final class SelectorProducto {

    private static final ThreadPoolExecutor EXECUTOR = new ThreadPoolExecutor(2, 2, 0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>(), r -> {
        Thread t = new Thread(r, "barberia-buscar-producto");
        t.setDaemon(true);
        return t;
    });
    @FXML
    private TextField texto;
    @FXML
    private ListView<Producto> resultados;
    @FXML
    private Label aviso;
    private VBox raiz;
    private final PauseTransition pausa = new PauseTransition(Duration.millis(300));
    private Task<List<Producto>> tarea;
    private long revision;

    public static void cerrarExecutor() {
        EXECUTOR.shutdownNow();
    }

    VBox vista() {
        if (raiz == null) {
            raiz = VistaFXML.cargar(this, "selector_producto");
        }
        return raiz;
    }

    @FXML
    private void initialize() {
        resultados.setPlaceholder(new Label("Escriba al menos dos caracteres."));
        resultados.setCellFactory(v -> new ListCell<Producto>() {
            private final Tooltip detalle = new Tooltip();

            @Override
            protected void updateItem(Producto p, boolean vacia) {
                super.updateItem(p, vacia);
                String etiqueta = vacia || p == null ? null : p.descripcion() + " · S/ " + p.precio().toPlainString() + " · Stock: " + p.stock();
                setText(etiqueta);
                if (etiqueta == null) {
                    setTooltip(null);
                } else {
                    detalle.setText(etiqueta);
                    setTooltip(detalle);
                }
            }
        });
        texto.setTextFormatter(new TextFormatter<String>(c -> c.getControlNewText().length() <= 100 ? c : null));
        pausa.setOnFinished(e -> consultar());
        texto.textProperty().addListener((o, a, b) -> {
            cancelar();
            resultados.getItems().clear();
            aviso.setText(b.trim().length() < 2 ? "Escriba al menos dos caracteres." : "Buscando…");
            if (b.trim().length() >= 2) {
                pausa.playFromStart();
            }
        });
        texto.sceneProperty().addListener((o, a, b) -> {
            if (b == null) {
                cancelar();
                resultados.getItems().clear();
                aviso.setText("Vuelva a buscar el producto.");
            }
        });
        resultados.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            if (b != null) {
                aviso.setText("Seleccionado: " + b.descripcion());
            }
        });
    }

    private void cancelar() {
        pausa.stop();
        revision++;
        if (tarea != null) {
            tarea.cancel(true);
            EXECUTOR.remove(tarea);
            tarea = null;
        }
    }

    @FXML
    private void consultar() {
        cancelar();
        resultados.getItems().clear();
        String consulta = texto.getText().trim();
        if (consulta.length() < 2) {
            aviso.setText("Escriba al menos dos caracteres.");
            return;
        }
        if (texto.getScene() == null) {
            return;
        }
        var sesion = SessionManager.actual();
        long turno = revision;
        aviso.setText("Buscando…");
        Task<List<Producto>> nueva = new Task<>() {
            protected List<Producto> call() throws Exception {
                if (SessionManager.actual() != sesion) {
                    throw new CancellationException();
                }
                return new ProductoService().buscarParaVenta(consulta);
            }
        };
        tarea = nueva;
        nueva.setOnSucceeded(e -> {
            if (revision != turno || SessionManager.actual() != sesion || texto.getScene() == null) {
                return;
            }
            var filas = nueva.getValue();
            resultados.getItems().setAll(filas);
            aviso.setText(filas.isEmpty() ? "No hay productos disponibles." : filas.size() == 20 ? "Hasta 20 resultados. Afine la búsqueda o seleccione uno." : "Seleccione un producto (" + filas.size() + " resultados).");
        });
        nueva.setOnFailed(e -> {
            if (revision == turno && SessionManager.actual() == sesion && texto.getScene() != null) {
                aviso.setText("No se pudo buscar. Pulse Buscar para reintentar.");
            }
        });
        EXECUTOR.execute(nueva);
    }

    @FXML
    void limpiar() {
        cancelar();
        texto.clear();
        resultados.getItems().clear();
        aviso.setText("Escriba al menos dos caracteres.");
    }

    Producto getValue() {
        return resultados.getSelectionModel().getSelectedItem();
    }
}
