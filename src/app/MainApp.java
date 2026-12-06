package app;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.Parent;
import javafx.stage.Stage;
import controller.LoginController;
import controller.DashboardController;
import controller.OperacionVista;
import util.SessionManager;
import util.AlertUtil;

/**
 * Gestiona el inicio de JavaFX, la sesión visual y el cierre de la aplicación.
 */
public class MainApp extends Application {

    private Stage stage;
    private DashboardController panel;

    // Arranque: bloquea el cierre mientras hay una operación en curso y muestra el login.
    public void start(Stage s) {
        stage = s;
        stage.setOnCloseRequest(e -> {
            if (OperacionVista.ocupada()) {
                e.consume();
            }
        });
        stage.setMinWidth(800);
        stage.setMinHeight(550);
        login();
        stage.show();
    }

    private void mostrar(Parent root, String titulo) {
        Scene scene = new Scene(root, 1200, 760);
        scene.getStylesheets().add(getClass().getResource("/resources/css/styles.css").toExternalForm());
        stage.setTitle(titulo);
        stage.setScene(scene);
    }

    @Override
    public void stop() {
        cerrarPanel();
        OperacionVista.cerrar();
        controller.SelectorProducto.cerrarExecutor();
        SessionManager.cerrar();
    }

    private void cerrarPanel() {
        if (panel != null) {
            panel.cerrar();
            panel = null;
        }
    }

    private void login() {
        cerrarPanel();
        SessionManager.cerrar();
        mostrar(new LoginController().vista(this::dashboard), "Sistema de Gestión de Barbería | Acceso");
    }

    private void dashboard() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/resources/fxml/dashboard.fxml"));
            Parent root = loader.load();
            panel = loader.getController();
            panel.alCerrarSesion(this::login);
            mostrar(root, "Sistema de Gestión de Barbería | Versión 2.0");
            panel.iniciar();
        } catch (Exception e) {
            AlertUtil.error(e);
            login();
        }
    }
}
