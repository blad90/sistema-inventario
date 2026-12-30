package com.sistemainventario.inventario.dominio.excepcion;

/** Raíz de las excepciones de negocio. La capa REST las traduce a respuestas HTTP. */
public abstract class ExcepcionDeDominio extends RuntimeException {

    private static final long serialVersionUID = 1L;

    protected ExcepcionDeDominio(String mensaje) {
        super(mensaje);
    }
}
