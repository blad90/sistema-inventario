package com.sistemainventario.inventario.dominio.modelo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sistemainventario.inventario.dominio.excepcion.ValidacionException;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MovimientoInventarioTest {

    private static MovimientoInventario movimiento(TipoMovimiento tipo, long cantidad, long stockResultante) {
        return new MovimientoInventario(UUID.randomUUID(), UUID.randomUUID(), tipo, cantidad,
                stockResultante, "motivo", "admin", Instant.parse("2026-12-16T12:00:00Z"));
    }

    @Test
    @DisplayName("El stock anterior de una entrada es el resultante menos la cantidad")
    void stockAnteriorEntrada() {
        assertThat(movimiento(TipoMovimiento.ENTRADA, 5, 15).stockAnterior()).isEqualTo(10);
    }

    @Test
    @DisplayName("El stock anterior de una salida es el resultante más la cantidad")
    void stockAnteriorSalida() {
        assertThat(movimiento(TipoMovimiento.SALIDA, 5, 10).stockAnterior()).isEqualTo(15);
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1, -100})
    @DisplayName("La cantidad debe ser positiva")
    void cantidadPositiva(long cantidad) {
        assertThatThrownBy(() -> movimiento(TipoMovimiento.ENTRADA, cantidad, 10))
                .isInstanceOf(ValidacionException.class).hasMessageContaining("cantidad");
    }

    @Test
    @DisplayName("Rechaza un movimiento cuyo stock anterior sería negativo")
    void incoherente() {
        assertThatThrownBy(() -> movimiento(TipoMovimiento.ENTRADA, 10, 5))
                .isInstanceOf(ValidacionException.class).hasMessageContaining("incoherente");
    }

    @Test
    @DisplayName("Exige usuario y limita el motivo")
    void usuarioYMotivo() {
        assertThatThrownBy(() -> new MovimientoInventario(UUID.randomUUID(), UUID.randomUUID(),
                TipoMovimiento.ENTRADA, 1, 1, null, " ", Instant.now()))
                .isInstanceOf(ValidacionException.class).hasMessageContaining("usuario");
        assertThatThrownBy(() -> new MovimientoInventario(UUID.randomUUID(), UUID.randomUUID(),
                TipoMovimiento.ENTRADA, 1, 1, "m".repeat(256), "admin", Instant.now()))
                .isInstanceOf(ValidacionException.class).hasMessageContaining("motivo");
    }

    @Test
    @DisplayName("TipoMovimiento aplica el signo correcto")
    void variacion() {
        assertThat(TipoMovimiento.ENTRADA.variacion(4)).isEqualTo(4);
        assertThat(TipoMovimiento.SALIDA.variacion(4)).isEqualTo(-4);
    }
}
