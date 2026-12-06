package dao;

import model.Cliente;
import model.enums.TipoDocumento;
import java.sql.*;
import java.util.*;

/**
 * Persiste clientes y sus datos personales; consulta documentos y modifica el estado lógico.
 */
public class ClienteDAO {

    // Guarda persona + cliente en una sola transacción (commit / rollback).
    public void guardar(Cliente cliente, boolean nuevo) throws SQLException {
        try (Connection c = ConexionDB.getConnection()) {
            c.setAutoCommit(false);
            try {
                PersonaDAO.guardar(c, cliente, nuevo);
                if (nuevo)try (PreparedStatement s = c.prepareStatement("INSERT INTO cliente(codigo,visitas,fecha_registro) VALUES(?,?,?)")) {
                    s.setString(1, cliente.getCodigo());
                    s.setInt(2, cliente.getVisitas());
                    s.setDate(3, java.sql.Date.valueOf(cliente.getFechaRegistro()));
                    s.executeUpdate();
                }
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                if (e instanceof SQLException sql && (sql.getErrorCode() == 2601 || sql.getErrorCode() == 2627)) {
                    traducirDocumentoDuplicado(c, cliente, sql);
                }
                throw e;
            }
        }
    }

    /** Comprueba el documento tras revertir la escritura; no confunde otras claves únicas. */
    private static void traducirDocumentoDuplicado(Connection c, Cliente cliente, SQLException original) {
        boolean repetido;
        try (PreparedStatement s = c.prepareStatement("SELECT 1 FROM persona WHERE numero_documento=CAST(? AS varchar(12)) AND codigo<>?")) {
            s.setString(1, cliente.getNumeroDocumento());
            s.setString(2, cliente.getCodigo());
            try (ResultSet r = s.executeQuery()) {
                repetido = r.next();
            }
        } catch (SQLException comprobacion) {
            original.addSuppressed(comprobacion);
            return;
        }
        if (repetido) {
            throw new IllegalArgumentException("Ya existe una persona registrada con ese DNI o CE (incluidas las inactivas).", original);
        }
    }

    // SELECT con JOIN y LIKE; cada fila del ResultSet se convierte en Cliente con leer().
    public List<Cliente> buscar(String texto) throws SQLException {
        String sql = "SELECT p.*,c.visitas,c.fecha_registro FROM persona p JOIN cliente c ON c.codigo=p.codigo WHERE CONCAT(p.nombres,' ',p.apellido_paterno,' ',p.apellido_materno) LIKE ? OR p.numero_documento LIKE ? ORDER BY p.nombres,p.apellido_paterno";
        List<Cliente> lista = new ArrayList<>();
        try (Connection c = ConexionDB.getConnection(); PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, "%" + texto + "%");
            s.setString(2, "%" + texto + "%");
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    lista.add(leer(r));
                }
            }
        }
        return lista;
    }

    /**
     * Coincidencia exacta; el índice UNIQUE de numero_documento sigue siendo
     * utilizable.
     */
    public Optional<Cliente> buscarPorDocumento(TipoDocumento tipo, String documento) throws SQLException {
        String sql = "SELECT p.*,c.visitas,c.fecha_registro FROM persona p JOIN cliente c ON c.codigo=p.codigo WHERE p.numero_documento=CAST(? AS varchar(12)) AND p.tipo_documento=CAST(? AS varchar(3))";
        try (Connection c = ConexionDB.getConnection(); PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, documento);
            s.setString(2, tipo.name());
            try (ResultSet r = s.executeQuery()) {
                return r.next() ? Optional.of(leer(r)) : Optional.empty();
            }
        }
    }

    private static Cliente leer(ResultSet r) throws SQLException {
        return new Cliente(r.getString("codigo"), TipoDocumento.valueOf(r.getString("tipo_documento")), r.getString("numero_documento"), r.getString("nombres"), r.getString("apellido_paterno"), r.getString("apellido_materno"), r.getString("celular"), r.getBoolean("activo"), r.getInt("visitas"), r.getDate("fecha_registro").toLocalDate());
    }

    // Baja lógica: activo=0 (no se borra, para conservar el historial).
    public void desactivar(String codigo) throws SQLException {
        try (Connection c = ConexionDB.getConnection(); PreparedStatement s = c.prepareStatement("UPDATE persona SET activo=0 WHERE codigo=? AND EXISTS(SELECT 1 FROM cliente WHERE codigo=persona.codigo)")) {
            s.setString(1, codigo);
            if (s.executeUpdate() != 1) {
                throw new SQLException("Cliente no encontrado.");
            }
        }
    }

    public void reactivar(String codigo) throws SQLException {
        try (Connection c = ConexionDB.getConnection(); PreparedStatement s = c.prepareStatement("UPDATE persona SET activo=1 WHERE codigo=? AND EXISTS(SELECT 1 FROM cliente WHERE codigo=persona.codigo)")) {
            s.setString(1, codigo);
            if (s.executeUpdate() != 1) {
                throw new SQLException("Cliente no encontrado.");
            }
        }
    }
}
