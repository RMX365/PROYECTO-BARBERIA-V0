package controller;

import javafx.scene.control.*;
import javafx.scene.layout.*;
import model.Persona;
import model.enums.TipoDocumento;

/**
 * Componente compartido para capturar y validar entradas de personas.
 */
final class FormularioPersona extends GridPane {

    final ComboBox<TipoDocumento> tipo = new ComboBox<>();
    final TextField doc = new TextField(), nombres = new TextField(), paterno = new TextField(), materno = new TextField(), celular = new TextField();

    FormularioPersona() {
        setHgap(10);
        setVgap(10);
        getStyleClass().add("formulario");
        tipo.getItems().setAll(TipoDocumento.values());
        tipo.setValue(TipoDocumento.DNI);
        // TextFormatter: rechaza el carácter si el texto resultante no cumple la expresión regular.
        doc.setTextFormatter(new TextFormatter<String>(c -> c.getControlNewText().matches("[0-9]{0,12}") ? c : null));
        celular.setTextFormatter(new TextFormatter<String>(c -> c.getControlNewText().matches("[0-9]{0,9}") ? c : null));
        addRow(0, new Label("Tipo"), tipo);
        addRow(1, new Label("Documento"), doc);
        addRow(2, new Label("Nombres"), nombres);
        addRow(3, new Label("Apellido paterno"), paterno);
        addRow(4, new Label("Apellido materno"), materno);
        addRow(5, new Label("Celular"), celular);
    }

    void cargar(Persona p) {
        tipo.setValue(p == null ? TipoDocumento.DNI : p.getTipoDocumento());
        doc.setText(p == null ? "" : p.getNumeroDocumento());
        nombres.setText(p == null ? "" : p.getNombres());
        paterno.setText(p == null ? "" : p.getApellidoPaterno());
        materno.setText(p == null ? "" : p.getApellidoMaterno());
        celular.setText(p == null ? "" : p.getCelular());
    }
}
