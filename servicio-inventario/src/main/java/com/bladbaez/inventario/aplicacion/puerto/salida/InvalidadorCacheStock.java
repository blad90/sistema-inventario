package com.sistemainventario.inventario.aplicacion.puerto.salida;

import java.util.UUID;

public interface InvalidadorCacheStock {

    void invalidar(UUID productoId);
}
