package com.sistemainventario.inventario.aplicacion.casodeuso;

import static com.sistemainventario.inventario.aplicacion.doble.Escenario.AHORA;
import static com.sistemainventario.inventario.aplicacion.doble.Escenario.PRODUCTO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sistemainventario.inventario.aplicacion.comando.ComandoRegistrarMovimiento;
import com.sistemainventario.inventario.aplicacion.doble.Escenario;
import com.sistemainventario.inventario.dominio.excepcion.ProductoInactivoException;
import com.sistemainventario.inventario.dominio.excepcion.ProductoNoEncontradoException;
import com.sistemainventario.inventario.dominio.excepcion.StockInsuficienteException;
import com.sistemainventario.inventario.dominio.excepcion.ValidacionException;
import com.sistemainventario.inventario.dominio.modelo.TipoMovimiento;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class RegistrarMovimientoCasoDeUsoTest {

    private final Escenario e = new Escenario();

    private static ComandoRegistrarMovimiento cmd(TipoMovimiento tipo, long cantidad) {
        return new ComandoRegistrarMovimiento(PRODUCTO, tipo, cantidad, "Compra a proveedor", "admin");
    }

    @Test
    @DisplayName("Una entrada suma al stock, guarda el movimiento y registra el evento")
    void entrada() {
        e.sembrar(10);

        var r = e.registrarMovimiento().ejecutar(cmd(TipoMovimiento.ENTRADA, 5));

        assertThat(r.stockAnterior()).isEqualTo(10);
        assertThat(r.stockResultante()).isEqualTo(15);
        assertThat(r.creadoEn()).isEqualTo(AHORA);
        assertThat(e.estado.productos.get(PRODUCTO).stockActual()).isEqualTo(15);

        assertThat(e.estado.movimientos).hasSize(1);
        var m = e.estado.movimientos.get(0);
        assertThat(m.id()).isEqualTo(r.movimientoId());
        assertThat(m.usuario()).isEqualTo("admin");
        assertThat(m.stockResultante()).isEqualTo(15);

        assertThat(e.estado.eventosSalientes).hasSize(1);
        var ev = e.estado.eventosSalientes.get(0);
        assertThat(ev.movimientoId()).isEqualTo(r.movimientoId());
        assertThat(ev.productoId()).isEqualTo(PRODUCTO);
        assertThat(ev.stockAnterior()).isEqualTo(10);
        assertThat(ev.stockResultante()).isEqualTo(15);
        assertThat(ev.eventoId()).isNotEqualTo(r.movimientoId());
    }

    @Test
    @DisplayName("Una salida resta del stock")
    void salida() {
        e.sembrar(10);

        var r = e.registrarMovimiento().ejecutar(cmd(TipoMovimiento.SALIDA, 4));

        assertThat(r.stockAnterior()).isEqualTo(10);
        assertThat(r.stockResultante()).isEqualTo(6);
    }

    @Test
    @DisplayName("Una salida que deja el stock exactamente en cero es válida")
    void salidaHastaCero() {
        e.sembrar(5);

        var r = e.registrarMovimiento().ejecutar(cmd(TipoMovimiento.SALIDA, 5));

        assertThat(r.stockResultante()).isZero();
    }

    @Test
    @DisplayName("Una salida mayor al stock se rechaza sin ningún efecto")
    void salidaInsuficiente() {
        e.sembrar(5);

        assertThatThrownBy(() -> e.registrarMovimiento().ejecutar(cmd(TipoMovimiento.SALIDA, 8)))
                .isInstanceOfSatisfying(StockInsuficienteException.class, ex -> {
                    assertThat(ex.productoId()).isEqualTo(PRODUCTO);
                    assertThat(ex.disponible()).isEqualTo(5);
                    assertThat(ex.solicitado()).isEqualTo(8);
                });

        assertThat(e.estado.productos.get(PRODUCTO).stockActual()).isEqualTo(5);
        assertThat(e.estado.movimientos).isEmpty();
        assertThat(e.estado.eventosSalientes).isEmpty();
        assertThat(e.cache.invalidados).isEmpty();
    }

    @ParameterizedTest
    @EnumSource(TipoMovimiento.class)
    @DisplayName("Un producto desconocido produce ProductoNoEncontrado")
    void productoDesconocido(TipoMovimiento tipo) {
        assertThatThrownBy(() -> e.registrarMovimiento().ejecutar(cmd(tipo, 1)))
                .isInstanceOfSatisfying(ProductoNoEncontradoException.class,
                        ex -> assertThat(ex.productoId()).isEqualTo(PRODUCTO));
    }

    @ParameterizedTest
    @EnumSource(TipoMovimiento.class)
    @DisplayName("Un producto inactivo no admite movimientos de ningún tipo")
    void productoInactivo(TipoMovimiento tipo) {
        e.sembrar(PRODUCTO, 10, false, 2);

        assertThatThrownBy(() -> e.registrarMovimiento().ejecutar(cmd(tipo, 1)))
                .isInstanceOfSatisfying(ProductoInactivoException.class,
                        ex -> assertThat(ex.productoId()).isEqualTo(PRODUCTO));
        assertThat(e.estado.productos.get(PRODUCTO).stockActual()).isEqualTo(10);
        assertThat(e.estado.movimientos).isEmpty();
    }

    @Test
    @DisplayName("Una entrada rechazada sobre un producto activo es una inconsistencia (500), no un error del cliente")
    void entradaRechazadaEsInconsistencia() {
        e.sembrar(10);
        e.productos.rechazarMovimientos = true;

        assertThatThrownBy(() -> e.registrarMovimiento().ejecutar(cmd(TipoMovimiento.ENTRADA, 1)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(e.estado.movimientos).isEmpty();
        assertThat(e.estado.eventosSalientes).isEmpty();
    }

    @Test
    @DisplayName("La caché se invalida después del commit, nunca dentro de la transacción")
    void cacheDespuesDelCommit() {
        e.sembrar(10);

        e.registrarMovimiento().ejecutar(cmd(TipoMovimiento.ENTRADA, 1));

        assertThat(e.cache.invalidados).containsExactly(PRODUCTO);
        assertThat(e.cache.algunaDentroDeTransaccion).isFalse();
    }

    @Test
    @DisplayName("Si la caché falla, el movimiento ya confirmado no se pierde ni se reporta como error")
    void falloDeCacheNoRompeLaOperacion() {
        e.sembrar(10);
        e.cache.fallar = true;

        var r = e.registrarMovimiento().ejecutar(cmd(TipoMovimiento.ENTRADA, 1));

        assertThat(r.stockResultante()).isEqualTo(11);
        assertThat(e.estado.movimientos).hasSize(1);
        assertThat(e.estado.eventosSalientes).hasSize(1);
    }

    @Test
    @DisplayName("Si falla el guardado del movimiento, el stock se revierte y no hay evento ni invalidación")
    void rollbackAtomico() {
        e.sembrar(10);
        e.movimientos.fallarAlGuardar = true;

        assertThatThrownBy(() -> e.registrarMovimiento().ejecutar(cmd(TipoMovimiento.ENTRADA, 5)))
                .isInstanceOf(IllegalStateException.class);

        assertThat(e.estado.productos.get(PRODUCTO).stockActual()).isEqualTo(10);
        assertThat(e.estado.movimientos).isEmpty();
        assertThat(e.estado.eventosSalientes).isEmpty();
        assertThat(e.cache.invalidados).isEmpty();
    }

    @Test
    @DisplayName("Movimientos sucesivos acumulan y el historial guarda el stock resultante de cada uno")
    void secuencia() {
        e.sembrar(0);
        var caso = e.registrarMovimiento();

        caso.ejecutar(cmd(TipoMovimiento.ENTRADA, 50));
        caso.ejecutar(cmd(TipoMovimiento.SALIDA, 20));
        caso.ejecutar(cmd(TipoMovimiento.ENTRADA, 5));

        assertThat(e.estado.productos.get(PRODUCTO).stockActual()).isEqualTo(35);
        assertThat(e.estado.movimientos).extracting(m -> m.stockResultante()).containsExactly(50L, 30L, 35L);
        assertThat(e.estado.eventosSalientes).extracting(ev -> ev.stockAnterior()).containsExactly(0L, 50L, 30L);
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    @DisplayName("El comando rechaza cantidades no positivas")
    void cantidadInvalida(long cantidad) {
        assertThatThrownBy(() -> cmd(TipoMovimiento.ENTRADA, cantidad)).isInstanceOf(ValidacionException.class);
    }

    @Test
    @DisplayName("El comando exige producto, tipo y usuario")
    void comandoIncompleto() {
        assertThatThrownBy(() -> new ComandoRegistrarMovimiento(null, TipoMovimiento.ENTRADA, 1, null, "admin"))
                .isInstanceOf(ValidacionException.class);
        assertThatThrownBy(() -> new ComandoRegistrarMovimiento(UUID.randomUUID(), null, 1, null, "admin"))
                .isInstanceOf(ValidacionException.class);
        assertThatThrownBy(() -> new ComandoRegistrarMovimiento(UUID.randomUUID(), TipoMovimiento.ENTRADA, 1, null, ""))
                .isInstanceOf(ValidacionException.class);
    }
}
