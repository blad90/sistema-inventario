package com.sistemainventario.productos.infraestructura.salida.tasas;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sistemainventario.productos.aplicacion.puerto.salida.DependenciaNoDisponibleException;
import com.sistemainventario.productos.aplicacion.puerto.salida.ProveedorTasas;
import com.sistemainventario.productos.dominio.modelo.TablaTasas;
import com.sistemainventario.productos.infraestructura.salida.cache.AlmacenCache;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Caché de tasas con respaldo. Una tabla se usa sin consultar al proveedor durante su {@code vigencia}; si el
 * proveedor falla, se sigue usando la última conocida hasta {@code antiguedadMaxima}. Tras un fallo se deja de
 * insistir durante {@code pausaTrasFallo}, para que las consultas no esperen el timeout una y otra vez.
 * <p>
 * La copia en memoria permite funcionar sin Redis; Redis la comparte entre instancias y sobrevive a reinicios.
 */
public final class ProveedorTasasConCache implements ProveedorTasas {

    private static final System.Logger LOG = System.getLogger(ProveedorTasasConCache.class.getName());

    private record Entrada(TablaTasas tabla, Instant obtenidaEn) {
    }

    /** Formato en Redis. */
    record Guardada(String base, Map<String, String> tasas, String actualizadaEn, String obtenidaEn) {
    }

    private final ProveedorTasas origen;
    private final AlmacenCache almacen;
    private final ObjectMapper json;
    private final String clave;
    private final Duration vigencia;
    private final Duration antiguedadMaxima;
    private final Duration pausaTrasFallo;
    private final Clock reloj;

    private volatile Entrada enMemoria;
    private Instant noInsistirHasta = Instant.MIN;

    public ProveedorTasasConCache(
            ProveedorTasas origen,
            AlmacenCache almacen,
            ObjectMapper json,
            String base,
            Duration vigencia,
            Duration antiguedadMaxima,
            Duration pausaTrasFallo,
            Clock reloj) {
        this.origen = origen;
        this.almacen = almacen;
        this.json = json;
        this.clave = "tasas:" + base;
        this.vigencia = vigencia;
        this.antiguedadMaxima = antiguedadMaxima;
        this.pausaTrasFallo = pausaTrasFallo;
        this.reloj = reloj;
    }

    @Override
    public TablaTasas obtener() {
        Entrada actual = enMemoria;
        return dentroDe(actual, vigencia) ? actual.tabla() : renovar();
    }

    /** Sincronizado: al vencer la tabla, una sola petición consulta al proveedor y las demás la reutilizan. */
    private synchronized TablaTasas renovar() {
        if (dentroDe(enMemoria, vigencia)) {
            return enMemoria.tabla(); // otro hilo la renovó mientras este esperaba
        }
        leerAlmacen()
                .filter(e -> enMemoria == null || e.obtenidaEn().isAfter(enMemoria.obtenidaEn()))
                .ifPresent(e -> enMemoria = e);
        if (dentroDe(enMemoria, vigencia)) {
            return enMemoria.tabla();
        }
        if (!reloj.instant().isBefore(noInsistirHasta)) {
            try {
                enMemoria = new Entrada(origen.obtener(), reloj.instant());
                guardar(enMemoria);
                return enMemoria.tabla();
            } catch (DependenciaNoDisponibleException e) {
                noInsistirHasta = reloj.instant().plus(pausaTrasFallo);
                LOG.log(System.Logger.Level.WARNING, "No se pudieron renovar las tasas de cambio", e);
            }
        }
        if (dentroDe(enMemoria, antiguedadMaxima)) {
            return enMemoria.tabla();
        }
        throw new DependenciaNoDisponibleException("No hay tasas de cambio disponibles", null);
    }

    private boolean dentroDe(Entrada e, Duration limite) {
        return e != null && reloj.instant().isBefore(e.obtenidaEn().plus(limite));
    }

    private Optional<Entrada> leerAlmacen() {
        try {
            return almacen.leer(clave).map(this::interpretar);
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.WARNING, "Caché de tasas no disponible al leer", e);
            return Optional.empty();
        }
    }

    private Entrada interpretar(String texto) {
        try {
            Guardada g = json.readValue(texto, Guardada.class);
            Map<String, BigDecimal> tasas = new HashMap<>();
            g.tasas().forEach((moneda, tasa) -> tasas.put(moneda, new BigDecimal(tasa)));
            return new Entrada(new TablaTasas(g.base(), tasas, Instant.parse(g.actualizadaEn())),
                    Instant.parse(g.obtenidaEn()));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Entrada de caché ilegible", e);
        }
    }

    private void guardar(Entrada e) {
        try {
            Map<String, String> tasas = new HashMap<>();
            e.tabla().tasas().forEach((moneda, tasa) -> tasas.put(moneda, tasa.toPlainString()));
            almacen.guardar(clave, json.writeValueAsString(new Guardada(e.tabla().base(), tasas,
                    e.tabla().actualizadaEn().toString(), e.obtenidaEn().toString())), antiguedadMaxima);
        } catch (JsonProcessingException | RuntimeException ex) {
            LOG.log(System.Logger.Level.WARNING, "Caché de tasas no disponible al guardar", ex);
        }
    }
}
