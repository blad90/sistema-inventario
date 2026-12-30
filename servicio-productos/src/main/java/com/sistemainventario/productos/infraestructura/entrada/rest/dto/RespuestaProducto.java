package com.sistemainventario.productos.infraestructura.entrada.rest.dto;

import com.sistemainventario.productos.aplicacion.resultado.PrecioConsultado;
import com.sistemainventario.productos.aplicacion.resultado.ProductoConsultado;
import com.sistemainventario.productos.dominio.modelo.Producto;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record RespuestaProducto(
        UUID id,
        String sku,
        String nombre,
        String descripcion,
        BigDecimal precio,
        String moneda,
        RespuestaConversion conversion,
        String categoria,
        Instant creadoEn,
        Instant actualizadoEn) {

    public static RespuestaProducto de(ProductoConsultado c) {
        Producto p = c.producto();
        return new RespuestaProducto(p.id(), p.sku(), p.nombre(), p.descripcion(), c.precio().precio().monto(),
                c.precio().precio().moneda(), RespuestaConversion.de(c.precio()), p.categoria(), p.creadoEn(),
                p.actualizadoEn());
    }

    public static RespuestaProducto de(Producto p) {
        return de(new ProductoConsultado(p, new PrecioConsultado(p.precio(), p.precio(), null)));
    }
}
