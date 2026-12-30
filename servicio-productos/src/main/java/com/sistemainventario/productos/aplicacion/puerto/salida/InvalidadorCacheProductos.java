package com.sistemainventario.productos.aplicacion.puerto.salida;

public interface InvalidadorCacheProductos {

    /** Descarta todas las consultas de productos en caché (listas, categorías y detalle). */
    void invalidar();
}
