package com.sistemainventario.productos.infraestructura.salida.tasas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import com.sistemainventario.productos.aplicacion.puerto.salida.DependenciaNoDisponibleException;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Contra un servidor HTTP local real. */
class ClienteTasasHttpTest {

    private static final String CORRECTA = """
            {"result":"success","base_code":"USD","time_last_update_unix":1798588951,
             "rates":{"USD":1,"DOP":60.123456789012345678,"MALA":0}}""";

    private final List<String> rutas = new ArrayList<>();
    private int estado = 200;
    private String cuerpo = CORRECTA;
    private int fallosIniciales;
    private long demoraMs;
    private HttpServer servidor;

    @BeforeEach
    void arrancar() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        servidor.setExecutor(Executors.newCachedThreadPool(r -> {
            var hilo = new Thread(r);
            hilo.setDaemon(true);
            return hilo;
        }));
        servidor.createContext("/", intercambio -> {
            rutas.add(intercambio.getRequestURI().getPath());
            try {
                Thread.sleep(demoraMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            byte[] bytes = cuerpo.getBytes(StandardCharsets.UTF_8);
            intercambio.sendResponseHeaders(rutas.size() <= fallosIniciales ? 503 : estado, bytes.length);
            intercambio.getResponseBody().write(bytes);
            intercambio.close();
        });
        servidor.start();
    }

    @AfterEach
    void detener() {
        servidor.stop(0);
    }

    private ClienteTasasHttp cliente() {
        String url = "http://127.0.0.1:" + servidor.getAddress().getPort() + "/v6/SECRETA/";
        return new ClienteTasasHttp(new ObjectMapper(), url, "USD", Duration.ofMillis(500));
    }

    @Test
    @DisplayName("Lee la tabla sin perder precisión y descarta tasas inutilizables")
    void correcta() {
        var tabla = cliente().obtener();

        assertThat(rutas).containsExactly("/v6/SECRETA/latest/USD");
        assertThat(tabla.tasas().get("DOP").toPlainString()).isEqualTo("60.123456789012345678");
        assertThat(tabla.tasas()).doesNotContainKey("MALA");
        assertThat(tabla.actualizadaEn()).isEqualTo(Instant.ofEpochSecond(1798588951L));
    }

    @Test
    @DisplayName("Admite el formato del endpoint con clave")
    void conClave() {
        cuerpo = CORRECTA.replace("\"rates\"", "\"conversion_rates\"");

        assertThat(cliente().obtener().tasas()).containsKey("DOP");
    }

    @Test
    @DisplayName("Reintenta una vez tras un fallo puntual")
    void reintento() {
        fallosIniciales = 1;

        assertThat(cliente().obtener().tasas()).containsKey("DOP");
        assertThat(rutas).hasSize(2);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "<html>", "{}", "[]", "",
        "{\"result\":\"error\",\"error-type\":\"invalid-key\"}",
        "{\"result\":\"success\",\"base_code\":\"EUR\",\"time_last_update_unix\":1,\"rates\":{\"DOP\":1}}",
        "{\"result\":\"success\",\"base_code\":\"USD\",\"time_last_update_unix\":1,\"rates\":{}}"
    })
    @DisplayName("Una respuesta inesperada se trata como proveedor no disponible")
    void inesperada(String respuesta) {
        cuerpo = respuesta;

        assertThatThrownBy(() -> cliente().obtener()).isInstanceOf(DependenciaNoDisponibleException.class);
    }

    @Test
    @DisplayName("Un error persistente se rinde al segundo intento y no revela la clave de la URL")
    void errorPersistente() {
        estado = 500;

        assertThatThrownBy(() -> cliente().obtener())
                .isInstanceOf(DependenciaNoDisponibleException.class)
                .satisfies(e -> {
                    for (Throwable t = e; t != null; t = t.getCause()) {
                        assertThat(String.valueOf(t.getMessage())).doesNotContain("SECRETA");
                    }
                });
        assertThat(rutas).hasSize(2);
    }

    @Test
    @DisplayName("Un proveedor lento no bloquea más allá del límite")
    void lento() {
        demoraMs = 3_000;
        long inicio = System.nanoTime();

        assertThatThrownBy(() -> cliente().obtener()).isInstanceOf(DependenciaNoDisponibleException.class);
        assertThat(Duration.ofNanos(System.nanoTime() - inicio)).isLessThan(Duration.ofMillis(2_500));
    }
}
