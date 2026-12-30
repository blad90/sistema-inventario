package com.sistemainventario.productos.aplicacion.puerto.salida;

import java.util.UUID;

/** Abstrae la generación de identificadores para que las pruebas sean deterministas. */
public interface GeneradorIdentificadores {

    UUID nuevo();
}
