package controller;

import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.application.Platform;
import model.enums.RolUsuario;
import service.AuthService;
import util.SessionManager;

/**
 * Gestiona la autenticación y la creación inicial de administrador.
 */
public class LoginController {

    private final AuthService auth = new AuthService();
    @FXML
    private TextField nombre;
    @FXML
    private PasswordField clave;
    @FXML
    private Label estado;
    @FXML
    private Button iniciar, crear;
    private Runnable entrar;

    public Parent vista(Runnable entrar) {
        this.entrar = entrar;
        Parent root = VistaFXML.cargar(this, "login");
        Platform.runLater(this::actualizar);
        return root;
    }

    @FXML
    private void initialize() {
        mostrarEstado(false, false);
    }

    private void mostrarEstado(boolean inicial, boolean conectado) {
        crear.setVisible(conectado && inicial);
        crear.setManaged(conectado && inicial);
        iniciar.setDisable(!conectado || inicial);
        estado.setText(!conectado ? "Verifique la conexión." : inicial ? "Primera ejecución: cree su administrador." : "Ingrese sus credenciales.");
    }

    @FXML
    private void actualizar() {
        mostrarEstado(false, false);
        OperacionVista.ejecutar(nombre, () -> {
            boolean inicial = auth.primeraVez();
            return () -> mostrarEstado(inicial, true);
        });
    }

    // Evento Iniciar sesión: valida credenciales en segundo plano; si son correctas abre el panel.
    @FXML
    private void ingresar() {
        if (iniciar.isDisabled()) {
            return;
        }
        String usuario = nombre.getText(), password = clave.getText();
        clave.clear();
        OperacionVista.ejecutar(nombre, () -> {
            var u = auth.verificar(usuario, password);
            return () -> {
                SessionManager.iniciar(u);
                entrar.run();
            };
        });
    }

    @FXML
    private void crearAdmin() {
        String usuario = nombre.getText(), password = clave.getText();
        clave.clear();
        OperacionVista.ejecutar(nombre, () -> {
            auth.crear(usuario, password, RolUsuario.ADMINISTRADOR, null, true);
            return () -> {
                mostrarEstado(false, true);
                estado.setText("Administrador creado. Inicie sesión.");
            };
        });
    }
}
