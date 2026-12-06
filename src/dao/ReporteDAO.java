package dao;

import java.sql.*;
import java.time.*;
import java.util.*;
import model.Reporte;

/**
 * Consulta ingresos y frecuencia de servicios mediante SQL.
 */
public class ReporteDAO {

    public List<Reporte.Ingreso> ingresos(LocalDate inicio, LocalDate fin, boolean mensual) throws SQLException {
        String periodo = mensual ? "CONVERT(char(7),momento,120)" : "CONVERT(char(10),momento,120)";
        String sql = "SELECT " + periodo + " periodo,SUM(servicios) servicios,SUM(productos) productos FROM (SELECT fecha_pago momento,total servicios,CAST(0 AS decimal(12,2)) productos FROM atencion WHERE pagada=1 AND fecha_pago>=? AND fecha_pago<? UNION ALL SELECT fecha,CAST(0 AS decimal(12,2)),total FROM venta WHERE fecha>=? AND fecha<?) x GROUP BY " + periodo + " ORDER BY periodo";
        List<Reporte.Ingreso> out = new ArrayList<>();
        try (Connection c = ConexionDB.getConnection(); PreparedStatement s = c.prepareStatement(sql)) {
            rango(s, inicio, fin, 1);
            rango(s, inicio, fin, 3);
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    out.add(new Reporte.Ingreso(r.getString(1), r.getBigDecimal(2), r.getBigDecimal(3)));
                }
            }
        }
        return out;
    }

    public List<Reporte.Servicio> servicios(LocalDate inicio, LocalDate fin) throws SQLException {
        List<Reporte.Servicio> out = new ArrayList<>();
        String sql = "SELECT i.nombre,COUNT_BIG(*) cantidad FROM detalle_atencion d JOIN atencion a ON a.codigo=d.atencion JOIN item_servicio i ON i.codigo=d.servicio WHERE a.pagada=1 AND a.fecha_pago>=? AND a.fecha_pago<? GROUP BY i.codigo,i.nombre ORDER BY cantidad DESC,i.nombre";
        try (Connection c = ConexionDB.getConnection(); PreparedStatement s = c.prepareStatement(sql)) {
            rango(s, inicio, fin, 1);
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    out.add(new Reporte.Servicio(r.getString(1), r.getLong(2)));
                }
            }
        }
        return out;
    }

    private void rango(PreparedStatement s, LocalDate i, LocalDate f, int n) throws SQLException {
        s.setObject(n, i.atStartOfDay());
        s.setObject(n + 1, f.plusDays(1).atStartOfDay());
    }
}
