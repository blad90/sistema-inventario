package com.sistemainventario.inventario.aplicacion.puerto.salida;

import java.util.function.Supplier;

/**
 * Límite transaccional. La aplicación no conoce JTA ni Quarkus: pide ejecutar un bloque de forma atómica.
 * Si el bloque lanza una excepción, todo lo escrito dentro se revierte.
 */
public interface Transaccion {

    <T> T ejecutar(Supplier<T> trabajo);
}
