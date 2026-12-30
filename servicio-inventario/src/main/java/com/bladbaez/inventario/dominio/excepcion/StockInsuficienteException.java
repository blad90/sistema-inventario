package com.sistemainventario.inventario.dominio.excepcion;

import java.util.UUID;

/** La salida solicitada supera el stock disponible (HTTP 409). */
public class StockInsuficienteException extends ExcepcionDeDominio {

    private static final long serialVersionUID = 1L;

    private final UUID productoId;
    private final long disponible;
    private final long solicitado;

    public StockInsuficienteException(UUID productoId, long disponible, long solicitado) {
        super("Stock insuficiente para el producto %s: disponible %d, solicitado %d"
                .formatted(productoId, disponible, solicitado));
        this.productoId = productoId;
        this.disponible = disponible;
        this.solicitado = solicitado;
    }

    public UUID productoId() {
        return productoId;
    }

    public long disponible() {
        return disponible;
    }

    public long solicitado() {
        return solicitado;
    }
}
