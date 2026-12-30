package com.sistemainventario.productos.dominio.excepcion;

/** HTTP 401. El mensaje no distingue si falló el usuario o la clave, para no revelar qué usuarios existen. */
public class CredencialesInvalidasException extends ExcepcionDeDominio {

    private static final long serialVersionUID = 1L;

    public CredencialesInvalidasException() {
        super("Usuario o clave incorrectos");
    }
}
