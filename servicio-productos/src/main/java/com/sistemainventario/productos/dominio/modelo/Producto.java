package com.sistemainventario.productos.dominio.modelo;

import static com.sistemainventario.productos.dominio.modelo.Validaciones.noNegativo;
import static com.sistemainventario.productos.dominio.modelo.Validaciones.noNulo;
import static com.sistemainventario.productos.dominio.modelo.Validaciones.textoObligatorio;
import static com.sistemainventario.productos.dominio.modelo.Validaciones.textoOpcional;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Producto del catálogo. El SKU es inmutable. {@code version} avanza en cada cambio y viaja en los eventos
 * como {@code versionProducto}, para que los consumidores descarten los obsoletos.
 */
public record Producto(
        UUID id,
        String sku,
        String nombre,
        String descripcion,
        Dinero precio,
        String categoria,
        boolean activo,
        long version,
        Instant creadoEn,
        Instant actualizadoEn) {

    public static final int SKU_MAXIMO = 64;
    public static final int NOMBRE_MAXIMO = 200;
    public static final int DESCRIPCION_MAXIMA = 5_000;
    public static final int CATEGORIA_MAXIMA = 100;

    public Producto {
        noNulo(id, "id");
        sku = textoObligatorio(sku, "sku", SKU_MAXIMO).strip();
        nombre = textoObligatorio(nombre, "nombre", NOMBRE_MAXIMO).strip();
        textoOpcional(descripcion, "descripcion", DESCRIPCION_MAXIMA);
        noNulo(precio, "precio");
        categoria = textoObligatorio(categoria, "categoria", CATEGORIA_MAXIMA).strip();
        noNegativo(version, "version");
        noNulo(creadoEn, "creadoEn");
        noNulo(actualizadoEn, "actualizadoEn");
    }

    public static Producto nuevo(UUID id, String sku, String nombre, String descripcion, Dinero precio,
            String categoria, Instant ahora) {
        return new Producto(id, sku, nombre, descripcion, precio, categoria, true, 0, ahora, ahora);
    }

    /** Devuelve {@code this} si nada cambia: sin versión nueva no hay evento ni historial innecesarios. */
    public Producto actualizar(String nombre, String descripcion, Dinero precio, String categoria, Instant ahora) {
        var nuevo = new Producto(id, sku, nombre, descripcion, precio, categoria, activo, version + 1, creadoEn, ahora);
        boolean igual = nuevo.nombre.equals(this.nombre)
                && Objects.equals(nuevo.descripcion, this.descripcion)
                && nuevo.precio.equals(this.precio)
                && nuevo.categoria.equals(this.categoria);
        return igual ? this : nuevo;
    }

    /** Eliminación lógica (ADR-0005). */
    public Producto eliminar(Instant ahora) {
        return new Producto(id, sku, nombre, descripcion, precio, categoria, false, version + 1, creadoEn, ahora);
    }
}
