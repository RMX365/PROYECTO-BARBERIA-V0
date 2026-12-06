package dao;

import java.sql.*;
import java.util.*;
import model.CategoriaServicio;

/**
 * Consulta y registra categorías del catálogo.
 */
public class CategoriaServicioDAO {

    public void crear(CategoriaServicio categoria) throws SQLException {
        try (Connection c = ConexionDB.getConnection(); PreparedStatement s = c.prepareStatement("INSERT INTO categoria_servicio(codigo,nombre) VALUES(?,?)")) {
            s.setString(1, categoria.codigo());
            s.setString(2, categoria.nombre());
            s.executeUpdate();
        }
    }

    public List<CategoriaServicio> listar() throws SQLException {
        List<CategoriaServicio> lista = new ArrayList<>();
        try (Connection c = ConexionDB.getConnection(); PreparedStatement s = c.prepareStatement("SELECT codigo,nombre FROM categoria_servicio ORDER BY nombre"); ResultSet r = s.executeQuery()) {
            while (r.next()) {
                lista.add(new CategoriaServicio(r.getString(1), r.getString(2)));
            }
        }
        return lista;
    }
}
