package util;

import java.math.BigDecimal;
import java.util.List;
import java.time.LocalDateTime;

/**
 * Formatea tickets internos de atención a partir de sus datos de cobro.
 */
public final class TicketPrinter {

    private TicketPrinter() {
    }

    public static String generar(String codigo, String cliente, String barbero, LocalDateTime fecha, String metodo, List<String> detalles, BigDecimal subtotal, BigDecimal descuento, BigDecimal total) {
        return "SISTEMA BARBERÍA\nTicket interno (no es comprobante fiscal)\nCódigo: " + codigo + "\nFecha de pago: " + fecha + "\nCliente: " + cliente + "\nBarbero: " + barbero + "\n--------------------------------\n" + String.join("\n", detalles) + "\n--------------------------------\nSubtotal: S/ " + subtotal + "\nDescuento: S/ " + descuento + "\nTOTAL: S/ " + total + "\nMétodo: " + metodo + "\n";
    }
}
