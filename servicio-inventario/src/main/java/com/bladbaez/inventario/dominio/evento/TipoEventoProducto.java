package com.sistemainventario.inventario.dominio.evento;

/** Tipos de evento que Productos publica en {@code productos.eventos} y que Inventario consume. */
public enum TipoEventoProducto {
    CREADO,
    ACTUALIZADO,
    ELIMINADO
}
