package model;

import model.enums.TipoDocumento;
import java.util.Objects;
import static util.ValidadorUtil.texto;

/**
 * Base abstracta de clientes y barberos. Centraliza identidad, validación y estado. Es abstracta
 * para impedir crear una persona sin rol de negocio; no necesita métodos abstractos porque el
 * comportamiento común ya está implementado.
 */
public abstract class Persona {

    private final String codigo;
    private final TipoDocumento tipoDocumento;
    private final String numeroDocumento, nombres, apellidoPaterno, apellidoMaterno, celular;
    private boolean activo;

    // El constructor valida: DNI 8 dígitos o CE 9-12, celular 9 dígitos, textos obligatorios.
    protected Persona(String codigo, TipoDocumento tipo, String documento, String nombres,
            String paterno, String materno, String celular, boolean activo) {
        this.codigo = texto(codigo, "Código", 36);
        this.tipoDocumento = Objects.requireNonNull(tipo, "Tipo de documento");
        String doc = texto(documento, "Documento", 12);
        if (!doc.matches(tipo == TipoDocumento.DNI ? "[0-9]{8}" : "[0-9]{9,12}")) {
            throw new IllegalArgumentException("Documento inválido.");
        }
        this.numeroDocumento = doc;
        this.nombres = texto(nombres, "Nombres", 100);
        this.apellidoPaterno = texto(paterno, "Apellido paterno", 100);
        this.apellidoMaterno = texto(materno, "Apellido materno", 100);
        if (celular == null || !celular.matches("[0-9]{9}")) {
            throw new IllegalArgumentException("Celular: 9 dígitos.");
        }
        this.celular = celular;
        this.activo = activo;
    }

    public String getCodigo() {
        return codigo;
    }

    public TipoDocumento getTipoDocumento() {
        return tipoDocumento;
    }

    public String getNumeroDocumento() {
        return numeroDocumento;
    }

    public String getNombres() {
        return nombres;
    }

    public String getApellidoPaterno() {
        return apellidoPaterno;
    }

    public String getApellidoMaterno() {
        return apellidoMaterno;
    }

    public String getCelular() {
        return celular;
    }

    public boolean isActivo() {
        return activo;
    }

    public String obtenerNombreCompleto() {
        return nombres + " " + apellidoPaterno + " " + apellidoMaterno;
    }

    public void desactivar() {
        activo = false;
    }

    @Override
    public String toString() {
        return obtenerNombreCompleto();
    }
}
