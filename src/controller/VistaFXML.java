package controller;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;

/**
 * Centraliza la carga de archivos FXML con su controlador.
 */
final class VistaFXML {

    private VistaFXML() {
    }

    static <T extends Parent> T cargar(Object controlador, String nombre) {
        try {
            var loader = new FXMLLoader(VistaFXML.class.getResource("/resources/fxml/" + nombre + ".fxml"));
            loader.setControllerFactory(tipo -> {
                if (!tipo.isInstance(controlador)) {
                    throw new IllegalStateException("Controlador incompatible: " + tipo.getName());
                }
                return controlador;
            });
            return loader.load();
        } catch (java.io.IOException e) {
            throw new IllegalStateException("No se pudo cargar " + nombre, e);
        }
    }
}
