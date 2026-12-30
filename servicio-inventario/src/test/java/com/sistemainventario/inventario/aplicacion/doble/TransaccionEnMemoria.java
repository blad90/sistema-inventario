package com.sistemainventario.inventario.aplicacion.doble;

import com.sistemainventario.inventario.aplicacion.puerto.salida.Transaccion;
import java.util.function.Supplier;

/** Confirma si el bloque termina bien y restaura el estado previo si lanza una excepción. */
public final class TransaccionEnMemoria implements Transaccion {

    private final EstadoEnMemoria estado;

    public TransaccionEnMemoria(EstadoEnMemoria estado) {
        this.estado = estado;
    }

    @Override
    public <T> T ejecutar(Supplier<T> trabajo) {
        var antes = estado.instantanea();
        estado.transaccionActiva = true;
        try {
            return trabajo.get();
        } catch (RuntimeException e) {
            estado.restaurar(antes);
            throw e;
        } finally {
            estado.transaccionActiva = false;
        }
    }
}
