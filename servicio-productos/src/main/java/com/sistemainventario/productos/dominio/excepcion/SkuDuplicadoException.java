package com.sistemainventario.productos.dominio.excepcion;

/** Ya existe un producto con ese SKU, activo o eliminado (HTTP 409). */
public class SkuDuplicadoException extends ExcepcionDeDominio {

    private static final long serialVersionUID = 1L;

    public SkuDuplicadoException(String sku) {
        super("Ya existe un producto con el SKU '%s' (los SKU no se reutilizan)".formatted(sku));
    }
}
