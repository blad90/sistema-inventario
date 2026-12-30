package com.sistemainventario.inventario.infraestructura.entrada.mensajeria;

/** El mensaje no cumple el contrato: reintentarlo no lo arregla, va directo a la DLQ. */
public class MensajeInvalidoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public MensajeInvalidoException(String mensaje) {
        super(mensaje);
    }

    public MensajeInvalidoException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
