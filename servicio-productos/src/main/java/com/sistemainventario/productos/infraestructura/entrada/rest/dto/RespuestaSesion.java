package com.sistemainventario.productos.infraestructura.entrada.rest.dto;

import com.sistemainventario.productos.aplicacion.resultado.TokenEmitido;

public record RespuestaSesion(String token, String tipo, long expiraEnSegundos) {

    public static RespuestaSesion de(TokenEmitido t) {
        return new RespuestaSesion(t.token(), "Bearer", t.expiraEnSegundos());
    }
}
