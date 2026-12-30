package com.sistemainventario.productos.infraestructura.apoyo;

import com.sistemainventario.productos.infraestructura.salida.cache.AlmacenCache;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class AlmacenCacheEnMemoria implements AlmacenCache {

    public final Map<String, String> datos = new HashMap<>();
    public boolean caido;

    @Override
    public Optional<String> leer(String clave) {
        comprobar();
        return Optional.ofNullable(datos.get(clave));
    }

    @Override
    public void guardar(String clave, String valor, Duration ttl) {
        comprobar();
        datos.put(clave, valor);
    }

    private void comprobar() {
        if (caido) {
            throw new IllegalStateException("Redis no disponible (simulado)");
        }
    }
}
