package com.sistemainventario.inventario.infraestructura.configuracion;

import com.sistemainventario.inventario.aplicacion.puerto.salida.Transaccion;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.function.Supplier;

/**
 * Siempre abre una transacción NUEVA: al volver de {@code ejecutar} el commit ya ocurrió, que es lo que los
 * casos de uso necesitan para invalidar la caché después y no antes.
 */
@ApplicationScoped
public class TransaccionQuarkus implements Transaccion {

    @Override
    public <T> T ejecutar(Supplier<T> trabajo) {
        return QuarkusTransaction.requiringNew().call(trabajo::get);
    }
}
