package controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import model.*;
import model.enums.RolUsuario;
import service.*;
import util.AlertUtil;
import java.util.*;

/**
 * Administra cuentas, credenciales y activación según permisos.
 */
public class UsuariosController {

    private final AuthService auth = new AuthService();
    @FXML
    private TableView<Usuario> tabla;
    @FXML
    private ComboBox<Barbero> barbero;
    @FXML
    private ComboBox<RolUsuario> rol;
    @FXML
    private TextField nombre, buscar;
    @FXML
    private PasswordField clave;
    private List<Usuario> usuarios = List.of();
    private final Map<String, String> nombres = new HashMap<>();

    public Pane vista() {
        return VistaFXML.cargar(this, "usuarios");
    }

    @FXML
    private void initialize() {
        rol.getItems().setAll(RolUsuario.values());
        rol.setValue(RolUsuario.BARBERO);
        barbero.disableProperty().bind(rol.valueProperty().isEqualTo(RolUsuario.ADMINISTRADOR));
        TablaUtil.columna(tabla, "Usuario", Usuario::nombre);
        TablaUtil.columna(tabla, "Rol", u -> u.rol().name());
        TablaUtil.columna(tabla, "Barbero", u -> u.barbero() == null ? "—" : nombres.getOrDefault(u.barbero(), u.barbero()));
        TablaUtil.columna(tabla, "Estado", u -> u.activo() ? "Activo" : "Inactivo");
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        buscar.textProperty().addListener((o, a, b) -> filtrar());
    }

    private void filtrar() {
        String q = buscar.getText().trim().toLowerCase(Locale.ROOT);
        tabla.getItems().setAll(usuarios.stream().filter(u -> u.nombre().toLowerCase(Locale.ROOT).contains(q)).toList());
    }

    @FXML
    private void actualizar() {
        OperacionVista.ejecutar(tabla, prepararCarga());
    }

    @FXML
    private void crear() {
        TablaUtil.hacer(() -> {
            String n = nombre.getText(), p = clave.getText(), id = barbero.getValue() == null ? null : barbero.getValue().getCodigo();
            var r = rol.getValue();
            clave.clear();
            OperacionVista.guardar(tabla, () -> auth.crear(n, p, r, id, false), prepararCarga(), nombre::clear);
        });
    }

    @FXML
    private void editar() {
        TablaUtil.hacer(() -> {
            Usuario u = TablaUtil.elegido(tabla);
            TextInputDialog d = new TextInputDialog(u.nombre());
            d.setTitle("Editar usuario");
            d.setHeaderText("Nuevo nombre de acceso");
            var v = d.showAndWait();
            if (v.isPresent()) {
                OperacionVista.guardar(tabla, () -> auth.renombrar(u.codigo(), v.get()), prepararCarga(), () -> {
                });
            }
        });
    }

    @FXML
    private void restablecer() {
        TablaUtil.hacer(() -> {
            Usuario u = TablaUtil.elegido(tabla);
            Dialog<ButtonType> d = new Dialog<>();
            d.setTitle("Restablecer contraseña");
            d.setHeaderText(u.nombre());
            PasswordField a = new PasswordField(), b = new PasswordField();
            a.setPromptText("Nueva contraseña (mín. 8)");
            b.setPromptText("Confirmar contraseña");
            d.getDialogPane().setContent(new VBox(10, a, b));
            d.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
            if (d.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
                if (!a.getText().equals(b.getText())) {
                    throw new IllegalArgumentException("Las contraseñas no coinciden.");
                }
                String nueva = a.getText();
                a.clear();
                b.clear();
                OperacionVista.ejecutar(tabla, () -> {
                    auth.restablecer(u.codigo(), nueva);
                    return () -> new Alert(Alert.AlertType.INFORMATION, "Contraseña actualizada.").showAndWait();
                });
            }
        });
    }

    @FXML
    private void desactivar() {
        estado(false);
    }

    @FXML
    private void reactivar() {
        estado(true);
    }

    private void estado(boolean activo) {
        TablaUtil.hacer(() -> {
            Usuario u = TablaUtil.elegido(tabla);
            if (u.activo() == activo) {
                return;
            }
            if (AlertUtil.confirmar((activo ? "¿Reactivar " : "¿Desactivar ") + u.nombre() + "?")) {
                OperacionVista.guardar(tabla, () -> auth.cambiarEstado(u.codigo(), activo), prepararCarga(), () -> {
                });
            }
        });
    }

    public java.util.concurrent.Callable<Runnable> prepararCarga() {
        return () -> {
            var cuentas = auth.listar();
            var lista = new BarberoService().listar();
            return () -> {
                usuarios = cuentas;
                nombres.clear();
                lista.forEach(b -> nombres.put(b.getCodigo(), b.obtenerNombreCompleto()));
                barbero.getItems().setAll(lista.stream().filter(Barbero::isActivo).toList());
                filtrar();
            };
        };
    }
}
