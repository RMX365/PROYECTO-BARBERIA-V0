package dao;

import java.sql.*;
import java.util.*;
import java.time.LocalDate;
import java.math.BigDecimal;
import model.Liquidacion;

/**
 * Persiste liquidaciones y vincula las atenciones incluidas en una transacción.
 */
public class LiquidacionDAO {

    public List<Liquidacion> listar() throws SQLException {
        List<Liquidacion> out = new ArrayList<>();
        try (Connection c = ConexionDB.getConnection(); Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT * FROM liquidacion ORDER BY fecha DESC")) {
            while (r.next()) {
                out.add(new Liquidacion(r.getString("codigo"), r.getString("barbero"), r.getObject("fecha", LocalDate.class), r.getBigDecimal("porcentaje"), r.getBigDecimal("total"), r.getInt("cantidad")));
            }
        }
        return out;
    }

    // Liquidación diaria por barbero: exige pagos completos, suma las atenciones pagadas no liquidadas y las marca.
    public Liquidacion cerrar(String barbero, LocalDate fecha, BigDecimal porcentaje) throws SQLException {
        try (Connection c = ConexionDB.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement s = c.prepareStatement("SELECT codigo FROM barbero WITH (UPDLOCK,HOLDLOCK) WHERE codigo=?")) {
                    s.setString(1, barbero);
                    try (ResultSet r = s.executeQuery()) {
                        if (!r.next()) {
                            throw new IllegalArgumentException("Barbero inexistente.");
                        }
                    }
                }
                try (PreparedStatement s = c.prepareStatement("SELECT 1 FROM atencion WHERE barbero=? AND fecha<=? AND pagada=0")) {
                    s.setString(1, barbero);
                    s.setObject(2, fecha);
                    try (ResultSet r = s.executeQuery()) {
                        if (r.next()) {
                            throw new IllegalStateException("Hay atenciones pendientes de pago. Registre sus pagos antes de liquidar.");
                        }
                    }
                }
                // Solo atenciones cobradas en la fecha elegida y todavía no liquidadas.
                List<String> ids = new ArrayList<>();
                BigDecimal total = BigDecimal.ZERO;
                try (PreparedStatement s = c.prepareStatement("SELECT codigo,total FROM atencion WITH (UPDLOCK,HOLDLOCK) WHERE barbero=? AND fecha_pago>=? AND fecha_pago<? AND pagada=1 AND liquidada=0")) {
                    s.setString(1, barbero);
                    s.setObject(2, fecha.atStartOfDay());
                    s.setObject(3, fecha.plusDays(1).atStartOfDay());
                    try (ResultSet r = s.executeQuery()) {
                        while (r.next()) {
                            ids.add(r.getString(1));
                            total = total.add(r.getBigDecimal(2));
                        }
                    }
                }
                if (ids.isEmpty()) {
                    throw new IllegalArgumentException("No hay atenciones pagadas pendientes.");
                }
                Liquidacion l = new Liquidacion(UUID.randomUUID().toString(), barbero, fecha, porcentaje, total, ids.size());
                try (PreparedStatement s = c.prepareStatement("INSERT INTO liquidacion(codigo,barbero,fecha,porcentaje,total,cantidad,monto_barbero) VALUES(?,?,?,?,?,?,?)")) {
                    s.setString(1, l.codigo());
                    s.setString(2, barbero);
                    s.setObject(3, fecha);
                    s.setBigDecimal(4, porcentaje);
                    s.setBigDecimal(5, total);
                    s.setInt(6, ids.size());
                    s.setBigDecimal(7, l.montoBarbero());
                    s.executeUpdate();
                }
                try (PreparedStatement s = c.prepareStatement("UPDATE atencion SET liquidada=1,liquidacion_id=? WHERE codigo=? AND liquidada=0")) {
                    for (String id : ids) {
                        s.setString(1, l.codigo());
                        s.setString(2, id);
                        if (s.executeUpdate() != 1) {
                            throw new SQLException("Atención ya liquidada.");
                        }
                    }
                }
                c.commit();
                return l;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }
}
