package com.sistemainventario.inventario.aplicacion.resultado;

import com.sistemainventario.inventario.dominio.modelo.TipoMovimiento;
import java.time.Instant;
import java.util.UUID;

public record ResultadoMovimiento(
        UUID movimientoId,
        UUID productoId,
        TipoMovimiento tipo,
        long cantidad,
        long stockAnterior,
        long stockResultante,
        String motivo,
        String usuario,
        Instant creadoEn) {
}
