package dao;

import java.sql.*;
import java.time.*;
import java.math.BigDecimal;
import java.util.*;
import model.*;
import model.enums.EstadoCita;

/**
 * Persiste reservas y comprueba disponibilidad dentro de transacciones SQL.
 */
public class CitaDAO {

    public record Fila(String codigo, String clienteId, String barberoId, String cliente, String barbero, LocalDate fecha, LocalTime inicio, LocalTime fin, EstadoCita estado, BigDecimal total, String motivo) {

        public String toString() {
            return inicio + " - " + cliente + " (" + barbero + ")";
        }
    }

    public List<Fila> listar(LocalDate fecha, String barbero) throws SQLException {
        String sql = "SELECT c.*, CONCAT(p.nombres,' ',p.apellido_paterno) cliente_nombre, CONCAT(b.nombres,' ',b.apellido_paterno) barbero_nombre,(SELECT SUM(d.precio) FROM detalle_cita d WHERE d.cita=c.codigo) total FROM cita c JOIN persona p ON p.codigo=c.cliente JOIN persona b ON b.codigo=c.barbero WHERE c.fecha=? AND (? IS NULL OR c.barbero=?) ORDER BY c.hora_inicio";
        List<Fila> filas = new ArrayList<>();
        try (Connection cn = ConexionDB.getConnection(); PreparedStatement s = cn.prepareStatement(sql)) {
            s.setObject(1, fecha);
            s.setString(2, barbero);
            s.setString(3, barbero);
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    filas.add(new Fila(r.getString("codigo"), r.getString("cliente"), r.getString("barbero"), r.getString("cliente_nombre"), r.getString("barbero_nombre"), r.getObject("fecha", LocalDate.class), r.getTime("hora_inicio").toLocalTime(), r.getTime("hora_fin").toLocalTime(), EstadoCita.valueOf(r.getString("estado")), r.getBigDecimal("total"), r.getString("motivo")));
                }
            }
        }
        return filas;
    }

    static void bloquearBarbero(Connection c, String id, LocalTime inicio, LocalTime fin) throws SQLException {
        try (PreparedStatement s = c.prepareStatement("SELECT b.hora_inicio,b.hora_fin,p.activo FROM barbero b WITH (UPDLOCK,HOLDLOCK) JOIN persona p ON p.codigo=b.codigo WHERE b.codigo=?")) {
            s.setString(1, id);
            try (ResultSet r = s.executeQuery()) {
                if (!r.next() || !r.getBoolean(3) || inicio.isBefore(r.getTime(1).toLocalTime()) || fin.isAfter(r.getTime(2).toLocalTime()) || !fin.isAfter(inicio)) {
                    throw new IllegalArgumentException("Horario fuera de atención o barbero inactivo.");
                }
            }
        }
    }

    static void clienteActivo(Connection c, String id) throws SQLException {
        try (PreparedStatement s = c.prepareStatement("SELECT p.activo FROM cliente cl JOIN persona p ON p.codigo=cl.codigo WHERE cl.codigo=?")) {
            s.setString(1, id);
            try (ResultSet r = s.executeQuery()) {
                if (!r.next() || !r.getBoolean(1)) {
                    throw new IllegalArgumentException("Cliente inactivo o inexistente.");
                }
            }
        }
    }

    // Solapamiento: hay otra cita del barbero con hora_inicio < fin_nuevo y hora_fin > inicio_nuevo.
    // Incluye citas atendidas; CAST mantiene ambos operandos SQL del tipo time.
    private void verificarCruce(Connection c, String id, String barbero, LocalDate fecha, LocalTime inicio, LocalTime fin) throws SQLException {
        try (PreparedStatement s = c.prepareStatement("SELECT 1 FROM cita WHERE barbero=? AND fecha=? AND estado IN ('PENDIENTE','ATENDIDA') AND codigo<>? AND hora_inicio<CAST(? AS time(0)) AND hora_fin>CAST(? AS time(0))")) {
            s.setString(1, barbero);
            s.setObject(2, fecha);
            s.setString(3, id);
            s.setString(4, Time.valueOf(fin).toString());
            s.setString(5, Time.valueOf(inicio).toString());
            try (ResultSet r = s.executeQuery()) {
                if (r.next()) {
                    throw new IllegalArgumentException("El horario se cruza con otra cita.");
                }
            }
        }
    }

    // Agendar: bloquea barbero, verifica cliente activo y cruce; luego inserta cita y detalles.
    public void guardar(Cita cita) throws SQLException {
        try (Connection c = ConexionDB.getConnection()) {
            c.setAutoCommit(false);
            try {
                bloquearBarbero(c, cita.getBarbero().getCodigo(), cita.getHoraInicio(), cita.calcularHoraFin());
                clienteActivo(c, cita.getCliente().getCodigo());
                verificarCruce(c, cita.getCodigo(), cita.getBarbero().getCodigo(), cita.getFecha(), cita.getHoraInicio(), cita.calcularHoraFin());
                try (PreparedStatement s = c.prepareStatement("INSERT INTO cita(codigo,cliente,barbero,fecha,hora_inicio,hora_fin,estado) VALUES(?,?,?,?,?,?,'PENDIENTE')")) {
                    s.setString(1, cita.getCodigo());
                    s.setString(2, cita.getCliente().getCodigo());
                    s.setString(3, cita.getBarbero().getCodigo());
                    s.setObject(4, cita.getFecha());
                    s.setTime(5, Time.valueOf(cita.getHoraInicio()));
                    s.setTime(6, Time.valueOf(cita.calcularHoraFin()));
                    s.executeUpdate();
                }
                try (PreparedStatement s = c.prepareStatement("INSERT INTO detalle_cita(cita,servicio,precio,duracion_min) SELECT ?,codigo,precio,duracion_min FROM item_servicio WHERE codigo=? AND activo=1 AND precio=? AND duracion_min=?")) {
                    for (DetalleCita d : cita.getDetalles()) {
                        s.setString(1, cita.getCodigo());
                        s.setString(2, d.servicio().getCodigo());
                        s.setBigDecimal(3, d.precio());
                        s.setInt(4, d.duracionMin());
                        if (s.executeUpdate() != 1) {
                            throw new IllegalArgumentException("Catálogo cambiado; actualice la selección.");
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

    public void cambiarEstado(String id, EstadoCita estado, String motivo) throws SQLException {
        if (estado != EstadoCita.CANCELADA && estado != EstadoCita.INASISTENCIA) {
            throw new IllegalArgumentException("Estado inválido.");
        }
        if (estado == EstadoCita.CANCELADA) {
            motivo = util.ValidadorUtil.texto(motivo, "Motivo", 250);
        }
        try (Connection c = ConexionDB.getConnection(); PreparedStatement s = c.prepareStatement("UPDATE cita SET estado=?,motivo=? WHERE codigo=? AND estado='PENDIENTE'")) {
            s.setString(1, estado.name());
            s.setString(2, motivo);
            s.setString(3, id);
            if (s.executeUpdate() != 1) {
                throw new IllegalStateException("La cita ya no está pendiente.");
            }
        }
    }

    public void reprogramar(Fila fila, LocalDate fecha, LocalTime inicio) throws SQLException {
        long minutos = Duration.between(fila.inicio(), fila.fin()).toMinutes();
        LocalTime fin = inicio.plusMinutes(minutos);
        if (LocalDateTime.of(fecha, inicio).isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Fecha u hora pasada.");
        }
        try (Connection c = ConexionDB.getConnection()) {
            c.setAutoCommit(false);
            try {
                bloquearBarbero(c, fila.barberoId(), inicio, fin);
                verificarCruce(c, fila.codigo(), fila.barberoId(), fecha, inicio, fin);
                try (PreparedStatement s = c.prepareStatement("UPDATE cita SET fecha=?,hora_inicio=?,hora_fin=? WHERE codigo=? AND estado='PENDIENTE'")) {
                    s.setObject(1, fecha);
                    s.setTime(2, Time.valueOf(inicio));
                    s.setTime(3, Time.valueOf(fin));
                    s.setString(4, fila.codigo());
                    if (s.executeUpdate() != 1) {
                        throw new IllegalStateException("Cita no pendiente.");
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
