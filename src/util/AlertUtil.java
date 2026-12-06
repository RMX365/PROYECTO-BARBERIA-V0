package util;

import javafx.scene.control.Alert;

/**
 * Presenta errores y confirmaciones de forma uniforme en JavaFX.
 */
public final class AlertUtil {

    private AlertUtil() {
    }

    public static void error(Exception e) {
        Alert a = new Alert(Alert.AlertType.ERROR);
        a.setHeaderText("No se pudo completar la operación");
        a.setContentText(e.getMessage());
        a.showAndWait();
    }

    public static boolean confirmar(String mensaje) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, mensaje);
        a.setHeaderText(null);
        return a.showAndWait().filter(b -> b == javafx.scene.control.ButtonType.OK).isPresent();
    }
}
