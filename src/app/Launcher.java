package app;

/**
 * Punto de entrada que delega el arranque a la aplicación JavaFX.
 */
public final class Launcher {

    public static void main(String[] args) {
        javafx.application.Application.launch(MainApp.class, args);
    }
}
