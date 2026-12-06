package model.enums;

/**
 * Unidades admitidas para expresar el contenido de una presentación.
 */
public enum UnidadMedida {
    GRAMO("g"), KILOGRAMO("kg"), MILILITRO("ml"), LITRO("l"), UNIDAD("ud");
    private final String simbolo;

    UnidadMedida(String simbolo) {
        this.simbolo = simbolo;
    }

    public String simbolo() {
        return simbolo;
    }

    @Override
    public String toString() {
        return simbolo;
    }
}
