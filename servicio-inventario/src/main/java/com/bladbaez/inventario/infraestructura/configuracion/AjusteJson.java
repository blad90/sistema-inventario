package com.sistemainventario.inventario.infraestructura.configuracion;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.jackson.ObjectMapperCustomizer;
import jakarta.inject.Singleton;

/** Rechaza {@code "cantidad": 1.5}: por defecto Jackson la truncaría a 1 sin avisar. */
@Singleton
public class AjusteJson implements ObjectMapperCustomizer {

    @Override
    public void customize(ObjectMapper json) {
        json.disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT);
    }
}
