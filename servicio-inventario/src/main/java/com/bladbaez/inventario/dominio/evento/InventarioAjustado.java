package com.sistemainventario.inventario.dominio.evento;

import static com.sistemainventario.inventario.dominio.modelo.Validaciones.noNulo;

import com.sistemainventario.inventario.dominio.modelo.TipoMovimiento;
import java.time.Instant;
import java.util.UUID;

/**
 * Evento de dominio emitido tras registrar un movimiento. Su representación JSON y su envío al
 * broker son responsabilidad de la infraestructura (ver {@code contratos/eventos}).
 */
public record InventarioAjustado(
        UUID eventoId,
        Instant ocurridoEn,
        UUID productoId,
        UUID movimientoId,
        TipoMovimiento tipoMovimiento,
        long cantidad,
        long stockAnterior,
        long stockResultante,
        String motivo,
        String usuario) {

    public InventarioAjustado {
        noNulo(eventoId, "eventoId");
        noNulo(ocurridoEn, "ocurridoEn");
        noNulo(productoId, "productoId");
        noNulo(movimientoId, "movimientoId");
        noNulo(tipoMovimiento, "tipoMovimiento");
        noNulo(usuario, "usuario");
    }
}
