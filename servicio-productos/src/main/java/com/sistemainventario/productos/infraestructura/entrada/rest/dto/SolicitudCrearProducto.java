package com.sistemainventario.productos.infraestructura.entrada.rest.dto;

import com.sistemainventario.productos.aplicacion.comando.ComandoCrearProducto;
import com.sistemainventario.productos.dominio.modelo.Dinero;
import java.math.BigDecimal;

public record SolicitudCrearProducto(
        String sku, String nombre, String descripcion, BigDecimal precio, String moneda, String categoria) {

    public ComandoCrearProducto aComando(String monedaPorDefecto, String usuario) {
        var dinero = new Dinero(precio, moneda == null ? monedaPorDefecto : moneda);
        return new ComandoCrearProducto(sku, nombre, descripcion, dinero, categoria, usuario);
    }
}
