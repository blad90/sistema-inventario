package com.sistemainventario.inventario.aplicacion.puerto.salida;

import java.util.UUID;

/** Abstrae la generación de identificadores para que las pruebas sean deterministas. */
public interface GeneradorIdentificadores {

    UUID nuevo();
}
