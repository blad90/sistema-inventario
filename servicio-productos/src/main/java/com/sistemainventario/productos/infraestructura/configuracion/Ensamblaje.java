package com.sistemainventario.productos.infraestructura.configuracion;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sistemainventario.productos.aplicacion.casodeuso.ConsultarProductosCasoDeUso;
import com.sistemainventario.productos.aplicacion.casodeuso.GestionarProductosCasoDeUso;
import com.sistemainventario.productos.aplicacion.casodeuso.IniciarSesionCasoDeUso;
import com.sistemainventario.productos.aplicacion.casodeuso.SembrarUsuariosCasoDeUso;
import com.sistemainventario.productos.aplicacion.puerto.entrada.ConsultarProductos;
import com.sistemainventario.productos.aplicacion.puerto.entrada.GestionarProductos;
import com.sistemainventario.productos.aplicacion.puerto.entrada.IniciarSesion;
import com.sistemainventario.productos.aplicacion.puerto.entrada.SembrarUsuarios;
import com.sistemainventario.productos.aplicacion.puerto.salida.CifradorClaves;
import com.sistemainventario.productos.aplicacion.puerto.salida.EmisorTokens;
import com.sistemainventario.productos.aplicacion.puerto.salida.ProveedorTasas;
import com.sistemainventario.productos.aplicacion.puerto.salida.RegistroEventosSalientes;
import com.sistemainventario.productos.aplicacion.puerto.salida.RepositorioHistorialPrecios;
import com.sistemainventario.productos.aplicacion.puerto.salida.RepositorioUsuarios;
import com.sistemainventario.productos.aplicacion.puerto.salida.Transaccion;
import com.sistemainventario.productos.dominio.modelo.Dinero;
import com.sistemainventario.productos.infraestructura.salida.cache.AlmacenCache;
import com.sistemainventario.productos.infraestructura.salida.cache.LectorProductosConCache;
import com.sistemainventario.productos.infraestructura.salida.mensajeria.EnviadorEventos;
import com.sistemainventario.productos.infraestructura.salida.mensajeria.OutboxJdbc;
import com.sistemainventario.productos.infraestructura.salida.mensajeria.PublicadorOutbox;
import com.sistemainventario.productos.infraestructura.salida.persistencia.adaptador.Jdbc;
import com.sistemainventario.productos.infraestructura.salida.persistencia.adaptador.RepositorioProductosJdbc;
import com.sistemainventario.productos.infraestructura.salida.tasas.ClienteTasasHttp;
import com.sistemainventario.productos.infraestructura.salida.tasas.ProveedorTasasConCache;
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
    LectorProductosConCache lectorProductos(
            Jdbc jdbc, AlmacenCache almacen, ObjectMapper json, ConfiguracionCache configuracion) {
        return new LectorProductosConCache(
                new RepositorioProductosJdbc(jdbc), almacen, json, configuracion.ttlProductos());
    }

    @Produces
    @Singleton
    GestionarProductos gestionarProductos(
            Jdbc jdbc,
            RepositorioHistorialPrecios historial,
            RegistroEventosSalientes eventos,
            LectorProductosConCache cache,
            Transaccion transaccion) {
        return new GestionarProductosCasoDeUso(
                new RepositorioProductosJdbc(jdbc), historial, eventos, cache, transaccion, UUID::randomUUID, RELOJ);
    }

    @Produces
    @Singleton
    ConsultarProductos consultarProductos(
            LectorProductosConCache lector, Jdbc jdbc, RepositorioHistorialPrecios historial, ProveedorTasas tasas) {
        return new ConsultarProductosCasoDeUso(lector, new RepositorioProductosJdbc(jdbc), historial, tasas);
    }

    @Produces
    @Singleton
    ProveedorTasas proveedorTasas(AlmacenCache almacen, ObjectMapper json, ConfiguracionTasas c) {
        String base = Dinero.monedaValida(c.monedaBase());
        return new ProveedorTasasConCache(
                new ClienteTasasHttp(json, c.url(), base, c.timeout()),
                almacen, json, base, c.vigencia(), c.antiguedadMaxima(), c.pausaTrasFallo(), RELOJ);
    }

    @Produces
    @Singleton
    IniciarSesion iniciarSesion(RepositorioUsuarios usuarios, CifradorClaves cifrador, EmisorTokens emisor) {
        return new IniciarSesionCasoDeUso(usuarios, cifrador, emisor);
    }

    @Produces
    @Singleton
    SembrarUsuarios sembrarUsuarios(RepositorioUsuarios usuarios, CifradorClaves cifrador) {
        return new SembrarUsuariosCasoDeUso(usuarios, cifrador, UUID::randomUUID);
    }

    @Produces
    @Singleton
    PublicadorOutbox publicadorOutbox(
            OutboxJdbc outbox, EnviadorEventos enviador, Transaccion transaccion, ConfiguracionOutbox configuracion) {
        return new PublicadorOutbox(outbox, enviador, transaccion, configuracion.tamanoLote());
    }
}
