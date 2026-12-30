package com.sistemainventario.inventario.aplicacion.resultado;

/** Qué hizo el consumidor con un evento. Sirve para observabilidad y pruebas; todos son éxitos (ack). */
public enum ResultadoProcesamiento {
    /** El evento cambió el estado local. */
    APLICADO,
    /** Ya se había procesado un evento con el mismo identificador. */
    DUPLICADO,
    /** Su versión de producto no es posterior a la ya aplicada. */
    OBSOLETO
}
