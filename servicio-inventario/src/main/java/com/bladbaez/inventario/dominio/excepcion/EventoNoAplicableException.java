package com.sistemainventario.inventario.dominio.excepcion;

/**
 * Un evento válido no puede aplicarse todavía (por ejemplo, eliminar un producto desconocido).
 * El consumidor lo reintenta y, agotados los reintentos, lo envía a la DLQ.
 */
public class EventoNoAplicableException extends ExcepcionDeDominio {

    private static final long serialVersionUID = 1L;

    public EventoNoAplicableException(String mensaje) {
        super(mensaje);
    }
}
