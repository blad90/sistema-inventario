package com.sistemainventario.productos.aplicacion.puerto.salida;

import com.sistemainventario.productos.dominio.excepcion.SkuDuplicadoException;
import com.sistemainventario.productos.dominio.modelo.Producto;
import java.util.Optional;
import java.util.UUID;

public interface RepositorioProductos {

    /** Lanza {@link SkuDuplicadoException} si el SKU ya existe, sin distinguir mayúsculas. */
    void crear(Producto producto);

    /**
     * Lee un producto activo y BLOQUEA su fila hasta el fin de la transacción ({@code SELECT ... FOR UPDATE}).
     * Serializa los cambios de un mismo producto, y con ello la versión y el orden de sus eventos en el Outbox.
     */
    Optional<Producto> buscarActivoParaModificar(UUID id);

    void actualizar(Producto producto);

    /** Indica si el producto existe, activo o eliminado. */
    boolean existe(UUID id);
}
