package com.sistemainventario.inventario.dominio.modelo;

import com.sistemainventario.inventario.dominio.excepcion.ValidacionException;

/** Validaciones de invariantes reutilizadas por el dominio y por los objetos de entrada de la aplicación. */
public final class Validaciones {

    private Validaciones() {
    }

    public static <T> T noNulo(T valor, String campo) {
        if (valor == null) {
            throw new ValidacionException("'%s' es obligatorio".formatted(campo));
        }
        return valor;
    }

    public static String textoObligatorio(String valor, String campo, int maximo) {
        if (valor == null || valor.isBlank()) {
            throw new ValidacionException("'%s' es obligatorio".formatted(campo));
        }
        return textoOpcional(valor, campo, maximo);
    }

    public static String textoOpcional(String valor, String campo, int maximo) {
        if (valor != null && valor.length() > maximo) {
            throw new ValidacionException("'%s' supera los %d caracteres".formatted(campo, maximo));
        }
        return valor;
    }

    public static long positivo(long valor, String campo) {
        if (valor <= 0) {
            throw new ValidacionException("'%s' debe ser mayor que cero".formatted(campo));
        }
        return valor;
    }

    public static long noNegativo(long valor, String campo) {
        if (valor < 0) {
            throw new ValidacionException("'%s' no puede ser negativo".formatted(campo));
        }
        return valor;
    }
}
