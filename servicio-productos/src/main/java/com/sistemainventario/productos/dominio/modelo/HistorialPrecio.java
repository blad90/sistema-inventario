package com.sistemainventario.productos.dominio.modelo;

import static com.sistemainventario.productos.dominio.modelo.Validaciones.noNulo;
import static com.sistemainventario.productos.dominio.modelo.Validaciones.textoObligatorio;

import java.time.Instant;
import java.util.UUID;

/** Precio que estuvo vigente desde una fecha. Se añade al crear el producto y en cada cambio de precio. */
public record HistorialPrecio(UUID id, UUID productoId, Dinero precio, Instant vigenteDesde, String modificadoPor) {

    public HistorialPrecio {
        noNulo(id, "id");
        noNulo(productoId, "productoId");
        noNulo(precio, "precio");
        noNulo(vigenteDesde, "vigenteDesde");
        textoObligatorio(modificadoPor, "modificadoPor", Usuario.NOMBRE_MAXIMO);
    }
}
