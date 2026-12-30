package com.sistemainventario.productos.infraestructura.salida.cache;

import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.value.ValueCommands;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Duration;
import java.util.Optional;

@ApplicationScoped
public class AlmacenCacheRedis implements AlmacenCache {

    private final ValueCommands<String, String> valores;

    public AlmacenCacheRedis(RedisDataSource redis) {
        this.valores = redis.value(String.class);
    }

    @Override
    public Optional<String> leer(String clave) {
        return Optional.ofNullable(valores.get(clave));
    }

    @Override
    public void guardar(String clave, String valor, Duration ttl) {
        valores.setex(clave, ttl.toSeconds(), valor);
    }
}
