package dao;

import java.sql.*;
import java.util.*;
import model.Producto;
import model.enums.TipoProducto;
import model.enums.UnidadMedida;

/**
 * Persiste productos y movimientos de stock y ejecuta búsquedas parametrizadas.
 */
public class ProductoDAO {

    private static final String CAMPOS = "codigo,nombre,tipo,precio,stock,stock_minimo,activo,marca,contenido,unidad_medida";
    private static final String BUSQUEDA = "CONCAT(marca,N' ',nombre,N' ',CONVERT(varchar(30),contenido),N' ',CASE unidad_medida WHEN 'GRAMO' THEN 'g gramo' WHEN 'KILOGRAMO' THEN 'kg kilogramo' WHEN 'MILILITRO' THEN 'ml mililitro' WHEN 'LITRO' THEN 'l litro' WHEN 'UNIDAD' THEN 'ud unidad' ELSE '' END) COLLATE Latin1_General_100_CI_AI";

    private static Producto leer(ResultSet r) throws SQLException {
        String unidad = r.getString("unidad_medida");
        return new Producto(r.getString("codigo"), r.getString("nombre"), TipoProducto.valueOf(r.getString("tipo")), r.getBigDecimal("precio"), r.getInt("stock"), r.getInt("stock_minimo"), r.getBoolean("activo"), r.getString("marca"), r.getBigDecimal("contenido"), unidad == null ? null : UnidadMedida.valueOf(unidad));
    }

    public List<Producto> listar() throws SQLException {
        return buscar("", true, false);
    }

    public List<Producto> buscar(String texto, boolean incluirInactivos, boolean venta) throws SQLException {
        String limpio = texto == null ? "" : texto.trim();
        if (limpio.length() > 100) {
            throw new IllegalArgumentException("Búsqueda: máximo 100 caracteres.");
        }
        if (venta && limpio.length() < 2) {
            return List.of();
        }
        String[] palabras = limpio.isEmpty() ? new String[0] : limpio.split("\\s+");
        StringBuilder sql = new StringBuilder("SELECT ").append(venta ? "TOP (20) " : "").append(CAMPOS).append(" FROM dbo.producto WHERE 1=1");
        if (venta) {
            sql.append(" AND activo=1 AND tipo='VENTA' AND stock>0");
        } else if (!incluirInactivos) {
            sql.append(" AND activo=1");
        }
        for (String palabra : palabras) {
            sql.append(" AND ").append(BUSQUEDA).append(" LIKE ? ESCAPE '~'");
        }
        sql.append(" ORDER BY marca,nombre,contenido,unidad_medida,codigo");
        List<Producto> out = new ArrayList<>();
        try (Connection c = ConexionDB.getConnection(); PreparedStatement s = c.prepareStatement(sql.toString())) {
            if (venta) {
                s.setQueryTimeout(10);
            }
            for (int i = 0; i < palabras.length; i++) {
                s.setNString(i + 1, "%" + escaparLike(palabras[i]) + "%");
            }
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    out.add(leer(r));
                }
            }
        }
        return out;
    }

    // Escapa los comodines de LIKE para buscarlos como texto literal (ESCAPE '~').
    private static String escaparLike(String s) {
        return s.replace("~", "~~").replace("%", "~%").replace("_", "~_").replace("[", "~[");
    }

    private static void presentacion(PreparedStatement s, int i, Producto p) throws SQLException {
        s.setNString(i, p.marca());
        if (p.contenido() == null) {
            s.setNull(i + 1, Types.DECIMAL);
            s.setNull(i + 2, Types.VARCHAR);
        } else {
            s.setBigDecimal(i + 1, p.contenido());
            s.setString(i + 2, p.unidadMedida().name());
        }
    }

    // Códigos 2601/2627 = violación de índice único en SQL Server -> mensaje claro.
    private static void duplicado(SQLException e) throws SQLException {
        if (e.getErrorCode() == 2601 || e.getErrorCode() == 2627) {
            throw new IllegalArgumentException("Ya existe un producto con esa marca, nombre y presentación (incluidos inactivos).", e);
        }
        throw e;
    }

    public void crear(Producto p) throws SQLException {
        try (Connection c = ConexionDB.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement s = c.prepareStatement("INSERT INTO dbo.producto(" + CAMPOS + ") VALUES(?,?,?,?,?,?,?,?,?,?)")) {
                    s.setString(1, p.codigo());
                    s.setNString(2, p.nombre());
                    s.setString(3, p.tipo().name());
                    s.setBigDecimal(4, p.precio());
                    s.setInt(5, p.stock());
                    s.setInt(6, p.stockMinimo());
                    s.setBoolean(7, p.activo());
                    presentacion(s, 8, p);
                    s.executeUpdate();
                }
                if (p.stock() > 0) {
                    movimiento(c, p.codigo(), p.stock(), "INICIAL");
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                duplicado(e);
            } catch (RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    /**
     * La edición no cambia stock, tipo ni estado: se gestionan por operaciones
     * separadas.
     */
    public void editar(Producto p) throws SQLException {
        try (Connection c = ConexionDB.getConnection(); PreparedStatement s = c.prepareStatement("UPDATE dbo.producto SET nombre=?,precio=?,stock_minimo=?,marca=?,contenido=?,unidad_medida=? WHERE codigo=? AND tipo=?")) {
            s.setNString(1, p.nombre());
            s.setBigDecimal(2, p.precio());
            s.setInt(3, p.stockMinimo());
            presentacion(s, 4, p);
            s.setString(7, p.codigo());
            s.setString(8, p.tipo().name());
            if (s.executeUpdate() != 1) {
                throw new IllegalArgumentException("Producto no encontrado o tipo cambiado.");
            }
        } catch (SQLException e) {
            duplicado(e);
        }
    }

    public void cambiarEstado(String id, boolean activo) throws SQLException {
        try (Connection c = ConexionDB.getConnection(); PreparedStatement s = c.prepareStatement("UPDATE dbo.producto SET activo=? WHERE codigo=? AND activo<>?")) {
            s.setBoolean(1, activo);
            s.setString(2, id);
            s.setBoolean(3, activo);
            if (s.executeUpdate() != 1) {
                throw new IllegalArgumentException("El producto no existe o ya tiene ese estado.");
            }
        }
    }

    static void movimiento(Connection c, String id, int cantidad, String motivo) throws SQLException {
        try (PreparedStatement s = c.prepareStatement("INSERT INTO movimiento_stock(producto,cantidad,motivo) VALUES(?,?,?)")) {
            s.setString(1, id);
            s.setInt(2, cantidad);
            s.setString(3, motivo);
            s.executeUpdate();
        }
    }

    // Entrada (+) o consumo (-) de stock; la condición stock+?>=0 impide valores negativos.
    public void ajustar(String id, int cantidad, boolean consumo) throws SQLException {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("Cantidad positiva requerida.");
        }
        int delta = consumo ? -cantidad : cantidad;
        try (Connection c = ConexionDB.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement s = c.prepareStatement("UPDATE producto SET stock=stock+? WHERE codigo=? AND activo=1 AND stock+?>=0" + (consumo ? " AND tipo='INSUMO'" : ""))) {
                    s.setInt(1, delta);
                    s.setString(2, id);
                    s.setInt(3, delta);
                    if (s.executeUpdate() != 1) {
                        throw new IllegalArgumentException("Stock insuficiente o producto inválido.");
                    }
                }
                movimiento(c, id, delta, consumo ? "CONSUMO" : "ENTRADA");
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }
}
