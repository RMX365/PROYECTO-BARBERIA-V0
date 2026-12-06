package controller;

import java.util.concurrent.*;
import javafx.concurrent.Task;
import javafx.scene.Parent;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.control.Label;
import javafx.geometry.Pos;
import util.AlertUtil;
import util.SessionManager;

/**
 * Las consultas se ejecutan fuera de JavaFX; la aplicación de resultados solo
 * en JavaFX.
 */
/**
 * Coordina cargas asíncronas de módulos y descarta resultados obsoletos.
 */
final class CargaVista {

    private final ThreadPoolExecutor executor = new ThreadPoolExecutor(2, 2, 0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>(), r -> {
        Thread t = new Thread(r, "barberia-consulta");
        t.setDaemon(true);
        return t;
    });
    private Task<Runnable> actual;
    private long revision;

    // Carga cancelable de un módulo; descarta resultados obsoletos (revision) o de otra sesión.
    void cargar(StackPane contenedor, Parent vista, Callable<Runnable> consulta) {
        cancelar();
        long turno = revision;
        var sesion = SessionManager.actual();
        vista.setDisable(true);
        ProgressIndicator progreso = new ProgressIndicator();
        progreso.setMaxSize(36, 36);
        VBox aviso = new VBox(8, progreso, new Label("Actualizando datos…"));
        aviso.setAlignment(Pos.CENTER);
        aviso.setMaxSize(180, 90);
        aviso.getStyleClass().add("aviso-carga");
        contenedor.getChildren().setAll(vista, aviso);
        Task<Runnable> tarea = new Task<>() {
            protected Runnable call() throws Exception {
                if (SessionManager.actual() != sesion) {
                    throw new CancellationException();
                }
                return consulta.call();
            }
        };
        actual = tarea;
        tarea.setOnSucceeded(e -> {
            if (turno != revision || SessionManager.actual() != sesion) {
                return;
            }
            try {
                tarea.getValue().run();
            } catch (Exception ex) {
                AlertUtil.error(ex);
            } finally {
                vista.setDisable(false);
                contenedor.getChildren().remove(aviso);
            }
        });
        tarea.setOnFailed(e -> {
            if (turno != revision || SessionManager.actual() != sesion) {
                return;
            }
            Throwable ex = tarea.getException();
            Label mensaje = new Label("No se pudo cargar el módulo.");
            mensaje.setWrapText(true);
            javafx.scene.control.Button reintentar = new javafx.scene.control.Button("Reintentar");
            reintentar.setOnAction(evento -> cargar(contenedor, vista, consulta));
            aviso.setMaxSize(300, 120);
            aviso.getChildren().setAll(mensaje, reintentar);
            AlertUtil.error(ex instanceof Exception x ? x : new RuntimeException(ex));
        });
        executor.execute(tarea);
    }

    private void cancelar() {
        revision++;
        if (actual != null) {
            actual.cancel(true);
            executor.remove(actual);
        }
    }

    void cerrar() {
        cancelar();
        executor.shutdownNow();
    }
}
