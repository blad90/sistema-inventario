package com.sistemainventario.inventario.aplicacion.puerto.salida;

/**
 * Fallo TRANSITORIO de una dependencia (base de datos caída, interbloqueo...). Forma parte del contrato de los
 * puertos de salida: permite a los adaptadores de entrada decidir (REST responde 503; el consumidor reintenta
 * sin enviar a la DLQ) sin conocer la tecnología que falló.
 */
public class DependenciaNoDisponibleException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DependenciaNoDisponibleException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
