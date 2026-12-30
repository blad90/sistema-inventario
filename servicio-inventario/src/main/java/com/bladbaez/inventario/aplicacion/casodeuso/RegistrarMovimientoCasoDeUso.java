package com.sistemainventario.inventario.aplicacion.casodeuso;

import com.sistemainventario.inventario.aplicacion.comando.ComandoRegistrarMovimiento;
import com.sistemainventario.inventario.aplicacion.puerto.entrada.RegistrarMovimiento;
import com.sistemainventario.inventario.aplicacion.puerto.salida.GeneradorIdentificadores;
import com.sistemainventario.inventario.aplicacion.puerto.salida.InvalidadorCacheStock;
import com.sistemainventario.inventario.aplicacion.puerto.salida.RegistroEventosSalientes;
import com.sistemainventario.inventario.aplicacion.puerto.salida.RepositorioMovimientos;
import com.sistemainventario.inventario.aplicacion.puerto.salida.RepositorioProductosInventario;
import com.sistemainventario.inventario.aplicacion.puerto.salida.Transaccion;
import com.sistemainventario.inventario.aplicacion.resultado.ResultadoMovimiento;
import com.sistemainventario.inventario.dominio.evento.InventarioAjustado;
import com.sistemainventario.inventario.dominio.excepcion.ExcepcionDeDominio;
import com.sistemainventario.inventario.dominio.excepcion.ProductoInactivoException;
import com.sistemainventario.inventario.dominio.excepcion.ProductoNoEncontradoException;
import com.sistemainventario.inventario.dominio.excepcion.StockInsuficienteException;
import com.sistemainventario.inventario.dominio.modelo.MovimientoInventario;
import com.sistemainventario.inventario.dominio.modelo.TipoMovimiento;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Registra un movimiento de inventario.
 * <p>
 * En una única transacción: (1) UPDATE atómico del stock, (2) inserción del movimiento y (3) inserción del
 * evento en el Outbox. La caché se invalida DESPUÉS del commit: invalidar antes permitiría que una lectura
 * concurrente repoblara la caché con el valor anterior.
 */
public final class RegistrarMovimientoCasoDeUso implements RegistrarMovimiento {

    private static final System.Logger LOG = System.getLogger(RegistrarMovimientoCasoDeUso.class.getName());

    private final RepositorioProductosInventario productos;
    private final RepositorioMovimientos movimientos;
    private final RegistroEventosSalientes eventos;
    private final InvalidadorCacheStock cache;
    private final Transaccion transaccion;
    private final GeneradorIdentificadores ids;
    private final Clock reloj;

    public RegistrarMovimientoCasoDeUso(
            RepositorioProductosInventario productos,
            RepositorioMovimientos movimientos,
            RegistroEventosSalientes eventos,
            InvalidadorCacheStock cache,
            Transaccion transaccion,
            GeneradorIdentificadores ids,
            Clock reloj) {
        this.productos = Objects.requireNonNull(productos);
        this.movimientos = Objects.requireNonNull(movimientos);
        this.eventos = Objects.requireNonNull(eventos);
        this.cache = Objects.requireNonNull(cache);
        this.transaccion = Objects.requireNonNull(transaccion);
        this.ids = Objects.requireNonNull(ids);
        this.reloj = Objects.requireNonNull(reloj);
    }

    @Override
    public ResultadoMovimiento ejecutar(ComandoRegistrarMovimiento comando) {
        ResultadoMovimiento resultado = transaccion.ejecutar(() -> registrar(comando));
        invalidarCache(comando.productoId());
        return resultado;
    }

    private ResultadoMovimiento registrar(ComandoRegistrarMovimiento c) {
        long stockResultante = productos
                .aplicarMovimiento(c.productoId(), c.tipo(), c.cantidad())
                .orElseThrow(() -> diagnosticarRechazo(c));

        Instant ahora = reloj.instant();
        MovimientoInventario movimiento = new MovimientoInventario(
                ids.nuevo(), c.productoId(), c.tipo(), c.cantidad(), stockResultante, c.motivo(), c.usuario(), ahora);
        movimientos.guardar(movimiento);

        eventos.registrar(new InventarioAjustado(
                ids.nuevo(),
                ahora,
                movimiento.productoId(),
                movimiento.id(),
                movimiento.tipo(),
                movimiento.cantidad(),
                movimiento.stockAnterior(),
                movimiento.stockResultante(),
                movimiento.motivo(),
                movimiento.usuario()));

        return new ResultadoMovimiento(
                movimiento.id(),
                movimiento.productoId(),
                movimiento.tipo(),
                movimiento.cantidad(),
                movimiento.stockAnterior(),
                movimiento.stockResultante(),
                movimiento.motivo(),
                movimiento.usuario(),
                movimiento.creadoEn());
    }

    /**
     * El UPDATE atómico no explica por qué no se aplicó. Solo en el camino de error se lee el producto para
     * distinguir las causas, de modo que el camino feliz sigue siendo una única sentencia.
     */
    private ExcepcionDeDominio diagnosticarRechazo(ComandoRegistrarMovimiento c) {
        UUID id = c.productoId();
        return productos
                .buscarPorId(id)
                .<ExcepcionDeDominio>map(p -> {
                    if (!p.activo()) {
                        return new ProductoInactivoException(id);
                    }
                    if (c.tipo() == TipoMovimiento.SALIDA) {
                        return new StockInsuficienteException(id, p.stockActual(), c.cantidad());
                    }
                    // Una entrada sobre un producto activo no puede ser rechazada: es una inconsistencia, no un error del cliente.
                    throw new IllegalStateException("Entrada rechazada para el producto activo " + id);
                })
                .orElseGet(() -> new ProductoNoEncontradoException(id));
    }

    private void invalidarCache(UUID productoId) {
        try {
            cache.invalidar(productoId);
        } catch (RuntimeException e) {
            // El movimiento ya está confirmado; el TTL de la caché acota el desfase.
            LOG.log(System.Logger.Level.WARNING, "No se pudo invalidar la caché de stock de " + productoId, e);
        }
    }
}
