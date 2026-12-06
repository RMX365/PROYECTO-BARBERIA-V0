package controller;

import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;
import model.*;
import service.*;
import java.util.*;
import java.sql.SQLException;

/**
 * Componente compartido para seleccionar cliente, barbero y servicios.
 */
public final class SeleccionAtencion {

    final SelectorCliente cliente = new SelectorCliente();
    @javafx.fxml.FXML
    private VBox clientePanel;
    @javafx.fxml.FXML
    ComboBox<Barbero> barbero;
    @javafx.fxml.FXML
    ListView<ItemServicio> items;
    @javafx.fxml.FXML
    private Label resumen;
    private VBox raiz;

    @javafx.fxml.FXML
    private void initialize() {
        clientePanel.getChildren().add(cliente.vista());
        barbero.setPromptText("Seleccione barbero");
        barbero.setConverter(new StringConverter<Barbero>() {
            public String toString(Barbero b) {
                return b == null ? "" : b.obtenerNombreCompleto();
            }

            public Barbero fromString(String s) {
                return null;
            }
        });
        items.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        items.setPrefHeight(160);
        items.setCellFactory(v -> new ListCell<ItemServicio>() {
            protected void updateItem(ItemServicio i, boolean empty) {
                super.updateItem(i, empty);
                setText(empty || i == null ? null : i.getNombre() + " · S/ " + i.getPrecio() + " · " + i.getDuracion() + " min");
            }
        });
        items.getSelectionModel().getSelectedItems().addListener((javafx.collections.ListChangeListener<ItemServicio>) cambio -> {
            var seleccion = servicios();
            var total = seleccion.stream().map(ItemServicio::getPrecio).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
            int minutos = seleccion.stream().mapToInt(ItemServicio::getDuracion).sum();
            resumen.setText("Total: S/ " + total.setScale(2).toPlainString() + " · " + minutos + " min");
        });
    }

    List<ItemServicio> servicios() {
        return List.copyOf(items.getSelectionModel().getSelectedItems());
    }

    void validar() {
        cliente.requerirActivo();
        if (barbero.getValue() == null || servicios().isEmpty()) {
            throw new IllegalArgumentException("Seleccione barbero y servicios.");
        }
    }

    VBox vista() {
        if (raiz == null) {
            raiz = VistaFXML.cargar(this, "seleccion_atencion");
        }
        return raiz;
    }

    record Datos(List<Barbero> barberos, List<ItemServicio> servicios) {}

    static Datos consultar() throws SQLException {
        return new Datos(new BarberoService().listar().stream().filter(Barbero::isActivo).toList(), new ServicioService().catalogo(null));
    }

    void aplicar(Datos datos) {
        String idBarbero = barbero.getValue() == null ? null : barbero.getValue().getCodigo();
        barbero.getSelectionModel().clearSelection();
        barbero.setValue(null);
        barbero.getItems().setAll(datos.barberos());
        datos.barberos().stream().filter(b -> b.getCodigo().equals(idBarbero)).findFirst().ifPresent(barbero::setValue);
        items.getItems().setAll(datos.servicios());
    }

}
