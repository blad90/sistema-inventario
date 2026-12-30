package com.sistemainventario.inventario.infraestructura.entrada.mensajeria;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sistemainventario.inventario.aplicacion.puerto.entrada.ProcesarEventoProducto;
import com.sistemainventario.inventario.aplicacion.puerto.salida.DependenciaNoDisponibleException;
import com.sistemainventario.inventario.aplicacion.resultado.ResultadoProcesamiento;
import com.sistemainventario.inventario.dominio.excepcion.EventoNoAplicableException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.eclipse.microprofile.reactive.messaging.Message;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ConsumidorEventosProductoTest {

    private final List<Duration> esperas = new ArrayList<>();
    private int llamadas;
    private int acks;
    private int nacks;

    private void consumir(String carga, ProcesarEventoProducto caso, PoliticaReintentos.Pausa pausa) {
        var politica = new PoliticaReintentos(5, Duration.ofSeconds(1), Duration.ofSeconds(5), pausa);
        var consumidor = new ConsumidorEventosProducto(
                new DecodificadorEventoProducto(new ObjectMapper()),
                evento -> {
                    llamadas++;
                    return caso.ejecutar(evento);
                },
                politica);
        consumidor.consumir(Message.of(carga,
                () -> {
                    acks++;
                    return CompletableFuture.completedFuture(null);
                },
                causa -> {
                    nacks++;
                    return CompletableFuture.completedFuture(null);
                }));
    }

    private void consumir(String carga, ProcesarEventoProducto caso) {
        consumir(carga, caso, esperas::add);
    }

    @Test
    @DisplayName("Un evento procesado se confirma, también si era duplicado")
    void ack() {
        consumir(DecodificadorEventoProductoTest.CREADO, e -> ResultadoProcesamiento.DUPLICADO);

        assertThat(acks).isEqualTo(1);
        assertThat(nacks).isZero();
    }

    @Test
    @DisplayName("Un mensaje inválido va a la DLQ sin reintentos")
    void invalido() {
        consumir("{", e -> ResultadoProcesamiento.APLICADO);

        assertThat(nacks).isEqualTo(1);
        assertThat(llamadas).isZero();
        assertThat(esperas).isEmpty();
    }

    @Test
    @DisplayName("Un evento no aplicable se reintenta 5 veces y luego va a la DLQ")
    void noAplicable() {
        consumir(DecodificadorEventoProductoTest.CREADO, e -> {
            throw new EventoNoAplicableException("aún no");
        });

        assertThat(llamadas).isEqualTo(5);
        assertThat(nacks).isEqualTo(1);
        assertThat(esperas).extracting(Duration::toSeconds).containsExactly(1L, 2L, 4L, 5L);
    }

    @Test
    @DisplayName("Con la base de datos caída reintenta más allá del límite y nunca va a la DLQ")
    void dependenciaCaida() {
        consumir(DecodificadorEventoProductoTest.CREADO, e -> {
            if (llamadas <= 20) {
                throw new DependenciaNoDisponibleException("caída", null);
            }
            return ResultadoProcesamiento.APLICADO;
        });

        assertThat(llamadas).isEqualTo(21);
        assertThat(acks).isEqualTo(1);
        assertThat(nacks).isZero();
    }

    @Test
    @DisplayName("Si el servicio se detiene durante una espera, no confirma ni descarta el mensaje")
    void apagado() {
        consumir(DecodificadorEventoProductoTest.CREADO,
                e -> {
                    throw new DependenciaNoDisponibleException("caída", null);
                },
                d -> {
                    throw new InterruptedException();
                });

        assertThat(Thread.interrupted()).isTrue(); // conserva la marca (y aquí la limpia)
        assertThat(acks).isZero();
        assertThat(nacks).isZero();
    }
}
