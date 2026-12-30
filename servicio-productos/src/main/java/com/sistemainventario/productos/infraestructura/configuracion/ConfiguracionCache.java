package com.sistemainventario.productos.infraestructura.configuracion;

import io.smallrye.config.ConfigMapping;
import java.time.Duration;

@ConfigMapping(prefix = "cache")
public interface ConfiguracionCache {

    Duration ttlProductos();
}
