package com.sistemainventario.productos.aplicacion.comando;

import com.sistemainventario.productos.dominio.modelo.Dinero;

/** Las reglas de cada campo las aplica {@code Producto}. */
public record ComandoCrearProducto(
        String sku, String nombre, String descripcion, Dinero precio, String categoria, String usuario) {
}
