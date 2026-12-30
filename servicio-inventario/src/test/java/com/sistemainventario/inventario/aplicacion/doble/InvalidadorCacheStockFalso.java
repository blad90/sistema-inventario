package com.sistemainventario.inventario.aplicacion.doble;

import com.sistemainventario.inventario.aplicacion.puerto.salida.InvalidadorCacheStock;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Registra cada invalidación y si ocurrió con una transacción abierta. */
public final class InvalidadorCacheStockFalso implements InvalidadorCacheStock {

    private final EstadoEnMemoria estado;
    public final List<UUID> invalidados = new ArrayList<>();
    public boolean algunaDentroDeTransaccion;
    public boolean fallar;

    public InvalidadorCacheStockFalso(EstadoEnMemoria estado) {
        this.estado = estado;
    }

    @Override
    public void invalidar(UUID productoId) {
        algunaDentroDeTransaccion |= estado.transaccionActiva;
        if (fallar) {
            throw new IllegalStateException("Redis no disponible (simulado)");
        }
        invalidados.add(productoId);
    }
}
