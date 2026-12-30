package com.sistemainventario.inventario.infraestructura.entrada.rest.dto;

import com.sistemainventario.inventario.aplicacion.resultado.ResultadoMovimiento;
import com.sistemainventario.inventario.dominio.modelo.MovimientoInventario;
import java.time.Instant;
import java.util.UUID;

public record RespuestaMovimiento(
        UUID id,
        UUID productoId,
        String tipo,
        long cantidad,
        long stockAnterior,
        long stockResultante,
        String motivo,
        String usuario,
        Instant creadoEn) {

    public static RespuestaMovimiento de(ResultadoMovimiento r) {
        return new RespuestaMovimiento(r.movimientoId(), r.productoId(), r.tipo().name(), r.cantidad(),
                r.stockAnterior(), r.stockResultante(), r.motivo(), r.usuario(), r.creadoEn());
    }

    public static RespuestaMovimiento de(MovimientoInventario m) {
        return new RespuestaMovimiento(m.id(), m.productoId(), m.tipo().name(), m.cantidad(),
                m.stockAnterior(), m.stockResultante(), m.motivo(), m.usuario(), m.creadoEn());
    }
}
