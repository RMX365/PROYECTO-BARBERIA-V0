package dao;

import java.sql.*;
import java.util.*;
import model.Usuario;
import model.enums.RolUsuario;
import util.ClaveUtil;

/**
 * Persiste cuentas, hashes y cambios de estado de usuarios.
 */
public class UsuarioDAO {

    public boolean vacio() throws SQLException {
        try (Connection c = ConexionDB.getConnection(); Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT COUNT(*) FROM usuario")) {
            r.next();
            return r.getInt(1) == 0;
        }
    }

    private Usuario leer(ResultSet r) throws SQLException {
        return new Usuario(r.getString("codigo"), r.getString("nombre"), RolUsuario.valueOf(r.getString("rol")), r.getString("barbero"), r.getBoolean("activo"));
    }

    // Busca usuario activo y compara la clave con el hash PBKDF2 (ClaveUtil.verificar). Devuelve null si falla.
    public Usuario autenticar(String nombre, String clave) throws SQLException {
        try (Connection c = ConexionDB.getConnection(); PreparedStatement s = c.prepareStatement("SELECT u.* FROM usuario u LEFT JOIN persona p ON p.codigo=u.barbero WHERE u.nombre=? AND u.activo=1 AND (u.barbero IS NULL OR p.activo=1)")) {
            s.setString(1, nombre);
            try (ResultSet r = s.executeQuery()) {
                return r.next() && ClaveUtil.verificar(clave, r.getString("clave_hash")) ? leer(r) : null;
            }
        }
    }

    public void crear(Usuario u, String hash, boolean inicial) throws SQLException {
        try (Connection c = ConexionDB.getConnection()) {
            c.setAutoCommit(false);
            try {
                if (inicial) {
                    try (Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT COUNT(*) FROM usuario WITH (UPDLOCK,HOLDLOCK)")) {
                        r.next();
                        if (r.getInt(1) != 0 || u.rol() != RolUsuario.ADMINISTRADOR) {
                            throw new IllegalStateException("Ya existe un usuario.");
                        }
                    }
                }
                if (u.barbero() != null) {
                    validarBarbero(c, u.barbero(), u.codigo());
                }
                try (PreparedStatement s = c.prepareStatement("INSERT INTO usuario(codigo,nombre,clave_hash,rol,barbero) VALUES(?,?,?,?,?)")) {
                    s.setString(1, u.codigo());
                    s.setString(2, u.nombre());
                    s.setString(3, hash);
                    s.setString(4, u.rol().name());
                    s.setString(5, u.barbero());
                    s.executeUpdate();
                }
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public List<Usuario> listar() throws SQLException {
        List<Usuario> out = new ArrayList<>();
        try (Connection c = ConexionDB.getConnection(); Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT * FROM usuario ORDER BY nombre")) {
            while (r.next()) {
                out.add(leer(r));
            }
        }
        return out;
    }

    private void validarBarbero(Connection c, String barbero, String codigo) throws SQLException {
        try (PreparedStatement s = c.prepareStatement("SELECT codigo FROM usuario WITH (UPDLOCK,HOLDLOCK) WHERE barbero=? AND activo=1 AND codigo<>?")) {
            s.setString(1, barbero);
            s.setString(2, codigo);
            try (ResultSet r = s.executeQuery()) {
                if (r.next()) {
                    throw new IllegalArgumentException("El barbero ya tiene una cuenta activa.");
                }
            }
        }
        try (PreparedStatement s = c.prepareStatement("SELECT codigo FROM persona WHERE codigo=? AND activo=1")) {
            s.setString(1, barbero);
            try (ResultSet r = s.executeQuery()) {
                if (!r.next()) {
                    throw new IllegalArgumentException("El barbero no está activo.");
                }
            }
        }
    }

    public void renombrar(String codigo, String nombre) throws SQLException {
        actualizar(codigo, "UPDATE usuario SET nombre=? WHERE codigo=?", nombre);
    }

    public void cambiarClave(String codigo, String hash) throws SQLException {
        actualizar(codigo, "UPDATE usuario SET clave_hash=? WHERE codigo=?", hash);
    }

    private void actualizar(String codigo, String sql, String valor) throws SQLException {
        try (Connection c = ConexionDB.getConnection(); PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, valor);
            s.setString(2, codigo);
            if (s.executeUpdate() != 1) {
                throw new IllegalArgumentException("Usuario no encontrado.");
            }
        }
    }

    public void cambiarEstado(String codigo, boolean activo, String sesion) throws SQLException {
        if (!activo && codigo.equals(sesion)) {
            throw new IllegalArgumentException("No puede desactivar su propia cuenta.");
        }
        try (Connection c = ConexionDB.getConnection()) {
            c.setAutoCommit(false);
            try {
                // Serializa los cambios de estado y las comprobaciones de unicidad.
                int admins = 0;
                Usuario objetivo = null;
                try (Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT * FROM usuario WITH (UPDLOCK,HOLDLOCK)")) {
                    while (r.next()) {
                        Usuario u = leer(r);
                        if (u.activo() && u.rol() == RolUsuario.ADMINISTRADOR) {
                            admins++;
                        }
                        if (u.codigo().equals(codigo)) {
                            objetivo = u;
                        }
                    }
                }
                if (objetivo == null) {
                    throw new IllegalArgumentException("Usuario no encontrado.");
                }
                if (!activo && objetivo.activo() && objetivo.rol() == RolUsuario.ADMINISTRADOR && admins <= 1) {
                    throw new IllegalArgumentException("Debe quedar un administrador activo.");
                }
                if (activo && objetivo.barbero() != null) {
                    validarBarbero(c, objetivo.barbero(), codigo);
                }
                try (PreparedStatement s = c.prepareStatement("UPDATE usuario SET activo=? WHERE codigo=?")) {
                    s.setBoolean(1, activo);
                    s.setString(2, codigo);
                    s.executeUpdate();
                }
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }
}
