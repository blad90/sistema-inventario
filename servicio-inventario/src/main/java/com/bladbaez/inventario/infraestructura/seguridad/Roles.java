package com.sistemainventario.inventario.infraestructura.seguridad;

/** Roles que Productos incluye en el claim {@code groups} del JWT. */
public final class Roles {

    public static final String ADMIN = "ADMIN";
    public static final String USUARIO = "USUARIO";

    private Roles() {
    }
}
