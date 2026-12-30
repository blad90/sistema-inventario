package com.sistemainventario.inventario.infraestructura.salida.cache;

import com.sistemainventario.inventario.aplicacion.resultado.ResultadoStock;
import com.sistemainventario.inventario.infraestructura.configuracion.ConfiguracionCache;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.keys.KeyCommands;
import io.quarkus.redis.datasource.value.ValueCommands;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class CacheStockRedis implements CacheStock {

    private static final String PREFIJO = "stock-producto:";

    private final ValueCommands<String, ResultadoStock> valores;
    private final KeyCommands<String> claves;
    private final long ttlSegundos;

    public CacheStockRedis(RedisDataSource redis, ConfiguracionCache configuracion) {
        this.valores = redis.value(ResultadoStock.class);
        this.claves = redis.key();
        this.ttlSegundos = configuracion.ttlStock().toSeconds();
    }

    @Override
    public Optional<ResultadoStock> leer(UUID productoId) {
        return Optional.ofNullable(valores.get(PREFIJO + productoId));
    }

    @Override
    public void guardar(ResultadoStock stock) {
        valores.setex(PREFIJO + stock.productoId(), ttlSegundos, stock);
    }

    @Override
    public void invalidar(UUID productoId) {
        claves.del(PREFIJO + productoId);
    }
}
