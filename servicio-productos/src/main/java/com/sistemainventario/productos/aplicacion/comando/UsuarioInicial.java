package com.sistemainventario.productos.aplicacion.comando;

import com.sistemainventario.productos.dominio.modelo.Rol;

public record UsuarioInicial(String nombre, String clave, Rol rol) {

    @Override
    public String toString() {
        return "UsuarioInicial[" + nombre + ", " + rol + "]";
    }
}
