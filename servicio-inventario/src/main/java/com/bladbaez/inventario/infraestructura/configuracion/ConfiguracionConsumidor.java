package com.sistemainventario.inventario.infraestructura.configuracion;

import io.smallrye.config.ConfigMapping;
import java.time.Duration;

@ConfigMapping(prefix = "consumidor")
public interface ConfiguracionConsumidor {

    int intentosMaximos();

    Duration esperaInicial();

    Duration esperaMaxima();
}
