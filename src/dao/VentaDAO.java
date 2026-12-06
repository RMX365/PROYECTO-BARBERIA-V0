package dao;

import java.sql.*;
import java.util.*;
import java.math.BigDecimal;
import model.*;

/**
 * Registra ventas y descuentos de stock dentro de una misma transacción.
 */
public class VentaDAO {

    public record Fila(String codigo, String fecha, String metodo, BigDecimal total) {}

    public List<Fila> listar() throws SQLException {
        List<Fila> out = new ArrayList<>();
        try (Connection c = ConexionDB.getConnection(); Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT * FROM venta ORDER BY fecha DESC")) {
            while (r.next()) {
                out.add(new Fila(r.getString("codigo"), r.getString("fecha"), r.getString("metodo_pago"), r.getBigDecimal("total")));
            }
        }
        return out;
    }

    // Venta: INSERT cabecera + por producto UPDATE condicional de stock (stock>=cantidad) + detalle + movimiento; todo en una transacción.
    public void guardar(Venta v) throws SQLException {
        try (Connection c = ConexionDB.getConnection()) {
            c.setAutoCommit(false);
            try {
                java.time.LocalDateTime momento = java.time.LocalDateTime.now();
                CierreCajaDAO.exigirAbierta(c, momento.toLocalDate());
                if (v.cliente() != null) {
                    CitaDAO.clienteActivo(c, v.cliente());
                }
                try (PreparedStatement s = c.prepareStatement("INSERT INTO venta(codigo,cliente,metodo_pago,total,fecha) VALUES(?,?,?,?,?)")) {
                    s.setString(1, v.codigo());
                    s.setString(2, v.cliente());
                    s.setString(3, v.metodo().name());
                    s.setBigDecimal(4, v.total());
                    s.setObject(5, momento);
                    s.executeUpdate();
                }
                // Orden estable de productos para reducir conflictos entre transacciones concurrentes.
                for (DetalleVenta d : v.detalles().stream().sorted(Comparator.comparing(x -> x.producto().codigo())).toList()) {
                    try (PreparedStatement s = c.prepareStatement("UPDATE producto SET stock=stock-? WHERE codigo=? AND stock>=? AND activo=1 AND tipo='VENTA' AND precio=? AND nombre=? AND marca=? AND (contenido=? OR (contenido IS NULL AND ? IS NULL)) AND (unidad_medida=? OR (unidad_medida IS NULL AND ? IS NULL))")) {
                        s.setInt(1, d.cantidad());
                        s.setString(2, d.producto().codigo());
                        s.setInt(3, d.cantidad());
                        s.setBigDecimal(4, d.producto().precio());
                        s.setNString(5, d.producto().nombre());
                        s.setNString(6, d.producto().marca());
                        if (d.producto().contenido() == null) {
                            s.setNull(7, Types.DECIMAL);
                            s.setNull(8, Types.DECIMAL);
                            s.setNull(9, Types.VARCHAR);
                            s.setNull(10, Types.VARCHAR);
                        } else {
                            s.setBigDecimal(7, d.producto().contenido());
                            s.setBigDecimal(8, d.producto().contenido());
                            s.setString(9, d.producto().unidadMedida().name());
                            s.setString(10, d.producto().unidadMedida().name());
                        }
                        if (s.executeUpdate() != 1) {
                            throw new IllegalArgumentException("Producto no disponible, stock insuficiente o datos cambiados. Retire y vuelva a buscar: " + d.producto().descripcion());
                        }
                    }
                    try (PreparedStatement s = c.prepareStatement("INSERT INTO detalle_venta(venta,producto,cantidad,precio_unitario) VALUES(?,?,?,?)")) {
                        s.setString(1, v.codigo());
                        s.setString(2, d.producto().codigo());
                        s.setInt(3, d.cantidad());
                        s.setBigDecimal(4, d.producto().precio());
                        s.executeUpdate();
                    }
                    ProductoDAO.movimiento(c, d.producto().codigo(), -d.cantidad(), "VENTA");
                }
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }
}
