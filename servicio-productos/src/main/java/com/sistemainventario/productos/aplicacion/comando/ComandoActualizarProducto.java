package com.sistemainventario.productos.aplicacion.comando;

import java.math.BigDecimal;
import java.util.UUID;

/** Reemplaza los datos editables. Si {@code moneda} es nula se conserva la del producto. */
public record ComandoActualizarProducto(
        UUID id,
        String nombre,
        String descripcion,
        BigDecimal precio,
        String moneda,
        String categoria,
        String usuario) {
}
