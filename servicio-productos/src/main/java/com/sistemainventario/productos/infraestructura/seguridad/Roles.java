package com.sistemainventario.productos.infraestructura.seguridad;

/** Roles que este servicio incluye en el claim {@code groups} del JWT. */
public final class Roles {

    public static final String ADMIN = "ADMIN";
    public static final String USUARIO = "USUARIO";

    private Roles() {
    }
}
