package com.sistemainventario.productos.dominio.evento;

import com.sistemainventario.productos.dominio.modelo.Producto;
import java.time.Instant;
import java.util.UUID;

/** Cambio en el catálogo. No lleva el precio: Inventario no lo necesita (ver {@code contratos/README.md}). */
public record EventoProducto(
        UUID eventoId,
        TipoEventoProducto tipo,
        Instant ocurridoEn,
        UUID productoId,
        long versionProducto,
        String sku,
        String nombre,
        String categoria) {

    public static EventoProducto de(TipoEventoProducto tipo, Producto p, UUID eventoId) {
        return new EventoProducto(
                eventoId, tipo, p.actualizadoEn(), p.id(), p.version(), p.sku(), p.nombre(), p.categoria());
    }
}
