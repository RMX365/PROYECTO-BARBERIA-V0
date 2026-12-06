package dao;

import model.Barbero;
import model.enums.TipoDocumento;
import java.sql.*;
import java.util.*;

/**
 * Persiste los datos personales y horarios de los barberos.
 */
public class BarberoDAO {

    public void guardar(Barbero b, boolean nuevo) throws SQLException {
        try (Connection c = ConexionDB.getConnection()) {
            c.setAutoCommit(false);
            try {
                PersonaDAO.guardar(c, b, nuevo);
                try (PreparedStatement s = c.prepareStatement(nuevo ? "INSERT INTO barbero(hora_inicio,hora_fin,codigo) VALUES(?,?,?)" : "UPDATE barbero SET hora_inicio=?,hora_fin=? WHERE codigo=?")) {
                    s.setTime(1, Time.valueOf(b.getHoraInicio()));
                    s.setTime(2, Time.valueOf(b.getHoraFin()));
                    s.setString(3, b.getCodigo());
                    if (s.executeUpdate() != 1) {
                        throw new SQLException("Barbero no encontrado.");
                    }
                }
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public List<Barbero> listar() throws SQLException {
        List<Barbero> lista = new ArrayList<>();
        try (Connection c = ConexionDB.getConnection(); PreparedStatement s = c.prepareStatement("SELECT p.*,b.hora_inicio,b.hora_fin FROM persona p JOIN barbero b ON b.codigo=p.codigo ORDER BY p.nombres"); ResultSet r = s.executeQuery()) {
            while (r.next()) {
                lista.add(new Barbero(r.getString("codigo"), TipoDocumento.valueOf(r.getString("tipo_documento")), r.getString("numero_documento"), r.getString("nombres"), r.getString("apellido_paterno"), r.getString("apellido_materno"), r.getString("celular"), r.getBoolean("activo"), r.getTime("hora_inicio").toLocalTime(), r.getTime("hora_fin").toLocalTime()));
            }
        }
        return lista;
    }
}
