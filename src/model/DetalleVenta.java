package model;

import java.math.BigDecimal;

/**
 * Producto y cantidad de una venta; calcula el subtotal con el precio de la presentación
 * seleccionada.
 */
public record DetalleVenta(Producto producto, int cantidad) {

    public DetalleVenta {
        if (producto == null || !producto.activo() || producto.tipo() != model.enums.TipoProducto.VENTA || cantidad <= 0) {
            throw new IllegalArgumentException("Producto o cantidad inválida.");
        }
    }

    public BigDecimal subtotal() {
        return producto.precio().multiply(BigDecimal.valueOf(cantidad));
    }
}
