package com.sistemainventario.productos.infraestructura.salida.tasas;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sistemainventario.productos.aplicacion.puerto.salida.DependenciaNoDisponibleException;
import com.sistemainventario.productos.aplicacion.puerto.salida.ProveedorTasas;
import com.sistemainventario.productos.dominio.modelo.TablaTasas;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * Cliente de exchangerate-api.com. Admite el endpoint abierto ({@code rates}) y el que usa clave
 * ({@code conversion_rates}): solo cambia la URL base. Los mensajes de error no incluyen la URL, que puede
 * contener la clave.
 */
public final class ClienteTasasHttp implements ProveedorTasas {

    private static final int INTENTOS = 2;

    private final HttpClient http;
    private final ObjectMapper json;
    private final URI direccion;
    private final String base;
    private final Duration limite;

    public ClienteTasasHttp(ObjectMapper json, String url, String base, Duration limite) {
        this.http = HttpClient.newBuilder().connectTimeout(limite).build();
        this.json = json.copy().enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);
        this.direccion = URI.create(url.replaceAll("/+$", "") + "/latest/" + base);
        this.base = base;
        this.limite = limite;
    }

    @Override
    public TablaTasas obtener() {
        IOException ultimo = null;
        for (int i = 0; i < INTENTOS; i++) {
            try {
                return pedir();
            } catch (IOException e) {
                ultimo = e;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new DependenciaNoDisponibleException("Consulta de tasas interrumpida", e);
            }
        }
        throw new DependenciaNoDisponibleException("El proveedor de tasas de cambio no respondió", ultimo);
    }

    private TablaTasas pedir() throws IOException, InterruptedException {
        var peticion = HttpRequest.newBuilder(direccion).timeout(limite).header("Accept", "application/json").build();
        var respuesta = http.send(peticion, HttpResponse.BodyHandlers.ofString());
        if (respuesta.statusCode() != 200) {
            throw new IOException("estado HTTP " + respuesta.statusCode());
        }
        return interpretar(respuesta.body());
    }

    private TablaTasas interpretar(String cuerpo) throws IOException {
        JsonNode raiz;
        try {
            raiz = json.readTree(cuerpo);
        } catch (JsonProcessingException e) {
            throw new IOException("respuesta que no es JSON", e);
        }
        JsonNode tasas = raiz.has("rates") ? raiz.path("rates") : raiz.path("conversion_rates");
        if (!"success".equals(raiz.path("result").asText())
                || !base.equals(raiz.path("base_code").asText())
                || !raiz.path("time_last_update_unix").isIntegralNumber()
                || !tasas.isObject() || tasas.isEmpty()) {
            throw new IOException("respuesta inesperada del proveedor");
        }
        Map<String, BigDecimal> tabla = new HashMap<>();
        tasas.fields().forEachRemaining(t -> {
            if (t.getValue().isNumber() && t.getValue().decimalValue().signum() > 0) {
                tabla.put(t.getKey(), t.getValue().decimalValue());
            }
        });
        return new TablaTasas(base, tabla, Instant.ofEpochSecond(raiz.path("time_last_update_unix").longValue()));
    }
}
