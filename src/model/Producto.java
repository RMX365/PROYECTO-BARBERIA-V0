package model;

import java.math.*;
import java.util.Objects;
import model.enums.TipoProducto;
import model.enums.UnidadMedida;
import util.ValidadorUtil;

/**
 * Stock en envases/unidades; contenido describe cada envase, no el stock.
 */
public record Producto(String codigo, String nombre, TipoProducto tipo, BigDecimal precio,
        int stock, int stockMinimo, boolean activo, String marca, BigDecimal contenido, UnidadMedida unidadMedida) {

    // Constructor compacto del record: valida y normaliza antes de asignar los campos.
    public Producto {
        codigo = ValidadorUtil.texto(codigo, "Código", 36);
        nombre = ValidadorUtil.texto(nombre, "Nombre", 100);
        marca = marca == null ? "" : marca.trim();
        if (marca.length() > 100) {
            throw new IllegalArgumentException("Marca: máximo 100 caracteres.");
        }
        Objects.requireNonNull(tipo, "Seleccione el tipo.");
        precio = Objects.requireNonNull(precio, "Ingrese el precio.").setScale(2, RoundingMode.HALF_UP);
        if (precio.signum() < 0 || precio.precision() > 12 || (tipo == TipoProducto.VENTA && precio.signum() == 0) || stock < 0 || stockMinimo < 0) {
            throw new IllegalArgumentException("Precio o stock inválido.");
        }
        if ((contenido == null) != (unidadMedida == null)) {
            throw new IllegalArgumentException("Ingrese contenido y unidad juntos, o deje ambos vacíos.");
        }
        if (contenido != null) {
            try {
                contenido = contenido.setScale(3, RoundingMode.UNNECESSARY);
            } catch (ArithmeticException e) {
                throw new IllegalArgumentException("Contenido: máximo tres decimales.");
            }
            if (contenido.signum() <= 0 || contenido.precision() > 12) {
                throw new IllegalArgumentException("Contenido fuera de rango.");
            }
        }
    }

    /**
     * Compatibilidad con registros y pruebas anteriores sin presentación
     * conocida.
     */
    public Producto(String codigo, String nombre, TipoProducto tipo, BigDecimal precio, int stock, int stockMinimo, boolean activo) {
        this(codigo, nombre, tipo, precio, stock, stockMinimo, activo, "", null, null);
    }

    public boolean estaEnMinimo() {
        return stock <= stockMinimo;
    }

    public String presentacion() {
        return contenido == null ? "Sin especificar" : contenido.stripTrailingZeros().toPlainString() + " " + unidadMedida.simbolo();
    }

    public String descripcion() {
        return (marca.isBlank() ? "" : marca + " · ") + nombre + (contenido == null ? "" : " · " + presentacion());
    }

    @Override
    public String toString() {
        return descripcion() + " (stock: " + stock + ")";
    }
}
