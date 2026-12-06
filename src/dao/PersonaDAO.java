package dao;

import java.sql.*;
import model.Persona;

/**
 * Operaciones compartidas de persistencia de los datos de identidad.
 */
final class PersonaDAO {

    private PersonaDAO() {
    }

    // Recibe la Connection del llamador para participar en su transacción.
    static void guardar(Connection c, Persona p, boolean nuevo) throws SQLException {
        // nuevo=true -> INSERT; nuevo=false -> UPDATE. En ambos 'codigo' es el parámetro 8 (última columna / WHERE).
        String sql = nuevo ? "INSERT INTO persona(tipo_documento,numero_documento,nombres,apellido_paterno,apellido_materno,celular,activo,codigo) VALUES(?,?,?,?,?,?,?,?)" : "UPDATE persona SET tipo_documento=?,numero_documento=?,nombres=?,apellido_paterno=?,apellido_materno=?,celular=?,activo=? WHERE codigo=?";
        try (PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, p.getTipoDocumento().name());
            s.setString(2, p.getNumeroDocumento());
            s.setString(3, p.getNombres());
            s.setString(4, p.getApellidoPaterno());
            s.setString(5, p.getApellidoMaterno());
            s.setString(6, p.getCelular());
            s.setBoolean(7, p.isActivo());
            s.setString(8, p.getCodigo());
            if (s.executeUpdate() != 1) {
                throw new SQLException("Persona no encontrada.");
            }
        }
    }
}
