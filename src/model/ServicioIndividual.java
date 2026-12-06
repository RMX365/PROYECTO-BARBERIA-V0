package model;

import java.math.BigDecimal;
import java.util.Objects;

/** Servicio individual del catálogo, asociado a una categoría. */
public class ServicioIndividual extends ItemServicio {

    private final CategoriaServicio categoria;

    public ServicioIndividual(String codigo, String nombre, BigDecimal precio, int duracion, boolean activo, CategoriaServicio categoria) {
        super(codigo, nombre, precio, duracion, activo);
        this.categoria = Objects.requireNonNull(categoria);
    }

    public CategoriaServicio getCategoria() {
        return categoria;
    }
}
