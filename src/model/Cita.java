package model;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import model.enums.EstadoCita;
import static util.ValidadorUtil.texto;

/**
 * Reserva de servicios para un cliente y barbero. Calcula el intervalo y total, y modela las
 * transiciones de una cita en memoria.
 */
public class Cita {

    private final String codigo;
    private final Cliente cliente;
    private final Barbero barbero;
    private LocalDate fecha;
    private LocalTime horaInicio;
    private EstadoCita estado;
    private String motivoCancelacion;
    private final List<DetalleCita> detalles;

    public Cita(String codigo, Cliente cliente, Barbero barbero, LocalDate fecha, LocalTime hora, List<DetalleCita> detalles) {
        this.codigo = texto(codigo, "Código", 36);
        this.cliente = Objects.requireNonNull(cliente);
        this.barbero = Objects.requireNonNull(barbero);
        this.detalles = List.copyOf(detalles);
        if (this.detalles.isEmpty()) {
            throw new IllegalArgumentException("Seleccione servicios.");
        }
        estado = EstadoCita.PENDIENTE;
        reprogramar(fecha, hora);
    }

    public String getCodigo() {
        return codigo;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public Barbero getBarbero() {
        return barbero;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public LocalTime getHoraInicio() {
        return horaInicio;
    }

    public EstadoCita getEstado() {
        return estado;
    }

    public String getMotivoCancelacion() {
        return motivoCancelacion;
    }

    public List<DetalleCita> getDetalles() {
        return detalles;
    }

    public int calcularDuracionTotal() {
        return detalles.stream().mapToInt(DetalleCita::duracionMin).sum();
    }

    public LocalTime calcularHoraFin() {
        return horaInicio.plusMinutes(calcularDuracionTotal());
    }

    public BigDecimal calcularTotal() {
        return detalles.stream().map(DetalleCita::precio).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Detecta solapamiento de citas pendientes en memoria. La agenda persistente también considera citas atendidas y verifica el cruce bajo bloqueo en CitaDAO. */
    public boolean seCruzaCon(Cita otra) {
        return !codigo.equals(otra.codigo) && estado == EstadoCita.PENDIENTE && otra.estado == EstadoCita.PENDIENTE && barbero.getCodigo().equals(otra.barbero.getCodigo()) && fecha.equals(otra.fecha) && horaInicio.isBefore(otra.calcularHoraFin()) && otra.horaInicio.isBefore(calcularHoraFin());
    }

    private void pendiente() {
        if (estado != EstadoCita.PENDIENTE) {
            throw new IllegalStateException("La cita ya no está pendiente.");
        }
    }

    public void reprogramar(LocalDate fecha, LocalTime hora) {
        pendiente();
        Objects.requireNonNull(fecha);
        Objects.requireNonNull(hora);
        if (fecha.isBefore(LocalDate.now()) || !barbero.admiteHorario(hora, calcularDuracionTotal())) {
            throw new IllegalArgumentException("Fecha u horario inválido.");
        }
        this.fecha = fecha;
        this.horaInicio = hora;
    }

    /** Transición del objeto en memoria. CitaDAO aplica la transición persistente de manera condicional y atómica. */
    public void cancelar(String motivo) {
        pendiente();
        motivoCancelacion = texto(motivo, "Motivo", 250);
        estado = EstadoCita.CANCELADA;
    }

    /** Transición del objeto en memoria. AtencionDAO confirma la cita junto con la creación de su atención en una transacción. */
    public void marcarAtendida() {
        pendiente();
        estado = EstadoCita.ATENDIDA;
    }

    /** Transición del objeto en memoria; CitaDAO comprueba el estado persistido al registrar una inasistencia. */
    public void marcarInasistencia() {
        pendiente();
        estado = EstadoCita.INASISTENCIA;
    }
}
