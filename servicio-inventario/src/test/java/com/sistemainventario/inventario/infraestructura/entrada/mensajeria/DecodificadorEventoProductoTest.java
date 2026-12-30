package com.sistemainventario.inventario.infraestructura.entrada.mensajeria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sistemainventario.inventario.dominio.evento.TipoEventoProducto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class DecodificadorEventoProductoTest {

    static final String CREADO = """
            {"eventoId":"6f1c3a52-0b7e-4c5d-9a41-2f8d6e0b9c11","tipo":"ProductoCreado","versionEsquema":1,
             "ocurridoEn":"2026-12-16T14:30:00Z","productoId":"0d9b7c9e-5a43-4a3b-8f2e-1c6d4b7a9e20",
             "versionProducto":0,"datos":{"sku":"TEC-0001","nombre":"Teclado","categoria":"Periféricos"}}""";

    private final DecodificadorEventoProducto decodificador = new DecodificadorEventoProducto(new ObjectMapper());

    @Test
    @DisplayName("Traduce un ProductoCreado del contrato")
    void creado() {
        var e = decodificador.decodificar(CREADO);

        assertThat(e.tipo()).isEqualTo(TipoEventoProducto.CREADO);
        assertThat(e.eventoId()).hasToString("6f1c3a52-0b7e-4c5d-9a41-2f8d6e0b9c11");
        assertThat(e.categoria()).isEqualTo("Periféricos");
        assertThat(e.versionProducto()).isZero();
    }

    @Test
    @DisplayName("ProductoEliminado solo necesita el SKU, y los campos desconocidos se ignoran")
    void eliminadoYCamposNuevos() {
        var e = decodificador.decodificar(CREADO.replace("ProductoCreado", "ProductoEliminado")
                .replace("\"nombre\":\"Teclado\",\"categoria\":\"Periféricos\"", "\"campoNuevo\":true"));

        assertThat(e.tipo()).isEqualTo(TipoEventoProducto.ELIMINADO);
        assertThat(e.nombre()).isNull();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "\"versionEsquema\":1|\"versionEsquema\":2",
        "\"versionProducto\":0|\"versionProducto\":\"0\"",
        "\"versionProducto\":0|\"versionProducto\":1.5",
        "\"versionProducto\":0|\"versionProducto\":-1",
        "ProductoCreado|OtroEvento",
        "6f1c3a52-0b7e-4c5d-9a41-2f8d6e0b9c11|no-es-uuid",
        "\"sku\":\"TEC-0001\"|\"sku\":7",
        "\"nombre\"|\"otro\""
    })
    @DisplayName("Rechaza los mensajes que no cumplen el contrato")
    void contratoIncumplido(String original, String cambio) {
        assertThat(CREADO).contains(original);
        assertThatThrownBy(() -> decodificador.decodificar(CREADO.replace(original, cambio)))
                .isInstanceOf(MensajeInvalidoException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{", "[]", "null", "{}"})
    @DisplayName("Rechaza lo que no es un sobre JSON")
    void noEsSobre(String carga) {
        assertThatThrownBy(() -> decodificador.decodificar(carga)).isInstanceOf(MensajeInvalidoException.class);
    }

    @Test
    @DisplayName("Rechaza un mensaje sin contenido")
    void nulo() {
        assertThatThrownBy(() -> decodificador.decodificar(null)).isInstanceOf(MensajeInvalidoException.class);
    }
}
