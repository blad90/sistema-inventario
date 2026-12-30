package com.sistemainventario.productos.dominio.modelo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sistemainventario.productos.dominio.excepcion.ValidacionException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class DineroYTasasTest {

    private static final TablaTasas TABLA = new TablaTasas("USD",
            Map.of("DOP", new BigDecimal("60.5"), "EUR", new BigDecimal("0.9"), "JPY", new BigDecimal("150")),
            Instant.EPOCH);

    static Dinero dinero(String monto, String moneda) {
        return new Dinero(new BigDecimal(monto), moneda);
    }

    @Test
    @DisplayName("Montos iguales son iguales aunque se escriban con distinta escala")
    void igualdad() {
        assertThat(dinero("10.5", "USD")).isEqualTo(dinero("10.5000", "USD"));
        assertThat(dinero("10", "JPY").monto()).isEqualTo(new BigDecimal("10"));
    }

    @ParameterizedTest
    @CsvSource({"-1,USD", "1.234,USD", "1.5,JPY", "1e15,USD", "1e999999999,USD", "1e-999999999,USD"})
    @DisplayName("Rechaza montos negativos, con decimales de más o fuera de rango")
    void montoInvalido(String monto, String moneda) {
        assertThatThrownBy(() -> dinero(monto, moneda))
                .isInstanceOf(ValidacionException.class).hasMessageContaining("precio");
    }

    @ParameterizedTest
    @ValueSource(strings = {"ZZZ", "usd", "", "XAU", "US"})
    @DisplayName("Rechaza monedas que no son ISO 4217 o que no se usan para precios")
    void monedaInvalida(String moneda) {
        assertThatThrownBy(() -> dinero("1", moneda))
                .isInstanceOf(ValidacionException.class).hasMessageContaining("moneda");
    }

    @ParameterizedTest
    @CsvSource({
        "10.00,USD,DOP,605.00",     // desde la base
        "605.00,DOP,USD,10.00",     // hacia la base
        "9.00,EUR,DOP,605.00",      // cruzada, sin pasar por un redondeo intermedio
        "1.00,DOP,JPY,2",           // 2.479... sin decimales
        "0.01,USD,EUR,0.01",        // 0.009 redondea hacia arriba
        "0.05,EUR,USD,0.06"         // 0.0555...
    })
    @DisplayName("Convierte entre cualquier par y redondea a los decimales del destino")
    void conversion(String monto, String origen, String destino, String esperado) {
        assertThat(TABLA.convertir(dinero(monto, origen), destino)).isEqualTo(dinero(esperado, destino));
    }

    @Test
    @DisplayName("Una moneda válida sin tasa publicada es un error del cliente")
    void sinTasa() {
        assertThatThrownBy(() -> TABLA.convertir(dinero("1", "USD"), "CHF"))
                .isInstanceOf(ValidacionException.class).hasMessageContaining("CHF");
    }
}
