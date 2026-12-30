package com.sistemainventario.inventario.dominio.modelo;

import static com.sistemainventario.inventario.dominio.modelo.Validaciones.noNegativo;
import static com.sistemainventario.inventario.dominio.modelo.Validaciones.noNulo;
import static com.sistemainventario.inventario.dominio.modelo.Validaciones.positivo;
import static com.sistemainventario.inventario.dominio.modelo.Validaciones.textoObligatorio;
import static com.sistemainventario.inventario.dominio.modelo.Validaciones.textoOpcional;

import com.sistemainventario.inventario.dominio.excepcion.ValidacionException;
import java.time.Instant;
import java.util.UUID;

/** Entrada en el historial de inventario. Es inmutable y solo se añade, nunca se modifica. */
public record MovimientoInventario(
        UUID id,
        UUID productoId,
        TipoMovimiento tipo,
        long cantidad,
        long stockResultante,
        String motivo,
        String usuario,
        Instant creadoEn) {

    public static final int MOTIVO_MAXIMO = 255;
    public static final int USUARIO_MAXIMO = 100;

    public MovimientoInventario {
        noNulo(id, "id");
        noNulo(productoId, "productoId");
        noNulo(tipo, "tipo");
        positivo(cantidad, "cantidad");
        noNegativo(stockResultante, "stockResultante");
        textoOpcional(motivo, "motivo", MOTIVO_MAXIMO);
        textoObligatorio(usuario, "usuario", USUARIO_MAXIMO);
        noNulo(creadoEn, "creadoEn");
        if (stockResultante - tipo.variacion(cantidad) < 0) {
            throw new ValidacionException("Movimiento incoherente: el stock anterior sería negativo");
        }
    }

    /** Stock que había antes de aplicar este movimiento. */
    public long stockAnterior() {
        return stockResultante - tipo.variacion(cantidad);
    }
}
