package com.sistemainventario.productos.infraestructura.salida.cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sistemainventario.productos.aplicacion.resultado.Pagina;
import com.sistemainventario.productos.dominio.modelo.Dinero;
import com.sistemainventario.productos.dominio.modelo.Producto;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Formato de los productos en caché. Montos y fechas van como texto para no perder precisión. */
final class SerializadorProductos {

    record Fila(String id, String sku, String nombre, String descripcion, String precio, String moneda,
            String categoria, boolean activo, long version, String creadoEn, String actualizadoEn) {

        static Fila de(Producto p) {
            return new Fila(p.id().toString(), p.sku(), p.nombre(), p.descripcion(),
                    p.precio().monto().toPlainString(), p.precio().moneda(), p.categoria(), p.activo(), p.version(),
                    p.creadoEn().toString(), p.actualizadoEn().toString());
        }

        Producto aProducto() {
            return new Producto(UUID.fromString(id), sku, nombre, descripcion,
                    new Dinero(new BigDecimal(precio), moneda), categoria, activo, version,
                    Instant.parse(creadoEn), Instant.parse(actualizadoEn));
        }
    }

    record Hoja(List<Fila> elementos, int pagina, int tamano, long total) {
    }

    private final ObjectMapper json;

    SerializadorProductos(ObjectMapper json) {
        this.json = json;
    }

    String escribirPagina(Pagina<Producto> p) {
        return texto(new Hoja(p.elementos().stream().map(Fila::de).toList(), p.pagina(), p.tamano(), p.total()));
    }

    Pagina<Producto> leerPagina(String texto) {
        Hoja h = leer(texto, Hoja.class);
        return new Pagina<>(h.elementos().stream().map(Fila::aProducto).toList(), h.pagina(), h.tamano(), h.total());
    }

    String escribirProducto(Producto p) {
        return texto(Fila.de(p));
    }

    Producto leerProducto(String texto) {
        return leer(texto, Fila.class).aProducto();
    }

    private String texto(Object valor) {
        try {
            return json.writeValueAsString(valor);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("No se pudo serializar para la caché", e);
        }
    }

    private <T> T leer(String texto, Class<T> tipo) {
        try {
            return json.readValue(texto, tipo);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Entrada de caché ilegible", e);
        }
    }
}
