package com.sistemainventario.inventario.infraestructura.entrada.rest.dto;

import com.sistemainventario.inventario.aplicacion.resultado.ResultadoStock;
import java.util.UUID;

public record RespuestaStock(UUID productoId, String sku, String nombre, boolean activo, long stockActual) {

    public static RespuestaStock de(ResultadoStock r) {
        return new RespuestaStock(r.productoId(), r.sku(), r.nombre(), r.activo(), r.stockActual());
    }
}
