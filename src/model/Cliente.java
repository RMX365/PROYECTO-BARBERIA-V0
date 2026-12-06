package model;

import java.time.LocalDate;
import java.util.Objects;
import model.enums.TipoDocumento;

/**
 * Persona que recibe servicios. Conserva visitas y fecha de alta; el código interno heredado
 * mantiene las relaciones históricas.
 */
public class Cliente extends Persona {

    private int visitas;
    private final LocalDate fechaRegistro;

    public Cliente(String codigo, TipoDocumento tipo, String doc, String nombres, String paterno, String materno,
            String celular, boolean activo, int visitas, LocalDate fechaRegistro) {
        super(codigo, tipo, doc, nombres, paterno, materno, celular, activo);
        if (visitas < 0) {
            throw new IllegalArgumentException("Visitas inválidas.");
        }
        this.visitas = visitas;
        this.fechaRegistro = Objects.requireNonNull(fechaRegistro);
    }

    public int getVisitas() {
        return visitas;
    }

    public LocalDate getFechaRegistro() {
        return fechaRegistro;
    }

    /** Incrementa la visita del objeto en memoria. En producción el incremento persistente se ejecuta de forma atómica al cobrar en AtencionDAO. */
    public void registrarVisita() {
        visitas++;
    }

    /** Comprueba un umbral de visitas acumuladas; no reemplaza la elegibilidad de fidelización desde el último canje. */
    public boolean esFrecuente(int minVisitas) {
        return minVisitas > 0 && visitas >= minVisitas;
    }
}
