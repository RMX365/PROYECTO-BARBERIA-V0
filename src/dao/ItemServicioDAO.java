package dao;

import java.sql.*;
import java.util.*;
import model.*;

/**
 * Persiste los servicios, combos y su relación de componentes.
 */
public class ItemServicioDAO {

    public void guardar(ItemServicio item, boolean nuevo) throws SQLException {
        try (Connection c = ConexionDB.getConnection()) {
            c.setAutoCommit(false);
            try {
                String tipo = item instanceof Combo ? "COMBO" : "INDIVIDUAL";
                String sql = nuevo ? "INSERT INTO item_servicio(nombre,precio,duracion_min,activo,tipo,codigo) VALUES(?,?,?,?,?,?)" : "UPDATE item_servicio SET nombre=?,precio=?,duracion_min=?,activo=? WHERE tipo=? AND codigo=?";
                try (PreparedStatement s = c.prepareStatement(sql)) {
                    s.setString(1, item.getNombre());
                    s.setBigDecimal(2, item.getPrecio());
                    s.setInt(3, item.getDuracion());
                    s.setBoolean(4, item.isActivo());
                    s.setString(5, tipo);
                    s.setString(6, item.getCodigo());
                    if (s.executeUpdate() != 1) {
                        throw new SQLException("Servicio no encontrado.");
                    }
                }
                if (item instanceof ServicioIndividual individual) {
                    try (PreparedStatement s = c.prepareStatement(nuevo ? "INSERT INTO servicio_individual(categoria,codigo) VALUES(?,?)" : "UPDATE servicio_individual SET categoria=? WHERE codigo=?")) {
                        s.setString(1, individual.getCategoria().codigo());
                        s.setString(2, item.getCodigo());
                        s.executeUpdate();
                    }
                } else if (item instanceof Combo combo) {
                    if (nuevo)try (PreparedStatement s = c.prepareStatement("INSERT INTO combo(codigo) VALUES(?)")) {
                        s.setString(1, item.getCodigo());
                        s.executeUpdate();
                    }
                    try (PreparedStatement s = c.prepareStatement("DELETE FROM combo_servicio WHERE combo=?")) {
                        s.setString(1, item.getCodigo());
                        s.executeUpdate();
                    }
                    try (PreparedStatement s = c.prepareStatement("INSERT INTO combo_servicio(combo,servicio) SELECT ?,codigo FROM item_servicio WHERE codigo=? AND activo=1 AND tipo='INDIVIDUAL'")) {
                        for (ServicioIndividual v : combo.getServicios()) {
                            s.setString(1, item.getCodigo());
                            s.setString(2, v.getCodigo());
                            if (s.executeUpdate() != 1) {
                                throw new SQLException("Servicio del combo inactivo o inexistente.");
                            }
                        }
                    }
                }
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public List<ItemServicio> listar() throws SQLException {
        Map<String, ServicioIndividual> individuales = new LinkedHashMap<>();
        List<ItemServicio> lista = new ArrayList<>();
        try (Connection c = ConexionDB.getConnection()) {
            try (PreparedStatement s = c.prepareStatement("SELECT i.*,cat.codigo AS cat_codigo,cat.nombre AS cat_nombre FROM item_servicio i JOIN servicio_individual si ON i.codigo=si.codigo JOIN categoria_servicio cat ON cat.codigo=si.categoria ORDER BY i.nombre"); ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    ServicioIndividual v = new ServicioIndividual(r.getString("codigo"), r.getString("nombre"), r.getBigDecimal("precio"), r.getInt("duracion_min"), r.getBoolean("activo"), new CategoriaServicio(r.getString("cat_codigo"), r.getString("cat_nombre")));
                    individuales.put(v.getCodigo(), v);
                    lista.add(v);
                }
            }
            Map<String, List<ServicioIndividual>> miembros = new HashMap<>();
            try (PreparedStatement s = c.prepareStatement("SELECT combo,servicio FROM combo_servicio"); ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    miembros.computeIfAbsent(r.getString(1), k -> new ArrayList<>()).add(individuales.get(r.getString(2)));
                }
            }
            try (PreparedStatement s = c.prepareStatement("SELECT * FROM item_servicio WHERE tipo='COMBO' ORDER BY nombre"); ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    lista.add(new Combo(r.getString("codigo"), r.getString("nombre"), r.getBigDecimal("precio"), r.getInt("duracion_min"), r.getBoolean("activo"), miembros.getOrDefault(r.getString("codigo"), List.of())));
                }
            }
        }
        return lista;
    }

    public void desactivar(String codigo) throws SQLException {
        try (Connection c = ConexionDB.getConnection(); PreparedStatement s = c.prepareStatement("UPDATE item_servicio SET activo=0 WHERE codigo=? AND NOT EXISTS(SELECT 1 FROM combo_servicio cs JOIN item_servicio i ON i.codigo=cs.combo WHERE cs.servicio=? AND i.activo=1)")) {
            s.setString(1, codigo);
            s.setString(2, codigo);
            if (s.executeUpdate() != 1) {
                throw new SQLException("No encontrado o pertenece a un combo activo.");
            }
        }
    }

    public record ComboAfectado(String codigo, String nombre) {}

    private List<ComboAfectado> combosAfectados(Connection c, String codigo, boolean bloquear) throws SQLException {
        String sql = "SELECT i.codigo,i.nombre FROM combo_servicio cs " + (bloquear ? "WITH (UPDLOCK,HOLDLOCK) " : "") + "JOIN item_servicio i " + (bloquear ? "WITH (UPDLOCK,HOLDLOCK) " : "") + "ON i.codigo=cs.combo WHERE cs.servicio=? AND i.activo=1 ORDER BY i.codigo";
        List<ComboAfectado> lista = new ArrayList<>();
        try (PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, codigo);
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    lista.add(new ComboAfectado(r.getString(1), r.getString(2)));
                }
            }
        }
        return lista;
    }

    public List<ComboAfectado> combosAfectados(String codigo) throws SQLException {
        try (Connection c = ConexionDB.getConnection()) {
            return combosAfectados(c, codigo, false);
        }
    }

    public void desactivarConCombos(String codigo, List<ComboAfectado> confirmados) throws SQLException {
        try (Connection c = ConexionDB.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement s = c.prepareStatement("SELECT activo FROM item_servicio WITH (UPDLOCK,HOLDLOCK) WHERE codigo=?")) {
                    s.setString(1, codigo);
                    try (ResultSet r = s.executeQuery()) {
                        if (!r.next()) {
                            throw new IllegalArgumentException("Servicio inexistente.");
                        }
                    }
                }
                var actuales = combosAfectados(c, codigo, true);
                if (!actuales.equals(confirmados)) {
                    throw new IllegalStateException("Los combos afectados cambiaron. Actualice y confirme nuevamente.");
                }
                try (PreparedStatement s = c.prepareStatement("UPDATE item_servicio SET activo=0 WHERE codigo=?")) {
                    for (var combo : actuales) {
                        s.setString(1, combo.codigo());
                        s.executeUpdate();
                    }
                    s.setString(1, codigo);
                    if (s.executeUpdate() != 1) {
                        throw new SQLException("Servicio no encontrado.");
                    }
                }
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }
}
