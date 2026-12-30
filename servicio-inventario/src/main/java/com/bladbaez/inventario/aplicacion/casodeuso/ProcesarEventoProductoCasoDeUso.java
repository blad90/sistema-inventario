package com.sistemainventario.inventario.aplicacion.casodeuso;

import com.sistemainventario.inventario.aplicacion.comando.EventoProductoRecibido;
import com.sistemainventario.inventario.aplicacion.puerto.entrada.ProcesarEventoProducto;
import com.sistemainventario.inventario.aplicacion.puerto.salida.InvalidadorCacheStock;
import com.sistemainventario.inventario.aplicacion.puerto.salida.RepositorioEventosProcesados;
import com.sistemainventario.inventario.aplicacion.puerto.salida.RepositorioProductosInventario;
import com.sistemainventario.inventario.aplicacion.puerto.salida.Transaccion;
import com.sistemainventario.inventario.aplicacion.resultado.ResultadoProcesamiento;
import com.sistemainventario.inventario.dominio.excepcion.EventoNoAplicableException;
import com.sistemainventario.inventario.dominio.modelo.ProductoInventario;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Consumidor idempotente de los eventos de Productos.
 * <p>
 * Todo ocurre en una transacción: el registro del evento como procesado y su efecto se confirman juntos o no
 * se confirma ninguno. Si el efecto falla, el registro se revierte y el reintento del broker vuelve a procesar
 * el evento; si el registro estuviera fuera de la transacción, un fallo lo daría por hecho y se perdería.
 * <p>
 * Dos defensas distintas, con propósitos distintos: {@code eventoId} descarta reentregas del mismo mensaje;
 * {@code versionProducto} descarta mensajes distintos pero obsoletos.
 */
public final class ProcesarEventoProductoCasoDeUso implements ProcesarEventoProducto {

    private static final System.Logger LOG = System.getLogger(ProcesarEventoProductoCasoDeUso.class.getName());

    private final RepositorioProductosInventario productos;
    private final RepositorioEventosProcesados procesados;
    private final InvalidadorCacheStock cache;
    private final Transaccion transaccion;

    public ProcesarEventoProductoCasoDeUso(
            RepositorioProductosInventario productos,
            RepositorioEventosProcesados procesados,
            InvalidadorCacheStock cache,
            Transaccion transaccion) {
        this.productos = Objects.requireNonNull(productos);
        this.procesados = Objects.requireNonNull(procesados);
        this.cache = Objects.requireNonNull(cache);
        this.transaccion = Objects.requireNonNull(transaccion);
    }

    @Override
    public ResultadoProcesamiento ejecutar(EventoProductoRecibido evento) {
        ResultadoProcesamiento resultado = transaccion.ejecutar(() -> procesar(evento));
        if (resultado == ResultadoProcesamiento.APLICADO) {
            invalidarCache(evento.productoId());
        } else {
            LOG.log(System.Logger.Level.INFO,
                    "Evento {0} ({1}) del producto {2} descartado: {3}",
                    evento.eventoId(), evento.tipo(), evento.productoId(), resultado);
        }
        return resultado;
    }

    /** La vista de stock en caché incluye sku, nombre y activo, que este caso de uso modifica. */
    private void invalidarCache(UUID productoId) {
        try {
            cache.invalidar(productoId);
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.WARNING, "No se pudo invalidar la caché de stock de " + productoId, e);
        }
    }

    private ResultadoProcesamiento procesar(EventoProductoRecibido e) {
        if (!procesados.registrarSiNoExiste(e.eventoId(), e.tipo().name())) {
            return ResultadoProcesamiento.DUPLICADO;
        }
        Optional<ProductoInventario> actual = productos.buscarPorId(e.productoId());
        return switch (e.tipo()) {
            case CREADO, ACTUALIZADO -> sincronizar(e, actual);
            case ELIMINADO -> eliminar(e, actual);
        };
    }

    /**
     * Creado y actualizado se tratan igual porque ambos transportan el estado COMPLETO del producto: si no se
     * conoce, se crea; si se conoce, se actualiza solo cuando la versión es posterior. Así una actualización que
     * llegue antes que su creación no bloquea el flujo.
     */
    private ResultadoProcesamiento sincronizar(EventoProductoRecibido e, Optional<ProductoInventario> actual) {
        if (actual.isEmpty()) {
            productos.crear(ProductoInventario.nuevo(
                    e.productoId(), e.sku(), e.nombre(), e.categoria(), e.versionProducto()));
            return ResultadoProcesamiento.APLICADO;
        }
        ProductoInventario producto = actual.get();
        if (!producto.aceptaVersion(e.versionProducto())) {
            return ResultadoProcesamiento.OBSOLETO;
        }
        boolean actualizado = productos.actualizarCatalogo(
                producto.conDatosDeCatalogo(e.sku(), e.nombre(), e.categoria(), e.versionProducto()));
        return actualizado ? ResultadoProcesamiento.APLICADO : ResultadoProcesamiento.OBSOLETO;
    }

    /**
     * La eliminación solo trae el SKU, así que no puede crear un producto desconocido. Se rechaza para que el
     * broker lo reintente (por si la creación está en camino) y, agotados los reintentos, lo envíe a la DLQ.
     */
    private ResultadoProcesamiento eliminar(EventoProductoRecibido e, Optional<ProductoInventario> actual) {
        ProductoInventario producto = actual.orElseThrow(() -> new EventoNoAplicableException(
                "No se puede eliminar el producto %s: no se conoce en inventario".formatted(e.productoId())));
        if (!producto.aceptaVersion(e.versionProducto())) {
            return ResultadoProcesamiento.OBSOLETO;
        }
        return productos.actualizarCatalogo(producto.desactivar(e.versionProducto()))
                ? ResultadoProcesamiento.APLICADO
                : ResultadoProcesamiento.OBSOLETO;
    }
}
