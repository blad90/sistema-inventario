package com.sistemainventario.inventario.infraestructura.configuracion;

import io.smallrye.config.ConfigMapping;
import java.time.Duration;

@ConfigMapping(prefix = "cache")
public interface ConfiguracionCache {

    Duration ttlStock();
}
