package model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

/**
 * Atención realizada con o sin cita. Agrupa detalles históricos; el cobro y su estado se gestionan
 * en persistencia.
 */
public class Atencion {

    private final String codigo, cliente, barbero, cita;
    private final LocalDate fecha;
    private final List<DetalleAtencion> detalles;

    public Atencion(String codigo, String cliente, String barbero, String cita, LocalDate fecha, List<DetalleAtencion> detalles) {
        this.codigo = Objects.requireNonNull(codigo);
        this.cliente = Objects.requireNonNull(cliente);
        this.barbero = Objects.requireNonNull(barbero);
        this.cita = cita;
        this.fecha = Objects.requireNonNull(fecha);
        this.detalles = List.copyOf(detalles);
        if (detalles.isEmpty()) {
            throw new IllegalArgumentException("Seleccione servicios.");
        }
    }

    public String getCodigo() {
        return codigo;
    }

    public String getCliente() {
        return cliente;
    }

    public String getBarbero() {
        return barbero;
    }

    public String getCita() {
        return cita;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public List<DetalleAtencion> getDetalles() {
        return detalles;
    }

    public int calcularDuracionTotal() {
        return detalles.stream().mapToInt(DetalleAtencion::duracionMin).sum();
    }

    public BigDecimal calcularTotal() {
        return detalles.stream().map(DetalleAtencion::precio).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
