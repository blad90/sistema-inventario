package com.sistemainventario.productos.infraestructura.entrada.rest.dto;

public record SolicitudSesion(String nombreUsuario, String clave) {

    @Override
    public String toString() { // la clave no debe acabar en un log
        return "SolicitudSesion[" + nombreUsuario + "]";
    }
}
