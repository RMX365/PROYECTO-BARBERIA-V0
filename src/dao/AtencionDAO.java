package dao;

import java.sql.*;
import java.time.*;
import java.util.*;
import java.math.BigDecimal;
import model.*;
import model.enums.MetodoPago;

/**
 * Persiste atenciones, detalles y cobros; coordina los bloqueos y transacciones financieras.
 */
public class AtencionDAO {

    private static final String COL_CLIENTE_NOMBRE = "cliente_nombre";
    private static final String COL_BARBERO_NOMBRE = "barbero_nombre";
    private static final String COL_METODO_PAGO = "metodo_pago";
    private static final String COL_MONTO_DESCUENTO = "monto_descuento";
    private static final String PENDIENTE_PAGO = "pagada=0";

    public record Fila(String codigo, String cliente, String barbero, LocalDate fecha, BigDecimal total, boolean pagada, String metodo, String servicios, String clienteCodigo, BigDecimal descuento) {}

    public List<Fila> listar(String cliente) throws SQLException {
        String sql = "SELECT a.*,CONCAT(p.nombres,' ',p.apellido_paterno) cliente_nombre,CONCAT(b.nombres,' ',b.apellido_paterno) barbero_nombre,(SELECT STRING_AGG(CONVERT(nvarchar(max),i.nombre),', ') FROM detalle_atencion d JOIN item_servicio i ON i.codigo=d.servicio WHERE d.atencion=a.codigo) servicios FROM atencion a JOIN persona p ON p.codigo=a.cliente JOIN persona b ON b.codigo=a.barbero WHERE (? IS NULL OR a.cliente=?) ORDER BY a.fecha DESC,a.codigo";
        List<Fila> filas = new ArrayList<>();
        try (Connection c = ConexionDB.getConnection(); PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, cliente);
            s.setString(2, cliente);
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    filas.add(new Fila(r.getString("codigo"), r.getString(COL_CLIENTE_NOMBRE), r.getString(COL_BARBERO_NOMBRE), r.getObject("fecha", LocalDate.class), r.getBigDecimal("total"), r.getBoolean("pagada"), r.getString(COL_METODO_PAGO), r.getString("servicios"), r.getString("cliente"), r.getBigDecimal(COL_MONTO_DESCUENTO)));
                }
            }
        }
        return filas;
    }

    public String ticket(String id) throws SQLException {
        try (Connection c = ConexionDB.getConnection()) {
            String sql = "SELECT a.*,CONCAT(p.nombres,' ',p.apellido_paterno,' ',p.apellido_materno) cliente_nombre,CONCAT(b.nombres,' ',b.apellido_paterno,' ',b.apellido_materno) barbero_nombre FROM atencion a JOIN persona p ON a.cliente=p.codigo JOIN persona b ON a.barbero=b.codigo WHERE a.codigo=? AND a.pagada=1";
            String cliente, barbero, metodo;
            LocalDateTime fecha;
            BigDecimal total, descuento;
            try (PreparedStatement s = c.prepareStatement(sql)) {
                s.setString(1, id);
                try (ResultSet r = s.executeQuery()) {
                    if (!r.next()) {
                        throw new IllegalArgumentException("Seleccione una atención pagada.");
                    }
                    cliente = r.getString(COL_CLIENTE_NOMBRE);
                    barbero = r.getString(COL_BARBERO_NOMBRE);
                    metodo = r.getString(COL_METODO_PAGO);
                    fecha = r.getObject("fecha_pago", LocalDateTime.class);
                    total = r.getBigDecimal("total");
                    descuento = r.getBigDecimal(COL_MONTO_DESCUENTO);
                }
            }
            List<String> detalles = new ArrayList<>();
            try (PreparedStatement s = c.prepareStatement("SELECT i.nombre,d.precio FROM detalle_atencion d JOIN item_servicio i ON i.codigo=d.servicio WHERE d.atencion=? ORDER BY i.nombre")) {
                s.setString(1, id);
                try (ResultSet r = s.executeQuery()) {
                    while (r.next()) {
                        detalles.add(r.getString(1) + " · S/ " + r.getBigDecimal(2));
                    }
                }
            }
            return util.TicketPrinter.generar(id, cliente, barbero, fecha, metodo, detalles, total.add(descuento), descuento, total);
        }
    }

    // Cambia el estado y copia los detalles históricos en una sola transacción.
    public void desdeCita(String cita) throws SQLException {
        String id = UUID.randomUUID().toString();
        try (Connection c = ConexionDB.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement s = c.prepareStatement("UPDATE cita SET estado='ATENDIDA' WHERE codigo=? AND estado='PENDIENTE' AND fecha<=?")) {
                    s.setString(1, cita);
                    s.setObject(2, LocalDate.now());
                    if (s.executeUpdate() != 1) {
                        throw new IllegalStateException("La cita no está pendiente o es futura.");
                    }
                }
                try (PreparedStatement s = c.prepareStatement("INSERT INTO atencion(codigo,cliente,barbero,cita,fecha,total) SELECT ?,cliente,barbero,codigo,?,(SELECT SUM(precio) FROM detalle_cita WHERE cita=c.codigo) FROM cita c WHERE codigo=?")) {
                    s.setString(1, id);
                    s.setObject(2, LocalDate.now());
                    s.setString(3, cita);
                    s.executeUpdate();
                }
                try (PreparedStatement s = c.prepareStatement("INSERT INTO detalle_atencion(atencion,servicio,precio,duracion_min) SELECT ?,servicio,precio,duracion_min FROM detalle_cita WHERE cita=?")) {
                    s.setString(1, id);
                    s.setString(2, cita);
                    s.executeUpdate();
                }
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public void guardar(Atencion a) throws SQLException {
        try (Connection c = ConexionDB.getConnection()) {
            c.setAutoCommit(false);
            try {
                CitaDAO.clienteActivo(c, a.getCliente());
                try (PreparedStatement s = c.prepareStatement("SELECT 1 FROM barbero b JOIN persona p ON p.codigo=b.codigo WHERE b.codigo=? AND p.activo=1")) {
                    s.setString(1, a.getBarbero());
                    try (ResultSet r = s.executeQuery()) {
                        if (!r.next()) {
                            throw new IllegalArgumentException("Barbero inactivo.");
                        }
                    }
                }
                try (PreparedStatement s = c.prepareStatement("INSERT INTO atencion(codigo,cliente,barbero,fecha,total) VALUES(?,?,?,?,?)")) {
                    s.setString(1, a.getCodigo());
                    s.setString(2, a.getCliente());
                    s.setString(3, a.getBarbero());
                    s.setObject(4, a.getFecha());
                    s.setBigDecimal(5, a.calcularTotal());
                    s.executeUpdate();
                }
                try (PreparedStatement s = c.prepareStatement("INSERT INTO detalle_atencion(atencion,servicio,precio,duracion_min) SELECT ?,codigo,precio,duracion_min FROM item_servicio WHERE codigo=? AND activo=1 AND precio=? AND duracion_min=?")) {
                    for (DetalleAtencion d : a.getDetalles()) {
                        s.setString(1, a.getCodigo());
                        s.setString(2, d.servicio().getCodigo());
                        s.setBigDecimal(3, d.precio());
                        s.setInt(4, d.duracionMin());
                        if (s.executeUpdate() != 1) {
                            throw new IllegalArgumentException("Catálogo cambiado; actualice.");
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

    public void pagar(String id, MetodoPago metodo) throws SQLException {
        pagar(id, metodo, false);
    }

    // Cobro: en una transacción marca la atención pagada, aplica el descuento y suma una visita. Si algo falla -> rollback.
    public void pagar(String id, MetodoPago metodo, boolean aplicar) throws SQLException {
        Objects.requireNonNull(metodo, "Seleccione método de pago.");
        LocalDateTime momento = LocalDateTime.now();
        try (Connection c = ConexionDB.getConnection()) {
            c.setAutoCommit(false);
            try {
                CierreCajaDAO.exigirAbierta(c, momento.toLocalDate());
                String barberoBloqueado;
                try (PreparedStatement s = c.prepareStatement("SELECT b.codigo FROM barbero b WITH (UPDLOCK,HOLDLOCK) JOIN atencion a ON a.barbero=b.codigo WHERE a.codigo=?")) {
                    s.setString(1, id);
                    try (ResultSet r = s.executeQuery()) {
                        if (!r.next()) {
                            throw new IllegalArgumentException("Atención inexistente.");
                        }
                        barberoBloqueado = r.getString(1);
                    }
                }
                try (PreparedStatement s = c.prepareStatement("SELECT 1 FROM liquidacion l JOIN atencion a ON a.barbero=l.barbero WHERE a.codigo=? AND l.fecha=?")) {
                    s.setString(1, id);
                    s.setObject(2, momento.toLocalDate());
                    try (ResultSet r = s.executeQuery()) {
                        if (r.next()) {
                            throw new IllegalStateException("El barbero ya fue liquidado hoy. No se permiten más cobros para este día.");
                        }
                    }
                }
                String cliente;
                BigDecimal subtotal;
                // pagada=0 evita cobrar dos veces; UPDLOCK,HOLDLOCK bloquea la fila hasta el commit.
                try (PreparedStatement s = c.prepareStatement("SELECT cliente,total,barbero FROM atencion WITH (UPDLOCK,HOLDLOCK) WHERE codigo=? AND " + PENDIENTE_PAGO)) {
                    s.setString(1, id);
                    try (ResultSet r = s.executeQuery()) {
                        if (!r.next()) {
                            throw new IllegalStateException("La atención ya fue pagada o no existe.");
                        }
                        cliente = r.getString(1);
                        subtotal = r.getBigDecimal(2);
                        if (!barberoBloqueado.equals(r.getString(3))) {
                            throw new IllegalStateException("El barbero cambió; actualice y vuelva a cobrar.");
                        }
                    }
                }
                // La regla se evalúa en el momento del pago; se conserva el porcentaje aplicado.
                BigDecimal descuento = BigDecimal.ZERO;
                Integer canje = null;
                BigDecimal porcentaje = null;
                if (aplicar) {
                    var estado = DescuentoFidelidadDAO.estado(c, cliente, true);
                    if (!estado.disponible()) {
                        throw new IllegalArgumentException("El cliente de esta atención no tiene descuento disponible.");
                    }
                    descuento = estado.regla().calcularMonto(subtotal);
                    canje = estado.visitas();
                    porcentaje = estado.regla().porcentaje();
                }
                try (PreparedStatement s = c.prepareStatement("UPDATE atencion SET pagada=1,metodo_pago=?,fecha_pago=?,total=?,monto_descuento=?,visitas_canje=?,porcentaje_descuento=? WHERE codigo=? AND " + PENDIENTE_PAGO)) {
                    s.setString(1, metodo.name());
                    s.setObject(2, momento);
                    s.setBigDecimal(3, subtotal.subtract(descuento));
                    s.setBigDecimal(4, descuento);
                    s.setObject(5, canje, Types.INTEGER);
                    s.setBigDecimal(6, porcentaje);
                    s.setString(7, id);
                    if (s.executeUpdate() != 1) {
                        throw new IllegalStateException("La atención ya fue pagada o no existe.");
                    }
                }
                try (PreparedStatement s = c.prepareStatement("UPDATE cliente SET visitas=visitas+1 WHERE codigo=(SELECT cliente FROM atencion WHERE codigo=?)")) {
                    s.setString(1, id);
                    if (s.executeUpdate() != 1) {
                        throw new SQLException("No se pudo registrar la visita.");
                    }
                }
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    /**
     * Cambia solo la atención pendiente; la cita conserva su asignación
     * histórica.
     */
    public void cambiarBarbero(String id, String nuevo) throws SQLException {
        try (Connection c = ConexionDB.getConnection()) {
            c.setAutoCommit(false);
            try {
                String anterior;
                try (PreparedStatement s = c.prepareStatement("SELECT barbero FROM atencion WHERE codigo=? AND " + PENDIENTE_PAGO + " AND liquidada=0")) {
                    s.setString(1, id);
                    try (ResultSet r = s.executeQuery()) {
                        if (!r.next()) {
                            throw new IllegalStateException("Solo puede cambiar el barbero de una atención pendiente.");
                        }
                        anterior = r.getString(1);
                    }
                }
                // Mismo orden de bloqueo que las operaciones financieras: barbero antes de atención.
                for (String codigo : new TreeSet<>(List.of(anterior, nuevo))) {
                    try (PreparedStatement s = c.prepareStatement("SELECT p.activo FROM barbero b WITH (UPDLOCK,HOLDLOCK) JOIN persona p ON p.codigo=b.codigo WHERE b.codigo=?")) {
                        s.setString(1, codigo);
                        try (ResultSet r = s.executeQuery()) {
                            if (!r.next() || (codigo.equals(nuevo) && !r.getBoolean(1))) {
                                throw new IllegalArgumentException("Barbero inexistente o inactivo.");
                            }
                        }
                    }
                }
                try (PreparedStatement s = c.prepareStatement("UPDATE atencion SET barbero=? WHERE codigo=? AND barbero=? AND " + PENDIENTE_PAGO + " AND liquidada=0")) {
                    s.setString(1, nuevo);
                    s.setString(2, id);
                    s.setString(3, anterior);
                    if (s.executeUpdate() != 1) {
                        throw new IllegalStateException("La atención cambió o fue pagada; actualice la lista.");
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
