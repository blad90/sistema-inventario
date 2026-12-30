package com.sistemainventario.productos.infraestructura.configuracion;

import io.smallrye.config.ConfigMapping;

@ConfigMapping(prefix = "usuarios")
public interface ConfiguracionUsuarios {

    Cuenta admin();

    Cuenta basico();

    interface Cuenta {

        String nombre();

        String clave();
    }
}
