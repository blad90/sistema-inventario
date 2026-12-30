package com.sistemainventario.productos.infraestructura.salida.cache;

import java.time.Duration;
import java.util.Optional;

/** Almacén de texto con caducidad. Cualquier operación puede fallar si Redis no está disponible. */
public interface AlmacenCache {

    Optional<String> leer(String clave);

    void guardar(String clave, String valor, Duration ttl);
}
