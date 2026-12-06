package model;

import java.math.BigDecimal;
import java.util.Objects;
import static util.ValidadorUtil.*;

/**
 * Detalle de un servicio atendido con su precio y duración históricos.
 */
public record DetalleAtencion(ItemServicio servicio, BigDecimal precio, int duracionMin) {

    public DetalleAtencion {
        Objects.requireNonNull(servicio);
        precio = dinero(precio);
        positivo(duracionMin, "Duración");
    }

    public DetalleAtencion(ItemServicio servicio) {
        this(servicio, servicio.getPrecio(), servicio.getDuracion());
    }
}
