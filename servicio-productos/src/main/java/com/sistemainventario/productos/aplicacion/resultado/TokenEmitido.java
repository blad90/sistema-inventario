package com.sistemainventario.productos.aplicacion.resultado;

public record TokenEmitido(String token, long expiraEnSegundos) {

    @Override
    public String toString() {
        return "TokenEmitido[***]";
    }
}
