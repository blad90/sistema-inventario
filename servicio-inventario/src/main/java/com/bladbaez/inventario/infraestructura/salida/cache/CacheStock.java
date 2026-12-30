package com.sistemainventario.inventario.infraestructura.salida.cache;

import com.sistemainventario.inventario.aplicacion.puerto.salida.InvalidadorCacheStock;
import com.sistemainventario.inventario.aplicacion.resultado.ResultadoStock;
import java.util.Optional;
import java.util.UUID;

/** Caché de la vista de stock. */
public interface CacheStock extends InvalidadorCacheStock {

    Optional<ResultadoStock> leer(UUID productoId);

    void guardar(ResultadoStock stock);
}
