package com.sistemainventario.inventario.dominio.excepcion;

import java.util.UUID;

/**
 * Inventario no conoce el producto (HTTP 404).
 * <p>
 * Puede deberse también a que {@code ProductoCreado} todavía no se haya procesado: la
 * sincronización es asíncrona, por eso el mensaje lo menciona.
 */
public class ProductoNoEncontradoException extends ExcepcionDeDominio {

    private static final long serialVersionUID = 1L;

    private final UUID productoId;

    public ProductoNoEncontradoException(UUID productoId) {
        super("Producto %s no encontrado en inventario (si es nuevo, puede que aún no se haya sincronizado)"
                .formatted(productoId));
        this.productoId = productoId;
    }

    public UUID productoId() {
        return productoId;
    }
}
