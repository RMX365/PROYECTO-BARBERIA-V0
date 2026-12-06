package model;

import java.math.BigDecimal;
import java.util.List;

/**
 * Servicio compuesto por al menos dos servicios individuales distintos, con precio y duración
 * propios.
 */
public class Combo extends ItemServicio {

    private final List<ServicioIndividual> servicios;

    public Combo(String codigo, String nombre, BigDecimal precio, int duracion, boolean activo, List<ServicioIndividual> servicios) {
        super(codigo, nombre, precio, duracion, activo);
        // Copia defensiva: evita que una lista externa cambie los componentes del combo.
        this.servicios = List.copyOf(servicios);
        if (this.servicios.size() < 2 || this.servicios.stream().map(ServicioIndividual::getCodigo).distinct().count() != this.servicios.size()) {
            throw new IllegalArgumentException("Un combo requiere al menos dos servicios diferentes.");
        }
    }

    public List<ServicioIndividual> getServicios() {
        return servicios;
    }
}
