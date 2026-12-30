package com.sistemainventario.inventario.aplicacion.doble;

import com.sistemainventario.inventario.aplicacion.puerto.salida.GeneradorIdentificadores;
import java.util.UUID;

/** Identificadores predecibles: 00000000-0000-0000-0000-000000000001, ...002, etc. */
public final class GeneradorIdentificadoresSecuencial implements GeneradorIdentificadores {

    private long contador;

    @Override
    public UUID nuevo() {
        return new UUID(0, ++contador);
    }
}
