package com.sistemainventario.inventario.infraestructura.configuracion;

import io.smallrye.config.ConfigMapping;
import java.time.Duration;

@ConfigMapping(prefix = "outbox")
public interface ConfiguracionOutbox {

    Duration intervalo();

    int tamanoLote();

    /** Debe superar a {@code delivery.timeout.ms}: así, al rendirse, Kafka ya no puede entregar el mensaje tarde. */
    Duration esperaEnvio();
}
