package com.sistemainventario.productos.dominio.modelo;

import static com.sistemainventario.productos.dominio.modelo.Validaciones.noNulo;
import static com.sistemainventario.productos.dominio.modelo.Validaciones.textoObligatorio;

import java.util.UUID;

public record Usuario(UUID id, String nombreUsuario, String claveHash, Rol rol, boolean activo) {

    public static final int NOMBRE_MAXIMO = 100;

    public Usuario {
        noNulo(id, "id");
        textoObligatorio(nombreUsuario, "nombreUsuario", NOMBRE_MAXIMO);
        textoObligatorio(claveHash, "claveHash", 100);
        noNulo(rol, "rol");
    }

    @Override
    public String toString() { // el hash no debe acabar en un log
        return "Usuario[" + nombreUsuario + ", " + rol + "]";
    }
}
