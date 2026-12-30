package com.sistemainventario.productos.infraestructura.salida.cache;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sistemainventario.productos.aplicacion.puerto.salida.LectorProductos;
import com.sistemainventario.productos.aplicacion.resultado.Pagina;
import com.sistemainventario.productos.dominio.modelo.Dinero;
import com.sistemainventario.productos.dominio.modelo.Producto;
import com.sistemainventario.productos.infraestructura.apoyo.AlmacenCacheEnMemoria;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LectorProductosConCacheTest {

    private Producto producto = Producto.nuevo(UUID.randomUUID(), "S", "Audífonos \"ñ\"", null,
            new Dinero(new BigDecimal("10.50"), "USD"), "Audio", Instant.parse("2026-12-30T01:02:03.123456Z"));
    private int consultas;
    private Runnable duranteLaConsulta = () -> { };

    private final AlmacenCacheEnMemoria almacen = new AlmacenCacheEnMemoria();
    private final LectorProductosConCache lector = new LectorProductosConCache(new LectorProductos() {
        @Override
        public Pagina<Producto> listar(String categoria, int pagina, int tamano) {
            consultas++;
            var leido = new Pagina<>(List.of(producto), pagina, tamano, 1);
            duranteLaConsulta.run();
            return leido;
        }

        @Override
        public Optional<Producto> buscarActivo(UUID id) {
            consultas++;
            return Optional.of(producto).filter(p -> p.id().equals(id));
        }
    }, almacen, new ObjectMapper(), Duration.ofMinutes(5));

    @Test
    @DisplayName("La segunda consulta sale de la caché e intacta")
    void acierto() {
        lector.listar(null, 0, 20);
        assertThat(lector.listar(null, 0, 20).elementos()).containsExactly(producto);
        lector.buscarActivo(producto.id());
        assertThat(lector.buscarActivo(producto.id())).contains(producto);

        assertThat(consultas).isEqualTo(2);
    }

    @Test
    @DisplayName("Categoría, página y tamaño distinguen entradas; las mayúsculas no")
    void claves() {
        lector.listar(null, 0, 20);
        lector.listar("Audio", 0, 20);
        lector.listar("Audio", 1, 20);
        lector.listar("Audio", 0, 21);
        lector.listar("todas", 0, 20);
        assertThat(consultas).isEqualTo(5);

        lector.listar("AUDIO", 0, 20);
        assertThat(consultas).isEqualTo(5);
    }

    @Test
    @DisplayName("Invalidar descarta listas y detalle de una vez")
    void invalidar() {
        lector.listar(null, 0, 20);
        lector.buscarActivo(producto.id());
        lector.invalidar();
        lector.listar(null, 0, 20);
        lector.buscarActivo(producto.id());

        assertThat(consultas).isEqualTo(4);
    }

    @Test
    @DisplayName("Una lectura que se cruza con una escritura no deja el valor viejo en caché")
    void lecturaCruzada() {
        lector.listar(null, 0, 20);
        lector.invalidar();
        var viejo = producto;
        duranteLaConsulta = () -> { // el producto cambia y se invalida mientras esta lectura sigue en curso
            producto = viejo.actualizar("Nuevo", null, viejo.precio(), "Audio", viejo.creadoEn());
            lector.invalidar();
        };
        assertThat(lector.listar(null, 0, 20).elementos()).containsExactly(viejo);
        duranteLaConsulta = () -> { };

        assertThat(lector.listar(null, 0, 20).elementos()).containsExactly(producto);
    }

    @Test
    @DisplayName("Un producto inexistente no se guarda")
    void inexistente() {
        var otro = UUID.randomUUID();
        lector.buscarActivo(otro);
        lector.buscarActivo(otro);

        assertThat(consultas).isEqualTo(2);
    }

    @Test
    @DisplayName("Con Redis caído o una entrada ilegible responde desde el origen")
    void degradacion() {
        lector.listar(null, 0, 20);
        almacen.datos.replaceAll((k, v) -> k.contains("lista") ? "{basura" : v);
        assertThat(lector.listar(null, 0, 20).elementos()).containsExactly(producto);

        almacen.caido = true;
        assertThat(lector.listar(null, 0, 20).elementos()).containsExactly(producto);
    }
}
