package com.sistemainventario.inventario.aplicacion.resultado;

import java.io.Serializable;
import java.util.UUID;

/** Vista de lectura del stock. Es serializable porque es lo que se almacena en la caché. */
public record ResultadoStock(UUID productoId, String sku, String nombre, boolean activo, long stockActual)
        implements Serializable {
}
