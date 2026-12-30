package com.sistemainventario.inventario.dominio.excepcion;

/** Un dato de entrada no cumple las reglas de formato o de rango (HTTP 400). */
public class ValidacionException extends ExcepcionDeDominio {

    private static final long serialVersionUID = 1L;

    public ValidacionException(String mensaje) {
        super(mensaje);
    }
}
