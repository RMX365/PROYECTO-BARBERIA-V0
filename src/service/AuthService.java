package service;

import dao.UsuarioDAO;
import model.Usuario;
import model.enums.RolUsuario;
import util.*;
import java.sql.SQLException;
import java.util.*;

/**
 * Coordina autenticación, autorización y administración de cuentas.
 */
public class AuthService {

    private final UsuarioDAO dao = new UsuarioDAO();

    public boolean primeraVez() throws SQLException {
        return dao.vacio();
    }

    public Usuario verificar(String nombre, String clave) throws SQLException {
        Usuario u = dao.autenticar(nombre.trim(), clave);
        if (u == null) {
            throw new IllegalArgumentException("Usuario o contraseña incorrectos.");
        }
        return u;
    }

    public void iniciar(String nombre, String clave) throws SQLException {
        SessionManager.iniciar(verificar(nombre, clave));
    }

    public void crear(String nombre, String clave, RolUsuario rol, String barbero, boolean inicial) throws SQLException {
        if (!inicial) {
            SessionManager.exigirAdmin();
        }
        Objects.requireNonNull(rol);
        if (rol == RolUsuario.BARBERO && barbero == null) {
            throw new IllegalArgumentException("Seleccione barbero.");
        }
        dao.crear(new Usuario(UUID.randomUUID().toString(), ValidadorUtil.texto(nombre, "Usuario", 80), rol, rol == RolUsuario.BARBERO ? barbero : null, true), ClaveUtil.hash(clave), inicial);
    }

    public List<Usuario> listar() throws SQLException {
        SessionManager.exigirAdmin();
        return dao.listar();
    }

    public void renombrar(String codigo, String nombre) throws SQLException {
        SessionManager.exigirAdmin();
        if (codigo.equals(SessionManager.actual().codigo())) {
            throw new IllegalArgumentException("Otro administrador debe cambiar su nombre de acceso.");
        }
        dao.renombrar(codigo, ValidadorUtil.texto(nombre, "Usuario", 80));
    }

    public void restablecer(String codigo, String clave) throws SQLException {
        SessionManager.exigirAdmin();
        dao.cambiarClave(codigo, ClaveUtil.hash(clave));
    }

    public void cambiarEstado(String codigo, boolean activo) throws SQLException {
        SessionManager.exigirAdmin();
        dao.cambiarEstado(codigo, activo, SessionManager.actual().codigo());
    }
}
