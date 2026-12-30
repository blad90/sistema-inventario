package com.sistemainventario.productos.infraestructura.salida.tasas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sistemainventario.productos.aplicacion.puerto.salida.DependenciaNoDisponibleException;
import com.sistemainventario.productos.dominio.modelo.TablaTasas;
import com.sistemainventario.productos.infraestructura.apoyo.AlmacenCacheEnMemoria;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ProveedorTasasConCacheTest {

    private static final class RelojManual extends Clock {
        private Instant ahora = Instant.parse("2026-12-30T00:00:00Z");

        void avanzar(Duration d) {
            ahora = ahora.plus(d);
        }

        @Override
        public Instant instant() {
            return ahora;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zona) {
            return this;
        }
    }

    private final RelojManual reloj = new RelojManual();
    private final AlmacenCacheEnMemoria almacen = new AlmacenCacheEnMemoria();
    private final AtomicInteger consultas = new AtomicInteger();
    private volatile boolean caido;
    private final ProveedorTasasConCache proveedor = nuevaInstancia();

    private ProveedorTasasConCache nuevaInstancia() {
        return new ProveedorTasasConCache(() -> {
            int n = consultas.incrementAndGet();
            if (caido) {
                throw new DependenciaNoDisponibleException("caído (simulado)", null);
            }
            return new TablaTasas("USD", Map.of("DOP", BigDecimal.valueOf(60 + n)), reloj.instant());
        }, almacen, new ObjectMapper(), "USD",
                Duration.ofHours(6), Duration.ofDays(7), Duration.ofMinutes(1), reloj);
    }

    private int pesos(ProveedorTasasConCache p) {
        return p.obtener().tasas().get("DOP").intValue();
    }

    @Test
    @DisplayName("Durante la vigencia no vuelve a consultar; al vencer, renueva")
    void vigencia() {
        assertThat(pesos(proveedor)).isEqualTo(61);
        reloj.avanzar(Duration.ofHours(5));
        assertThat(pesos(proveedor)).isEqualTo(61);
        reloj.avanzar(Duration.ofHours(1));
        assertThat(pesos(proveedor)).isEqualTo(62);
    }

    @Test
    @DisplayName("Otra instancia aprovecha la tabla guardada en Redis")
    void compartida() {
        var esperada = proveedor.obtener();

        assertThat(nuevaInstancia().obtener()).isEqualTo(esperada);
        assertThat(consultas).hasValue(1);
    }

    @Test
    @DisplayName("Con el proveedor caído usa la última tabla, sin insistir en cada consulta")
    void respaldo() {
        proveedor.obtener();
        reloj.avanzar(Duration.ofHours(7));
        caido = true;

        for (int i = 0; i < 10; i++) {
            assertThat(pesos(proveedor)).isEqualTo(61);
        }
        assertThat(consultas).hasValue(2);

        caido = false;
        reloj.avanzar(Duration.ofMinutes(1));
        assertThat(pesos(proveedor)).isEqualTo(63);
    }

    @Test
    @DisplayName("No usa tasas más viejas que la antigüedad máxima")
    void demasiadoVieja() {
        proveedor.obtener();
        reloj.avanzar(Duration.ofDays(7));
        caido = true;

        assertThatThrownBy(proveedor::obtener).isInstanceOf(DependenciaNoDisponibleException.class);
    }

    @Test
    @DisplayName("Sin tabla previa y con el proveedor caído, informa que no hay tasas")
    void sinNada() {
        caido = true;

        assertThatThrownBy(proveedor::obtener).isInstanceOf(DependenciaNoDisponibleException.class);
        assertThatThrownBy(proveedor::obtener).isInstanceOf(DependenciaNoDisponibleException.class);
        assertThat(consultas).hasValue(1);
    }

    @Test
    @DisplayName("Funciona sin Redis y con una entrada ilegible")
    void sinRedis() {
        almacen.datos.put("tasas:USD", "{basura");
        assertThat(pesos(proveedor)).isEqualTo(61);

        almacen.caido = true;
        assertThat(pesos(nuevaInstancia())).isEqualTo(62);
    }

    @Test
    @DisplayName("Muchas consultas simultáneas producen una sola petición al proveedor")
    void unaSolaPeticion() throws Exception {
        var ejecutor = Executors.newFixedThreadPool(20);
        var salida = new CountDownLatch(1);
        for (int i = 0; i < 20; i++) {
            ejecutor.submit(() -> {
                salida.await();
                return proveedor.obtener();
            });
        }
        salida.countDown();
        ejecutor.shutdown();

        assertThat(ejecutor.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        assertThat(consultas).hasValue(1);
    }
}
