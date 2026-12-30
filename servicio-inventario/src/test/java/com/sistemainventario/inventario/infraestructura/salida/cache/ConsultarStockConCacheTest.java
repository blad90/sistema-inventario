package com.sistemainventario.inventario.infraestructura.salida.cache;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sistemainventario.inventario.aplicacion.resultado.ResultadoStock;
import com.sistemainventario.inventario.dominio.excepcion.ProductoNoEncontradoException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ConsultarStockConCacheTest {

    private static final UUID ID = UUID.randomUUID();

    private static final class CacheEnMemoria implements CacheStock {
        private final Map<UUID, ResultadoStock> datos = new HashMap<>();
        private boolean caida;

        private void comprobar() {
            if (caida) {
                throw new IllegalStateException("Redis no disponible (simulado)");
            }
        }

        @Override
        public Optional<ResultadoStock> leer(UUID id) {
            comprobar();
            return Optional.ofNullable(datos.get(id));
        }

        @Override
        public void guardar(ResultadoStock s) {
            comprobar();
            datos.put(s.productoId(), s);
        }

        @Override
        public void invalidar(UUID id) {
            comprobar();
            datos.remove(id);
        }
    }

    private final CacheEnMemoria cache = new CacheEnMemoria();
    private int consultas;
    private final ConsultarStockConCache consulta = new ConsultarStockConCache(id -> {
        consultas++;
        if (!id.equals(ID)) {
            throw new ProductoNoEncontradoException(id);
        }
        return new ResultadoStock(id, "S", "N", true, 7);
    }, cache);

    @Test
    @DisplayName("La segunda consulta sale de la caché; tras invalidar vuelve al origen")
    void acierto() {
        consulta.ejecutar(ID);
        assertThat(consulta.ejecutar(ID).stockActual()).isEqualTo(7);
        assertThat(consultas).isEqualTo(1);

        cache.invalidar(ID);
        consulta.ejecutar(ID);
        assertThat(consultas).isEqualTo(2);
    }

    @Test
    @DisplayName("Con Redis caído la consulta responde desde el origen")
    void cacheCaida() {
        cache.caida = true;

        assertThat(consulta.ejecutar(ID).stockActual()).isEqualTo(7);
    }

    @Test
    @DisplayName("Un producto inexistente no se guarda en caché")
    void inexistente() {
        assertThatThrownBy(() -> consulta.ejecutar(UUID.randomUUID()))
                .isInstanceOf(ProductoNoEncontradoException.class);
        assertThat(cache.datos).isEmpty();
    }
}
