package util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Centraliza validaciones de textos, importes y cantidades.
 */
public final class ValidadorUtil {

    private ValidadorUtil() {
    }

    // Texto obligatorio con longitud máxima; devuelve el texto sin espacios sobrantes.
    public static String texto(String valor, String campo, int max) {
        if (valor == null || valor.isBlank() || valor.trim().length() > max) {
            throw new IllegalArgumentException(campo + ": obligatorio, máximo " + max + " caracteres.");
        }
        return valor.trim();
    }

    public static BigDecimal dinero(BigDecimal valor) {
        if (valor == null || valor.signum() < 0) {
            throw new IllegalArgumentException("Importe inválido.");
        }
        return valor.setScale(2, RoundingMode.HALF_UP);
    }

    public static int positivo(int valor, String campo) {
        if (valor <= 0) {
            throw new IllegalArgumentException(campo + " debe ser mayor que cero.");
        }
        return valor;
    }
    /** Convierte un campo entero y conserva la causa técnica para diagnóstico. */
    public static int leerEntero(String valor, String campo) {
        try {
            return Integer.parseInt(valor);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(campo + ": ingrese un número entero válido.", e);
        }
    }

    /** Convierte un decimal sin alterar la política de redondeo del modelo. */
    public static BigDecimal leerDecimal(String valor, String campo) {
        try {
            return new BigDecimal(valor);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(campo + ": ingrese un número válido.", e);
        }
    }

    /** Interpreta la hora del formulario y comunica el formato esperado. */
    public static java.time.LocalTime leerHora(String valor, String campo) {
        try {
            return java.time.LocalTime.parse(valor);
        } catch (java.time.format.DateTimeParseException e) {
            throw new IllegalArgumentException(campo + ": ingrese una hora válida (HH:mm).", e);
        }
    }

    /** Interpreta la fecha y hora de una reprogramación. */
    public static java.time.LocalDateTime leerFechaHora(String valor) {
        try {
            return java.time.LocalDateTime.parse(valor);
        } catch (java.time.format.DateTimeParseException e) {
            throw new IllegalArgumentException("Ingrese una fecha y hora válidas (AAAA-MM-DD HH:mm).", e);
        }
    }
}
