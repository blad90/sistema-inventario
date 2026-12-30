package com.sistemainventario.productos.aplicacion.casodeuso;

import com.sistemainventario.productos.aplicacion.comando.ComandoActualizarProducto;
import com.sistemainventario.productos.aplicacion.comando.ComandoCrearProducto;
import com.sistemainventario.productos.aplicacion.puerto.entrada.GestionarProductos;
import com.sistemainventario.productos.aplicacion.puerto.salida.GeneradorIdentificadores;
import com.sistemainventario.productos.aplicacion.puerto.salida.InvalidadorCacheProductos;
import com.sistemainventario.productos.aplicacion.puerto.salida.RegistroEventosSalientes;
import com.sistemainventario.productos.aplicacion.puerto.salida.RepositorioHistorialPrecios;
import com.sistemainventario.productos.aplicacion.puerto.salida.RepositorioProductos;
import com.sistemainventario.productos.aplicacion.puerto.salida.Transaccion;
import com.sistemainventario.productos.dominio.evento.EventoProducto;
import com.sistemainventario.productos.dominio.evento.TipoEventoProducto;
import com.sistemainventario.productos.dominio.excepcion.ProductoNoEncontradoException;
import com.sistemainventario.productos.dominio.modelo.Dinero;
import com.sistemainventario.productos.dominio.modelo.HistorialPrecio;
import com.sistemainventario.productos.dominio.modelo.Producto;
import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

/**
 * Escrituras del catálogo. Producto, historial de precio y evento se confirman en una sola transacción; la
 * caché se invalida después del commit.
 */
public final class GestionarProductosCasoDeUso implements GestionarProductos {

    private static final System.Logger LOG = System.getLogger(GestionarProductosCasoDeUso.class.getName());

    private final RepositorioProductos productos;
    private final RepositorioHistorialPrecios historial;
    private final RegistroEventosSalientes eventos;
    private final InvalidadorCacheProductos cache;
    private final Transaccion transaccion;
    private final GeneradorIdentificadores ids;
    private final Clock reloj;

    public GestionarProductosCasoDeUso(
            RepositorioProductos productos,
            RepositorioHistorialPrecios historial,
            RegistroEventosSalientes eventos,
            InvalidadorCacheProductos cache,
            Transaccion transaccion,
            GeneradorIdentificadores ids,
            Clock reloj) {
        this.productos = Objects.requireNonNull(productos);
        this.historial = Objects.requireNonNull(historial);
        this.eventos = Objects.requireNonNull(eventos);
        this.cache = Objects.requireNonNull(cache);
        this.transaccion = Objects.requireNonNull(transaccion);
        this.ids = Objects.requireNonNull(ids);
        this.reloj = Objects.requireNonNull(reloj);
    }

    @Override
    public Producto crear(ComandoCrearProducto c) {
        Producto creado = transaccion.ejecutar(() -> {
            Producto producto = Producto.nuevo(
                    ids.nuevo(), c.sku(), c.nombre(), c.descripcion(), c.precio(), c.categoria(), reloj.instant());
            productos.crear(producto);
            registrarPrecio(producto, c.usuario());
            eventos.registrar(EventoProducto.de(TipoEventoProducto.CREADO, producto, ids.nuevo()));
            return producto;
        });
        invalidarCache();
        return creado;
    }

    @Override
    public Producto actualizar(ComandoActualizarProducto c) {
        Producto resultado = transaccion.ejecutar(() -> {
            Producto actual = bloquear(c.id());
            String moneda = c.moneda() == null ? actual.precio().moneda() : c.moneda();
            Producto nuevo = actual.actualizar(
                    c.nombre(), c.descripcion(), new Dinero(c.precio(), moneda), c.categoria(), reloj.instant());
            if (nuevo == actual) {
                return actual;
            }
            productos.actualizar(nuevo);
            if (!nuevo.precio().equals(actual.precio())) {
                registrarPrecio(nuevo, c.usuario());
            }
            eventos.registrar(EventoProducto.de(TipoEventoProducto.ACTUALIZADO, nuevo, ids.nuevo()));
            return nuevo;
        });
        invalidarCache();
        return resultado;
    }

    @Override
    public void eliminar(UUID id) {
        transaccion.ejecutar(() -> {
            Producto eliminado = bloquear(id).eliminar(reloj.instant());
            productos.actualizar(eliminado);
            eventos.registrar(EventoProducto.de(TipoEventoProducto.ELIMINADO, eliminado, ids.nuevo()));
            return eliminado;
        });
        invalidarCache();
    }

    private Producto bloquear(UUID id) {
        return productos.buscarActivoParaModificar(id).orElseThrow(() -> new ProductoNoEncontradoException(id));
    }

    private void registrarPrecio(Producto p, String usuario) {
        historial.guardar(new HistorialPrecio(ids.nuevo(), p.id(), p.precio(), p.actualizadoEn(), usuario));
    }

    private void invalidarCache() {
        try {
            cache.invalidar();
        } catch (RuntimeException e) {
            // El cambio ya está confirmado; el TTL acota el desfase.
            LOG.log(System.Logger.Level.WARNING, "No se pudo invalidar la caché de productos", e);
        }
    }
}
