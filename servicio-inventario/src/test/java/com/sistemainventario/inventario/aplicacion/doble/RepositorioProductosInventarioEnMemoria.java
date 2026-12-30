package com.sistemainventario.inventario.aplicacion.doble;

import com.sistemainventario.inventario.aplicacion.puerto.salida.RepositorioProductosInventario;
import com.sistemainventario.inventario.dominio.modelo.ProductoInventario;
import com.sistemainventario.inventario.dominio.modelo.TipoMovimiento;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;

/** Reproduce el contrato documentado en el puerto, incluidas las condiciones del UPDATE atómico. */
public final class RepositorioProductosInventarioEnMemoria implements RepositorioProductosInventario {

    private final EstadoEnMemoria estado;
    /** Simula que otra actualización con versión igual o posterior se adelantó (el UPDATE no afecta filas). */
    public boolean rechazarActualizacionDeCatalogo;
    /** Simula una inconsistencia: el UPDATE atómico no se aplica aunque el producto esté activo. */
    public boolean rechazarMovimientos;

    public RepositorioProductosInventarioEnMemoria(EstadoEnMemoria estado) {
        this.estado = estado;
    }

    @Override
    public Optional<ProductoInventario> buscarPorId(UUID productoId) {
        return Optional.ofNullable(estado.productos.get(productoId));
    }

    @Override
    public void crear(ProductoInventario producto) {
        if (estado.productos.putIfAbsent(producto.productoId(), producto) != null) {
            throw new IllegalStateException("Clave duplicada: " + producto.productoId());
        }
    }

    @Override
    public boolean actualizarCatalogo(ProductoInventario nuevo) {
        ProductoInventario almacenado = estado.productos.get(nuevo.productoId());
        if (rechazarActualizacionDeCatalogo || almacenado == null || nuevo.versionProducto() <= almacenado.versionProducto()) {
            return false;
        }
        // El stock NO se toma del objeto recibido: se conserva el almacenado.
        estado.productos.put(nuevo.productoId(), new ProductoInventario(
                nuevo.productoId(), nuevo.sku(), nuevo.nombre(), nuevo.categoria(),
                nuevo.activo(), nuevo.versionProducto(), almacenado.stockActual()));
        return true;
    }

    @Override
    public OptionalLong aplicarMovimiento(UUID productoId, TipoMovimiento tipo, long cantidad) {
        ProductoInventario p = estado.productos.get(productoId);
        if (rechazarMovimientos || p == null || !p.activo()) {
            return OptionalLong.empty();
        }
        long resultante = p.stockActual() + tipo.variacion(cantidad);
        if (resultante < 0) {
            return OptionalLong.empty();
        }
        estado.productos.put(productoId, new ProductoInventario(
                p.productoId(), p.sku(), p.nombre(), p.categoria(), p.activo(), p.versionProducto(), resultante));
        return OptionalLong.of(resultante);
    }
}
