package com.sistemainventario.inventario.aplicacion.comando;

import static com.sistemainventario.inventario.dominio.modelo.Validaciones.noNegativo;
import static com.sistemainventario.inventario.dominio.modelo.Validaciones.noNulo;
import static com.sistemainventario.inventario.dominio.modelo.Validaciones.textoObligatorio;

import com.sistemainventario.inventario.dominio.evento.TipoEventoProducto;
import com.sistemainventario.inventario.dominio.modelo.ProductoInventario;
import java.util.UUID;

/**
 * Evento de Productos ya deserializado y validado contra el sobre del contrato.
 * {@code nombre} y {@code categoria} solo son obligatorios si el evento no es de eliminación.
 */
public record EventoProductoRecibido(
        UUID eventoId,
        TipoEventoProducto tipo,
        UUID productoId,
        long versionProducto,
        String sku,
        String nombre,
        String categoria) {

    public EventoProductoRecibido {
        noNulo(eventoId, "eventoId");
        noNulo(tipo, "tipo");
        noNulo(productoId, "productoId");
        noNegativo(versionProducto, "versionProducto");
        textoObligatorio(sku, "sku", ProductoInventario.SKU_MAXIMO);
        if (tipo != TipoEventoProducto.ELIMINADO) {
            textoObligatorio(nombre, "nombre", ProductoInventario.NOMBRE_MAXIMO);
            textoObligatorio(categoria, "categoria", ProductoInventario.CATEGORIA_MAXIMA);
        }
    }
}
