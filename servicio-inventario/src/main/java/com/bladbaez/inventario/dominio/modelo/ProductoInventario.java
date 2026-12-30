package com.sistemainventario.inventario.dominio.modelo;

import static com.sistemainventario.inventario.dominio.modelo.Validaciones.noNegativo;
import static com.sistemainventario.inventario.dominio.modelo.Validaciones.noNulo;
import static com.sistemainventario.inventario.dominio.modelo.Validaciones.textoObligatorio;

import java.util.UUID;

/**
 * Réplica local mínima de un producto del catálogo, con su stock actual.
 * <p>
 * Los datos de catálogo los dicta Productos mediante eventos; el stock solo cambia por movimientos
 * de inventario. Por eso las operaciones de catálogo de este tipo nunca alteran {@code stockActual}.
 *
 * @param versionProducto versión del producto en Productos; permite descartar eventos obsoletos o repetidos
 */
public record ProductoInventario(
        UUID productoId,
        String sku,
        String nombre,
        String categoria,
        boolean activo,
        long versionProducto,
        long stockActual) {

    public static final int SKU_MAXIMO = 64;
    public static final int NOMBRE_MAXIMO = 200;
    public static final int CATEGORIA_MAXIMA = 100;

    public ProductoInventario {
        noNulo(productoId, "productoId");
        textoObligatorio(sku, "sku", SKU_MAXIMO);
        textoObligatorio(nombre, "nombre", NOMBRE_MAXIMO);
        textoObligatorio(categoria, "categoria", CATEGORIA_MAXIMA);
        noNegativo(versionProducto, "versionProducto");
        noNegativo(stockActual, "stockActual");
    }

    /** Producto recién conocido: activo y con stock cero. */
    public static ProductoInventario nuevo(
            UUID productoId, String sku, String nombre, String categoria, long versionProducto) {
        return new ProductoInventario(productoId, sku, nombre, categoria, true, versionProducto, 0);
    }

    /** Indica si un evento con esa versión es posterior a la ya aplicada (y por tanto debe aplicarse). */
    public boolean aceptaVersion(long versionEntrante) {
        return versionEntrante > versionProducto;
    }

    /** Copia con los datos de catálogo nuevos. El llamador debe comprobar antes {@link #aceptaVersion(long)}. */
    public ProductoInventario conDatosDeCatalogo(String sku, String nombre, String categoria, long version) {
        exigirVersionPosterior(version);
        return new ProductoInventario(productoId, sku, nombre, categoria, activo, version, stockActual);
    }

    /** Copia desactivada (eliminación lógica). Conserva stock y datos. */
    public ProductoInventario desactivar(long version) {
        exigirVersionPosterior(version);
        return new ProductoInventario(productoId, sku, nombre, categoria, false, version, stockActual);
    }

    private void exigirVersionPosterior(long version) {
        if (!aceptaVersion(version)) {
            throw new IllegalStateException(
                    "La versión %d no es posterior a la aplicada (%d)".formatted(version, versionProducto));
        }
    }
}
