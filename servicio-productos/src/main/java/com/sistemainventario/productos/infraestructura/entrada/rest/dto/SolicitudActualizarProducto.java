package com.sistemainventario.productos.infraestructura.entrada.rest.dto;

import com.sistemainventario.productos.aplicacion.comando.ComandoActualizarProducto;
import java.math.BigDecimal;
import java.util.UUID;

/** No incluye el SKU, que es inmutable. Sin {@code moneda} se conserva la actual. */
public record SolicitudActualizarProducto(
        String nombre, String descripcion, BigDecimal precio, String moneda, String categoria) {

    public ComandoActualizarProducto aComando(UUID id, String usuario) {
        return new ComandoActualizarProducto(id, nombre, descripcion, precio, moneda, categoria, usuario);
    }
}
