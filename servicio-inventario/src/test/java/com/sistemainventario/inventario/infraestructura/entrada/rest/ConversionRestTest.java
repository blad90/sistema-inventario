package com.sistemainventario.inventario.infraestructura.entrada.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sistemainventario.inventario.dominio.excepcion.EventoNoAplicableException;
import com.sistemainventario.inventario.dominio.excepcion.ProductoInactivoException;
import com.sistemainventario.inventario.dominio.excepcion.ProductoNoEncontradoException;
import com.sistemainventario.inventario.dominio.excepcion.StockInsuficienteException;
import com.sistemainventario.inventario.dominio.excepcion.ValidacionException;
import com.sistemainventario.inventario.dominio.modelo.TipoMovimiento;
import com.sistemainventario.inventario.infraestructura.entrada.rest.dto.SolicitudMovimiento;
import com.sistemainventario.inventario.infraestructura.entrada.rest.error.Problema;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ConversionRestTest {

    private static final UUID ID = UUID.randomUUID();

    @Test
    @DisplayName("La solicitud se convierte en comando con el usuario del token")
    void aComando() {
        var c = new SolicitudMovimiento("SALIDA", 3L, null).aComando(ID, "admin");

        assertThat(c.tipo()).isEqualTo(TipoMovimiento.SALIDA);
        assertThat(c.cantidad()).isEqualTo(3);
        assertThat(c.usuario()).isEqualTo("admin");
    }

    @Test
    @DisplayName("Los campos ausentes o inválidos son errores de validación")
    void solicitudInvalida() {
        assertThatThrownBy(() -> new SolicitudMovimiento(null, 1L, null).aComando(ID, "a"))
                .isInstanceOf(ValidacionException.class);
        assertThatThrownBy(() -> new SolicitudMovimiento("entrada", 1L, null).aComando(ID, "a"))
                .isInstanceOf(ValidacionException.class).hasMessageContaining("ENTRADA o SALIDA");
        assertThatThrownBy(() -> new SolicitudMovimiento("ENTRADA", null, null).aComando(ID, "a"))
                .isInstanceOf(ValidacionException.class).hasMessageContaining("cantidad");
    }

    @Test
    @DisplayName("Cada excepción de negocio tiene su código HTTP")
    void codigos() {
        assertThat(Problema.de(new ValidacionException("x")).status()).isEqualTo(400);
        assertThat(Problema.de(new ProductoNoEncontradoException(ID)).status()).isEqualTo(404);
        assertThat(Problema.de(new ProductoInactivoException(ID)).status()).isEqualTo(409);
        assertThat(Problema.de(new StockInsuficienteException(ID, 1, 2)).status()).isEqualTo(409);
        assertThat(Problema.de(new EventoNoAplicableException("x")).status()).isEqualTo(422);
    }
}
