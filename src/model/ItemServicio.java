package model;

import java.math.BigDecimal;
import static util.ValidadorUtil.*;

/**
 * Base abstracta del catálogo de servicios y combos. Comparte precio, duración y estado; impide
 * instanciar un elemento sin tipo concreto y permite tratar ambos subtipos de forma polimórfica
 * sin exigir métodos abstractos.
 */
public abstract class ItemServicio {

    private final String codigo, nombre;
    private final BigDecimal precio;
    private final int duracionMin;
    private boolean activo;

    protected ItemServicio(String codigo, String nombre, BigDecimal precio, int duracion, boolean activo) {
        this.codigo = texto(codigo, "Código", 36);
        this.nombre = texto(nombre, "Nombre", 100);
        this.precio = dinero(precio);
        if (this.precio.signum() <= 0) {
            throw new IllegalArgumentException("Precio mayor que cero.");
        }
        this.duracionMin = positivo(duracion, "Duración");
        this.activo = activo;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    public int getDuracion() {
        return duracionMin;
    }

    public boolean isActivo() {
        return activo;
    }

    public void desactivar() {
        activo = false;
    }

    @Override
    public String toString() {
        return nombre;
    }
}
