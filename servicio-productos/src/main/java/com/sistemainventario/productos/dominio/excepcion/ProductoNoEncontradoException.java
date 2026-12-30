package com.sistemainventario.productos.dominio.excepcion;

import java.util.UUID;

/** El producto no existe o fue eliminado (HTTP 404). */
public class ProductoNoEncontradoException extends ExcepcionDeDominio {

    private static final long serialVersionUID = 1L;

    public ProductoNoEncontradoException(UUID id) {
        super("Producto %s no encontrado".formatted(id));
    }
}
