package dao;

import java.sql.*;
import java.time.*;
import java.math.*;
import java.util.*;
import model.CierreCaja;
import model.enums.MetodoPago;

/**
 * Consulta y persiste cierres diarios y controla la disponibilidad de caja.
 */
public class CierreCajaDAO {
    // Bloqueo de la fecha compartido por cobros, ventas y cierre dentro de sus transacciones.

    static boolean bloqueada(Connection c, LocalDate fecha) throws SQLException {
        try (PreparedStatement s = c.prepareStatement("SELECT fecha FROM cierre_caja WITH (UPDLOCK,HOLDLOCK) WHERE fecha=?")) {
            s.setObject(1, fecha);
            try (ResultSet r = s.executeQuery()) {
                return r.next();
            }
        }
    }

    static void exigirAbierta(Connection c, LocalDate fecha) throws SQLException {
        if (bloqueada(c, fecha)) {
            throw new IllegalStateException("La caja de esa fecha ya está cerrada.");
        }
    }

    private CierreCaja leer(Connection c, LocalDate fecha, boolean cerrada) throws SQLException {
        String sql = cerrada ? "SELECT tipo,metodo,total FROM detalle_cierre_caja WHERE fecha=?" : "SELECT 'SERVICIOS' tipo,metodo_pago metodo,SUM(total) total FROM atencion WHERE pagada=1 AND fecha_pago>=? AND fecha_pago<? GROUP BY metodo_pago UNION ALL SELECT 'PRODUCTOS',metodo_pago,SUM(total) FROM venta WHERE fecha>=? AND fecha<? GROUP BY metodo_pago";
        Map<String, BigDecimal> montos = new HashMap<>();
        try (PreparedStatement s = c.prepareStatement(sql)) {
            if (cerrada) {
                s.setObject(1, fecha);
            } else {
                for (int i = 1; i <= 3; i += 2) {
                    s.setObject(i, fecha.atStartOfDay());
                    s.setObject(i + 1, fecha.plusDays(1).atStartOfDay());
                }
            }
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    montos.put(r.getString(1) + r.getString(2), r.getBigDecimal(3));
                }
            }
        }
        List<CierreCaja.Linea> lineas = new ArrayList<>();
        for (String tipo : List.of("SERVICIOS", "PRODUCTOS")) {
            for (MetodoPago m : MetodoPago.values()) {
                lineas.add(new CierreCaja.Linea(tipo, m, montos.getOrDefault(tipo + m.name(), BigDecimal.ZERO.setScale(2))));
            }
        }
        return new CierreCaja(fecha, cerrada, lineas);
    }

    public CierreCaja consultar(LocalDate fecha) throws SQLException {
        try (Connection c = ConexionDB.getConnection()) {
            c.setAutoCommit(false);
            try {
                var caja = leer(c, fecha, bloqueada(c, fecha));
                c.commit();
                return caja;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    // Cierre definitivo: guarda totales por tipo y método (INSERT en lote con executeBatch).
    public CierreCaja cerrar(LocalDate fecha) throws SQLException {
        try (Connection c = ConexionDB.getConnection()) {
            c.setAutoCommit(false);
            try {
                exigirAbierta(c, fecha);
                CierreCaja caja = leer(c, fecha, false);
                try (PreparedStatement s = c.prepareStatement("INSERT INTO cierre_caja(fecha) VALUES(?)")) {
                    s.setObject(1, fecha);
                    s.executeUpdate();
                }
                try (PreparedStatement s = c.prepareStatement("INSERT INTO detalle_cierre_caja(fecha,tipo,metodo,total) VALUES(?,?,?,?)")) {
                    for (var l : caja.lineas()) {
                        s.setObject(1, fecha);
                        s.setString(2, l.tipo());
                        s.setString(3, l.metodo().name());
                        s.setBigDecimal(4, l.total());
                        s.addBatch();
                    }
                    s.executeBatch();
                }
                c.commit();
                return new CierreCaja(fecha, true, caja.lineas());
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }
}
