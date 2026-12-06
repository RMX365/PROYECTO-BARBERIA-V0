package dao;

import java.sql.*;
import model.DescuentoFidelidad;

/**
 * Persiste la regla de descuento y consulta el estado de elegibilidad del cliente.
 */
public class DescuentoFidelidadDAO {

    public record Estado(DescuentoFidelidad regla, int visitas, int ultimoCanje) {

        public boolean disponible() {
            return regla.esAplicable(visitas, ultimoCanje);
        }
    }

    public DescuentoFidelidad obtener() throws SQLException {
        try (Connection c = ConexionDB.getConnection()) {
            return obtener(c);
        }
    }

    static DescuentoFidelidad obtener(Connection c) throws SQLException {
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT * FROM descuento_fidelidad WHERE codigo=1")) {
            if (!r.next()) {
                throw new SQLException("Instale la migración 04.");
            }
            return new DescuentoFidelidad(r.getInt("visitas_requeridas"), r.getBigDecimal("porcentaje"), r.getBoolean("activo"));
        }
    }

    public void guardar(DescuentoFidelidad d) throws SQLException {
        try (Connection c = ConexionDB.getConnection(); PreparedStatement s = c.prepareStatement("UPDATE descuento_fidelidad SET visitas_requeridas=?,porcentaje=?,activo=? WHERE codigo=1")) {
            s.setInt(1, d.visitasRequeridas());
            s.setBigDecimal(2, d.porcentaje());
            s.setBoolean(3, d.activo());
            if (s.executeUpdate() != 1) {
                throw new SQLException("Regla no encontrada.");
            }
        }
    }

    public Estado estado(String id) throws SQLException {
        try (Connection c = ConexionDB.getConnection()) {
            return estado(c, id, false);
        }
    }

    static Estado estado(Connection c, String id, boolean bloqueo) throws SQLException {
        int visitas;
        try (PreparedStatement s = c.prepareStatement("SELECT visitas FROM cliente " + (bloqueo ? "WITH (UPDLOCK,HOLDLOCK) " : "") + "WHERE codigo=?")) {
            s.setString(1, id);
            try (ResultSet r = s.executeQuery()) {
                if (!r.next()) {
                    throw new IllegalArgumentException("Cliente inexistente.");
                }
                visitas = r.getInt(1);
            }
        }
        try (PreparedStatement s = c.prepareStatement("SELECT COALESCE(MAX(visitas_canje),0) FROM atencion WHERE cliente=? AND pagada=1")) {
            s.setString(1, id);
            try (ResultSet r = s.executeQuery()) {
                r.next();
                return new Estado(obtener(c), visitas, r.getInt(1));
            }
        }
    }
}
