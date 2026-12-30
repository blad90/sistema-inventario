package com.sistemainventario.inventario.aplicacion.casodeuso;

import static com.sistemainventario.inventario.aplicacion.doble.Escenario.PRODUCTO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sistemainventario.inventario.aplicacion.comando.ComandoRegistrarMovimiento;
import com.sistemainventario.inventario.aplicacion.doble.Escenario;
import com.sistemainventario.inventario.dominio.excepcion.ProductoNoEncontradoException;
import com.sistemainventario.inventario.dominio.excepcion.ValidacionException;
import com.sistemainventario.inventario.dominio.modelo.TipoMovimiento;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ConsultasCasoDeUsoTest {

    private final Escenario e = new Escenario();

    @Test
    @DisplayName("Consultar el stock devuelve la vista del producto")
    void stock() {
        e.sembrar(42);

        var r = e.consultarStock().ejecutar(PRODUCTO);

        assertThat(r.stockActual()).isEqualTo(42);
        assertThat(r.sku()).isEqualTo("TEC-0001");
        assertThat(r.activo()).isTrue();
    }

    @Test
    @DisplayName("Un producto inactivo sigue siendo consultable")
    void stockDeInactivo() {
        e.sembrar(PRODUCTO, 9, false, 2);

        var r = e.consultarStock().ejecutar(PRODUCTO);

        assertThat(r.activo()).isFalse();
        assertThat(r.stockActual()).isEqualTo(9);
    }

    @Test
    @DisplayName("Consultar el stock de un producto desconocido es un 404")
    void stockDesconocido() {
        assertThatThrownBy(() -> e.consultarStock().ejecutar(UUID.randomUUID()))
                .isInstanceOf(ProductoNoEncontradoException.class);
    }

    @Test
    @DisplayName("Los movimientos se devuelven del más reciente al más antiguo y paginados")
    void movimientosPaginados() {
        e.sembrar(0);
        var registrar = e.registrarMovimiento();
        for (int i = 1; i <= 5; i++) {
            registrar.ejecutar(new ComandoRegistrarMovimiento(PRODUCTO, TipoMovimiento.ENTRADA, i, null, "admin"));
        }

        var primera = e.consultarMovimientos().ejecutar(PRODUCTO, 0, 2);
        var ultima = e.consultarMovimientos().ejecutar(PRODUCTO, 2, 2);

        assertThat(primera.total()).isEqualTo(5);
        assertThat(primera.totalPaginas()).isEqualTo(3);
        assertThat(primera.elementos()).extracting(m -> m.cantidad()).containsExactly(5L, 4L);
        assertThat(ultima.elementos()).extracting(m -> m.cantidad()).containsExactly(1L);
    }

    @Test
    @DisplayName("Un producto sin movimientos devuelve una página vacía, no un error")
    void sinMovimientos() {
        e.sembrar(0);

        var pagina = e.consultarMovimientos().ejecutar(PRODUCTO, 0, 20);

        assertThat(pagina.elementos()).isEmpty();
        assertThat(pagina.total()).isZero();
    }

    @Test
    @DisplayName("Los movimientos de un producto desconocido son un 404")
    void movimientosDeDesconocido() {
        assertThatThrownBy(() -> e.consultarMovimientos().ejecutar(UUID.randomUUID(), 0, 20))
                .isInstanceOf(ProductoNoEncontradoException.class);
    }

    @ParameterizedTest
    @CsvSource({"-1,20", "0,0", "0,-5", "0,101"})
    @DisplayName("Rechaza paginación fuera de rango")
    void paginacionInvalida(int pagina, int tamano) {
        e.sembrar(0);

        assertThatThrownBy(() -> e.consultarMovimientos().ejecutar(PRODUCTO, pagina, tamano))
                .isInstanceOf(ValidacionException.class);
    }

    @Test
    @DisplayName("El tamaño máximo de página (100) es válido")
    void tamanoMaximo() {
        e.sembrar(0);

        assertThat(e.consultarMovimientos().ejecutar(PRODUCTO, 0, 100).tamano()).isEqualTo(100);
    }
}
