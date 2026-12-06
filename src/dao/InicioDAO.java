package dao;

import model.ResumenInicio;
import java.sql.*;
import java.time.*;
import java.util.ArrayList;

/**
 * Consulta los indicadores operativos y las citas del panel de inicio.
 */
public class InicioDAO {

    public ResumenInicio consultar(LocalDateTime momento) throws SQLException {
        LocalDate dia = momento.toLocalDate();
        String sql = """
            SELECT
             (SELECT COALESCE(SUM(total),0) FROM atencion WHERE pagada=1 AND fecha_pago>=? AND fecha_pago<?),
             (SELECT COALESCE(SUM(total),0) FROM venta WHERE fecha>=? AND fecha<?),
             (SELECT COUNT(*) FROM atencion WHERE pagada=1 AND fecha_pago>=? AND fecha_pago<?),
             (SELECT COUNT(*) FROM cita WHERE fecha=? AND estado='PENDIENTE'),
             (SELECT COUNT(*) FROM producto WHERE activo=1 AND stock<=stock_minimo),
             (SELECT COUNT(*) FROM barbero b JOIN persona p ON p.codigo=b.codigo WHERE p.activo=1),
             (SELECT COUNT(DISTINCT barbero) FROM atencion WHERE pagada=1 AND liquidada=0 AND fecha_pago>=? AND fecha_pago<?),
             (SELECT COUNT(*) FROM cierre_caja WHERE fecha=?)
            """;
        String agenda = """
            SELECT TOP (6) c.hora_inicio, CONCAT(p.nombres,' ',p.apellido_paterno),
                CONCAT(b.nombres,' ',b.apellido_paterno)
            FROM cita c JOIN persona p ON p.codigo=c.cliente JOIN persona b ON b.codigo=c.barbero
            WHERE c.fecha=? AND c.estado='PENDIENTE' AND c.hora_inicio>=CAST(? AS time(0))
            ORDER BY c.hora_inicio,c.codigo
            """;
        try (Connection cn = ConexionDB.getConnection(); PreparedStatement s = cn.prepareStatement(sql); PreparedStatement a = cn.prepareStatement(agenda)) {
            Timestamp inicio = Timestamp.valueOf(dia.atStartOfDay()), fin = Timestamp.valueOf(dia.plusDays(1).atStartOfDay());
            for (int i = 1; i <= 5; i += 2) {
                s.setTimestamp(i, inicio);
                s.setTimestamp(i + 1, fin);
            }
            s.setDate(7, Date.valueOf(dia));
            s.setTimestamp(8, inicio);
            s.setTimestamp(9, fin);
            s.setDate(10, Date.valueOf(dia));
            a.setDate(1, Date.valueOf(dia));
            a.setString(2, Time.valueOf(momento.toLocalTime()).toString());
            var proximas = new ArrayList<ResumenInicio.ProximaCita>();
            try (ResultSet r = a.executeQuery()) {
                while (r.next()) {
                    proximas.add(new ResumenInicio.ProximaCita(r.getTime(1).toLocalTime(), r.getString(2), r.getString(3)));
                }
            }
            try (ResultSet r = s.executeQuery()) {
                r.next();
                return new ResumenInicio(r.getBigDecimal(1), r.getBigDecimal(2), r.getInt(3), r.getInt(4), r.getInt(5), r.getInt(6), r.getInt(7), r.getInt(8) > 0, proximas);
            }
        }
    }
}
