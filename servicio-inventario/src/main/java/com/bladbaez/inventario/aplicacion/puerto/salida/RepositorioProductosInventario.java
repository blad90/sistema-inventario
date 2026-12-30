package com.sistemainventario.inventario.aplicacion.puerto.salida;

import com.sistemainventario.inventario.dominio.modelo.ProductoInventario;
import com.sistemainventario.inventario.dominio.modelo.TipoMovimiento;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;

public interface RepositorioProductosInventario {

    Optional<ProductoInventario> buscarPorId(UUID productoId);

    /** Inserta un producto nuevo. El stock inicial es el del objeto (cero para un producto recién conocido). */
    void crear(ProductoInventario producto);

    /**
     * Actualiza SOLO los datos de catálogo (sku, nombre, categoría, activo, versión), nunca el stock, y solo
     * si {@code versionProducto} es mayor que la almacenada.
     * <p>
     * Que no toque el stock es un requisito de corrección: el objeto recibido pudo leerse antes de un
     * movimiento concurrente, y escribirlo entero pisaría ese movimiento (actualización perdida).
     *
     * @return {@code true} si se actualizó; {@code false} si la versión almacenada ya era igual o posterior
     */
    boolean actualizarCatalogo(ProductoInventario producto);

    /**
     * Aplica un movimiento de forma ATÓMICA en una sola sentencia, sin leer antes de escribir. Condiciones:
     * el producto existe, está activo y, si es una salida, hay stock suficiente.
     * <p>
     * Contrato de implementación SQL:
     * <pre>
     * UPDATE producto_inventario
     *    SET stock_actual = stock_actual + :variacion, actualizado_en = now()
     *  WHERE producto_id = :id AND activo
     *    AND stock_actual + :variacion &gt;= 0
     * RETURNING stock_actual
     * </pre>
     *
     * @return el stock resultante, o vacío si alguna condición no se cumple
     */
    OptionalLong aplicarMovimiento(UUID productoId, TipoMovimiento tipo, long cantidad);
}
