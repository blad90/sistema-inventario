package com.sistemainventario.productos.infraestructura.configuracion;

import io.smallrye.config.ConfigMapping;
import java.time.Duration;

@ConfigMapping(prefix = "tasas")
public interface ConfiguracionTasas {

    /** URL sin {@code /latest/...}. Con clave propia: {@code https://v6.exchangerate-api.com/v6/CLAVE}. */
    String url();

    /** Moneda de la tabla de tasas y de los productos que no indiquen otra. */
    String monedaBase();

    Duration timeout();

    Duration vigencia();

    Duration antiguedadMaxima();

    Duration pausaTrasFallo();
}
