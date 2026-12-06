package controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import model.Cliente;
import model.enums.TipoDocumento;
import service.ClienteService;
import java.sql.SQLException;

/**
 * Selector por documento, reutilizado en citas, atenciones y ventas.
 */
public final class SelectorCliente {

    @FXML
    private Label titulo, resultado;
    @FXML
    private ComboBox<TipoDocumento> tipo;
    @FXML
    private TextField documento;
    @FXML
    private Button buscar;
    private VBox raiz;
    private Cliente seleccionado;
    private boolean opcional, limpiando;
    private Runnable alInvalidar = () -> {
    }, alConfirmar = () -> {
    };

    @FXML
    private void initialize() {
        tipo.getItems().setAll(TipoDocumento.values());
        tipo.setValue(TipoDocumento.DNI);
        documento.setTextFormatter(new TextFormatter<String>(c -> c.getControlNewText().matches("[0-9]{0,12}") ? c : null));
        documento.textProperty().addListener((o, a, b) -> invalidar());
        tipo.valueProperty().addListener((o, a, b) -> invalidar());
        mostrarInicial();
    }

    VBox vista() {
        if (raiz == null) {
            raiz = VistaFXML.cargar(this, "selector_cliente");
        }
        return raiz;
    }

    void opcional() {
        opcional = true;
        titulo.setText("Cliente (opcional)");
        mostrarInicial();
    }

    void alCambiar(Runnable invalidado, Runnable confirmado) {
        alInvalidar = invalidado;
        alConfirmar = confirmado;
    }

    Cliente getValue() {
        return seleccionado;
    }

    private void mostrarInicial() {
        resultado.setText(opcional ? "Sin cliente asociado. Busque por documento si corresponde." : "Busque un cliente por su documento.");
    }

    private void invalidar() {
        seleccionado = null;
        if (documento.getText().isEmpty()) {
            mostrarInicial();
        } else {
            resultado.setText("Documento sin verificar. Pulse Buscar o Enter.");
        }
        if (!limpiando) {
            alInvalidar.run();
        }
    }

    @FXML
    private void consultar() {
        if (OperacionVista.ocupada() || buscar.getScene() == null) {
            return;
        }
        var consulta = new Consulta(tipo.getValue(), documento.getText(), null);
        invalidar();
        OperacionVista.ejecutar(buscar, () -> {
            var cliente = consulta.buscar();
            return () -> {
                aplicarResultado(cliente);
                alConfirmar.run();
            };
        });
    }

    @FXML
    private void limpiar() {
        limpiando = true;
        try {
            documento.clear();
            tipo.setValue(TipoDocumento.DNI);
            invalidar();
        } finally {
            limpiando = false;
        }
        alInvalidar.run();
        alConfirmar.run();
    }

    void aplicarResultado(Cliente cliente) {
        seleccionado = cliente;
        if (cliente == null) {
            resultado.setText("Cliente no encontrado. Revise el documento.");
            return;
        }
        resultado.setText(cliente.obtenerNombreCompleto() + "\n" + cliente.getTipoDocumento() + ": " + cliente.getNumeroDocumento() + " · " + (cliente.isActivo() ? "Activo" : "Inactivo (no disponible para nuevas operaciones)"));
    }

    Cliente requerirActivo() {
        if (seleccionado == null) {
            throw new IllegalArgumentException("Busque y seleccione un cliente por DNI o CE.");
        }
        if (!seleccionado.isActivo()) {
            throw new IllegalArgumentException("El cliente está inactivo.");
        }
        return seleccionado;
    }

    String codigoOpcional() {
        if (seleccionado == null && documento.getText().isBlank()) {
            return null;
        }
        return requerirActivo().getCodigo();
    }

    /**
     * Captura en JavaFX; se puede consultar en segundo plano al refrescar el
     * módulo.
     */
    Consulta consultaSeleccionada() {
        return seleccionado == null ? null : new Consulta(seleccionado.getTipoDocumento(), seleccionado.getNumeroDocumento(), seleccionado.getCodigo());
    }

    record Consulta(TipoDocumento tipo, String documento, String codigoEsperado) {

        Cliente buscar() throws SQLException {
            return new ClienteService().buscarPorDocumento(tipo, documento)
                    .filter(c -> codigoEsperado == null || codigoEsperado.equals(c.getCodigo())).orElse(null);
        }
    }
}
