package com.sistemainventario.inventario.dominio.modelo;

/** Sentido de un movimiento de inventario. */
public enum TipoMovimiento {

    ENTRADA(1),
    SALIDA(-1);

    private final int signo;

    TipoMovimiento(int signo) {
        this.signo = signo;
    }

    /** Variación firmada que este tipo de movimiento produce sobre el stock. */
    public long variacion(long cantidad) {
        return signo * cantidad;
    }
}
