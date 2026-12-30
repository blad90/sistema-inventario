package com.sistemainventario.inventario.dominio.excepcion;

import java.util.UUID;

/** El producto fue eliminado en el catálogo y ya no admite movimientos (HTTP 409). */
public class ProductoInactivoException extends ExcepcionDeDominio {

    private static final long serialVersionUID = 1L;

    private final UUID productoId;

    public ProductoInactivoException(UUID productoId) {
        super("El producto %s está inactivo y no admite movimientos".formatted(productoId));
        this.productoId = productoId;
    }

    public UUID productoId() {
        return productoId;
    }
}
