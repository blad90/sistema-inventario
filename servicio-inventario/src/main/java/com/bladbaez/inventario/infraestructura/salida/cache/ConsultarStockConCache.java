package com.sistemainventario.inventario.infraestructura.salida.cache;

import com.sistemainventario.inventario.aplicacion.puerto.entrada.ConsultarStock;
import com.sistemainventario.inventario.aplicacion.resultado.ResultadoStock;
import java.util.Optional;
import java.util.UUID;

/**
 * Decorador de lectura con caché. Si la caché falla, la consulta se resuelve contra la base de datos.
 * <p>
 * Una lectura que se cruza con un movimiento puede guardar el valor anterior justo después de la invalidación;
 * el TTL acota ese desfase. Afecta solo a consultas: los movimientos nunca deciden con datos de la caché.
 */
public final class ConsultarStockConCache implements ConsultarStock {

    private static final System.Logger LOG = System.getLogger(ConsultarStockConCache.class.getName());

    private final ConsultarStock origen;
    private final CacheStock cache;

    public ConsultarStockConCache(ConsultarStock origen, CacheStock cache) {
        this.origen = origen;
        this.cache = cache;
    }

    @Override
    public ResultadoStock ejecutar(UUID productoId) {
        Optional<ResultadoStock> enCache = Optional.empty();
        try {
            enCache = cache.leer(productoId);
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.WARNING, "Caché de stock no disponible al leer", e);
        }
        if (enCache.isPresent()) {
            return enCache.get();
        }
        ResultadoStock stock = origen.ejecutar(productoId);
        try {
            cache.guardar(stock);
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.WARNING, "Caché de stock no disponible al guardar", e);
        }
        return stock;
    }
}
