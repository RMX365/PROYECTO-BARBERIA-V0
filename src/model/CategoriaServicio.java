package model;

import static util.ValidadorUtil.texto;

/**
 * Identificador y nombre de una categoría del catálogo.
 */
public record CategoriaServicio(String codigo, String nombre) {

    public CategoriaServicio {
        codigo = texto(codigo, "Código", 36);
        nombre = texto(nombre, "Categoría", 100);
    }

    @Override
    public String toString() {
        return nombre;
    }
}
