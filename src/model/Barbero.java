package model;

import java.time.LocalTime;
import java.util.Objects;
import model.enums.TipoDocumento;

/**
 * Persona que presta servicios. Valida su jornada y comprueba si un intervalo completo cabe en el
 * horario.
 */
public class Barbero extends Persona {

    private final LocalTime horaInicio, horaFin;

    public Barbero(String codigo, TipoDocumento tipo, String doc, String nombres, String paterno, String materno,
            String celular, boolean activo, LocalTime inicio, LocalTime fin) {
        super(codigo, tipo, doc, nombres, paterno, materno, celular, activo);
        horaInicio = Objects.requireNonNull(inicio);
        horaFin = Objects.requireNonNull(fin);
        if (!horaFin.isAfter(horaInicio)) {
            throw new IllegalArgumentException("Horario inválido.");
        }
    }

    public LocalTime getHoraInicio() {
        return horaInicio;
    }

    public LocalTime getHoraFin() {
        return horaFin;
    }

    public boolean estaDisponible(LocalTime hora) {
        return isActivo() && !hora.isBefore(horaInicio) && hora.isBefore(horaFin);
    }

    public boolean admiteHorario(LocalTime inicio, int minutos) {
        return minutos > 0 && estaDisponible(inicio) && minutos * 60L <= java.time.Duration.between(inicio, horaFin).getSeconds();
    }
}
