package com.sistemainventario.inventario.aplicacion.resultado;

import java.util.List;

/** Página de resultados. {@code pagina} es base cero. */
public record Pagina<T>(List<T> elementos, int pagina, int tamano, long total) {

    public Pagina {
        elementos = List.copyOf(elementos);
    }

    public int totalPaginas() {
        return (int) ((total + tamano - 1) / tamano);
    }
}
