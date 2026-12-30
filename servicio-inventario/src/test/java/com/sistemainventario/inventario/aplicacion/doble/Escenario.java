package com.sistemainventario.inventario.aplicacion.doble;

import com.sistemainventario.inventario.aplicacion.casodeuso.ConsultarMovimientosCasoDeUso;
import com.sistemainventario.inventario.aplicacion.casodeuso.ConsultarStockCasoDeUso;
import com.sistemainventario.inventario.aplicacion.casodeuso.ProcesarEventoProductoCasoDeUso;
import com.sistemainventario.inventario.aplicacion.casodeuso.RegistrarMovimientoCasoDeUso;
import com.sistemainventario.inventario.dominio.modelo.ProductoInventario;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

/** Ensambla los casos de uso con dobles en memoria. Cada prueba crea el suyo: no se comparte estado. */
public final class Escenario {

    public static final Instant AHORA = Instant.parse("2026-12-16T12:00:00Z");
    public static final UUID PRODUCTO = UUID.fromString("0d9b7c9e-5a43-4a3b-8f2e-1c6d4b7a9e20");

    public final EstadoEnMemoria estado = new EstadoEnMemoria();
    public final RepositorioProductosInventarioEnMemoria productos = new RepositorioProductosInventarioEnMemoria(estado);
    public final RepositorioMovimientosEnMemoria movimientos = new RepositorioMovimientosEnMemoria(estado);
    public final RepositorioEventosProcesadosEnMemoria procesados = new RepositorioEventosProcesadosEnMemoria(estado);
    public final RegistroEventosSalientesEnMemoria eventos = new RegistroEventosSalientesEnMemoria(estado);
    public final InvalidadorCacheStockFalso cache = new InvalidadorCacheStockFalso(estado);
    public final TransaccionEnMemoria transaccion = new TransaccionEnMemoria(estado);
    public final GeneradorIdentificadoresSecuencial ids = new GeneradorIdentificadoresSecuencial();
    public final Clock reloj = Clock.fixed(AHORA, ZoneOffset.UTC);

    public RegistrarMovimientoCasoDeUso registrarMovimiento() {
        return new RegistrarMovimientoCasoDeUso(productos, movimientos, eventos, cache, transaccion, ids, reloj);
    }

    public ConsultarStockCasoDeUso consultarStock() {
        return new ConsultarStockCasoDeUso(productos);
    }

    public ConsultarMovimientosCasoDeUso consultarMovimientos() {
        return new ConsultarMovimientosCasoDeUso(productos, movimientos);
    }

    public ProcesarEventoProductoCasoDeUso procesarEvento() {
        return new ProcesarEventoProductoCasoDeUso(productos, procesados, cache, transaccion);
    }

    /** Deja un producto ya conocido, con el stock indicado. */
    public ProductoInventario sembrar(UUID id, long stock, boolean activo, long version) {
        var p = new ProductoInventario(id, "TEC-0001", "Teclado", "Periféricos", activo, version, stock);
        estado.productos.put(id, p);
        return p;
    }

    public ProductoInventario sembrar(long stock) {
        return sembrar(PRODUCTO, stock, true, 0);
    }
}
