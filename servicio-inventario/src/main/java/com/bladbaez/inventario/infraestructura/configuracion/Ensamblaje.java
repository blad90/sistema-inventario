package com.sistemainventario.inventario.infraestructura.configuracion;

import com.sistemainventario.inventario.aplicacion.casodeuso.ConsultarMovimientosCasoDeUso;
import com.sistemainventario.inventario.aplicacion.casodeuso.ConsultarStockCasoDeUso;
import com.sistemainventario.inventario.aplicacion.casodeuso.ProcesarEventoProductoCasoDeUso;
import com.sistemainventario.inventario.aplicacion.casodeuso.RegistrarMovimientoCasoDeUso;
import com.sistemainventario.inventario.aplicacion.puerto.entrada.ConsultarMovimientos;
import com.sistemainventario.inventario.aplicacion.puerto.entrada.ConsultarStock;
import com.sistemainventario.inventario.aplicacion.puerto.entrada.ProcesarEventoProducto;
import com.sistemainventario.inventario.aplicacion.puerto.entrada.RegistrarMovimiento;
import com.sistemainventario.inventario.aplicacion.puerto.salida.RegistroEventosSalientes;
import com.sistemainventario.inventario.aplicacion.puerto.salida.RepositorioEventosProcesados;
import com.sistemainventario.inventario.aplicacion.puerto.salida.RepositorioMovimientos;
import com.sistemainventario.inventario.aplicacion.puerto.salida.RepositorioProductosInventario;
import com.sistemainventario.inventario.aplicacion.puerto.salida.Transaccion;
import com.sistemainventario.inventario.infraestructura.entrada.mensajeria.PoliticaReintentos;
import com.sistemainventario.inventario.infraestructura.salida.cache.CacheStock;
import com.sistemainventario.inventario.infraestructura.salida.cache.ConsultarStockConCache;
import com.sistemainventario.inventario.infraestructura.salida.mensajeria.EnviadorEventos;
import com.sistemainventario.inventario.infraestructura.salida.mensajeria.OutboxJdbc;
import com.sistemainventario.inventario.infraestructura.salida.mensajeria.PublicadorOutbox;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;
import java.time.Clock;
import java.time.Duration;
import java.util.UUID;

/** Raíz de composición: único lugar que conoce a la vez los casos de uso y sus adaptadores. */
public class Ensamblaje {

    /** PostgreSQL guarda microsegundos: con esta precisión, lo que se devuelve coincide con lo que se almacena. */
    private static final Clock RELOJ = Clock.tick(Clock.systemUTC(), Duration.ofNanos(1_000));

    @Produces
    @Singleton
    RegistrarMovimiento registrarMovimiento(
            RepositorioProductosInventario productos,
            RepositorioMovimientos movimientos,
            RegistroEventosSalientes eventos,
            CacheStock cache,
            Transaccion transaccion) {
        return new RegistrarMovimientoCasoDeUso(
                productos, movimientos, eventos, cache, transaccion, UUID::randomUUID, RELOJ);
    }

    @Produces
    @Singleton
    ProcesarEventoProducto procesarEventoProducto(
            RepositorioProductosInventario productos,
            RepositorioEventosProcesados procesados,
            CacheStock cache,
            Transaccion transaccion) {
        return new ProcesarEventoProductoCasoDeUso(productos, procesados, cache, transaccion);
    }

    @Produces
    @Singleton
    ConsultarStock consultarStock(RepositorioProductosInventario productos, CacheStock cache) {
        return new ConsultarStockConCache(new ConsultarStockCasoDeUso(productos), cache);
    }

    @Produces
    @Singleton
    ConsultarMovimientos consultarMovimientos(
            RepositorioProductosInventario productos, RepositorioMovimientos movimientos) {
        return new ConsultarMovimientosCasoDeUso(productos, movimientos);
    }

    @Produces
    @Singleton
    PublicadorOutbox publicadorOutbox(
            OutboxJdbc outbox, EnviadorEventos enviador, Transaccion transaccion, ConfiguracionOutbox configuracion) {
        return new PublicadorOutbox(outbox, enviador, transaccion, configuracion.tamanoLote());
    }

    @Produces
    @Singleton
    PoliticaReintentos politicaReintentos(ConfiguracionConsumidor c) {
        return new PoliticaReintentos(
                c.intentosMaximos(), c.esperaInicial(), c.esperaMaxima(), d -> Thread.sleep(d.toMillis()));
    }
}
