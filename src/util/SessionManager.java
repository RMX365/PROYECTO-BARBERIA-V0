package util;

import model.Usuario;
import model.enums.RolUsuario;

/**
 * Mantiene la identidad de sesión y verifica permisos administrativos.
 */
public final class SessionManager {

    private static volatile Usuario usuario;

    private SessionManager() {
    }

    public static Usuario actual() {
        return usuario;
    }

    public static void iniciar(Usuario u) {
        java.util.Objects.requireNonNull(u);
        if (!u.activo()) {
            throw new SecurityException("Cuenta inactiva.");
        }
        usuario = u;
    }

    public static void cerrar() {
        usuario = null;
    }

    public static boolean admin() {
        Usuario u = usuario;
        return u != null && u.activo() && u.rol() == RolUsuario.ADMINISTRADOR;
    }

    // Lanza SecurityException si no hay un administrador con sesión activa; casi todo método de service lo invoca.
    public static void exigirAdmin() {
        if (!admin()) {
            throw new SecurityException("Operación exclusiva del administrador.");
        }
    }
}
