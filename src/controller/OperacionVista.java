package controller;

import javafx.concurrent.Task;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Cursor;
import java.util.concurrent.*;
import util.AlertUtil;
import util.SessionManager;

/**
 * Operaciones explícitas: una a la vez, con datos capturados en el hilo
 * gráfico.
 */
public final class OperacionVista {

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "barberia-operacion");
        t.setDaemon(true);
        return t;
    });
    private static boolean ocupada;

    private OperacionVista() {
    }

    public static boolean ocupada() {
        return ocupada;
    }

    public static void cerrar() {
        EXECUTOR.shutdownNow();
    }

    static void guardar(Node origen, TablaUtil.Tarea escritura, Callable<Runnable> refresco, Runnable confirmado) {
        ejecutar(origen, () -> {
            escritura.ejecutar();
            try {
                Runnable aplicar = refresco.call();
                return () -> {
                    confirmado.run();
                    aplicar.run();
                };
            } catch (Exception ex) {
                return () -> {
                    confirmado.run();
                    AlertUtil.error(new IllegalStateException("La operación se guardó, pero no se pudo actualizar la vista. Pulse Actualizar antes de repetirla.", ex));
                };
            }
        });
    }

    // Ejecuta 'trabajo' en un hilo de fondo; el Runnable devuelto se aplica en el hilo de JavaFX. Una operación a la vez ('ocupada').
    static void ejecutar(Node origen, Callable<Runnable> trabajo) {
        if (ocupada || origen.getScene() == null) {
            return;
        }
        Parent root = origen.getScene().getRoot();
        var sesion = SessionManager.actual();
        ocupada = true;
        root.setDisable(true);
        root.setCursor(Cursor.WAIT);
        Task<Runnable> tarea = new Task<>() {
            protected Runnable call() throws Exception {
                if (SessionManager.actual() != sesion) {
                    throw new CancellationException();
                }
                return trabajo.call();
            }
        };
        Runnable liberar = () -> {
            root.setDisable(false);
            root.setCursor(Cursor.DEFAULT);
            ocupada = false;
        };
        tarea.setOnSucceeded(e -> {
            liberar.run();
            if (SessionManager.actual() == sesion) {
                TablaUtil.hacer(() -> tarea.getValue().run());
            }
        });
        tarea.setOnFailed(e -> {
            liberar.run();
            var ex = tarea.getException();
            if (SessionManager.actual() == sesion) {
                AlertUtil.error(ex instanceof Exception x ? x : new RuntimeException(ex));
            }
        });
        tarea.setOnCancelled(e -> liberar.run());
        try {
            EXECUTOR.execute(tarea);
        } catch (RuntimeException ex) {
            liberar.run();
            AlertUtil.error(ex);
        }
    }
}
