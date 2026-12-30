package com.sistemainventario.productos.aplicacion.casodeuso;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sistemainventario.productos.aplicacion.puerto.salida.LectorProductos;
import com.sistemainventario.productos.aplicacion.puerto.salida.RepositorioHistorialPrecios;
import com.sistemainventario.productos.aplicacion.puerto.salida.RepositorioProductos;
import com.sistemainventario.productos.aplicacion.resultado.Pagina;
import com.sistemainventario.productos.dominio.excepcion.ProductoNoEncontradoException;
import com.sistemainventario.productos.dominio.excepcion.ValidacionException;
import com.sistemainventario.productos.dominio.modelo.Dinero;
import com.sistemainventario.productos.dominio.modelo.HistorialPrecio;
import com.sistemainventario.productos.dominio.modelo.Producto;
import com.sistemainventario.productos.dominio.modelo.TablaTasas;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ConsultarProductosCasoDeUsoTest {

    private static final Instant AHORA = Instant.parse("2026-12-30T00:00:00Z");
    private final Producto enDolares = producto("10.00", "USD");
    private final Producto enPesos = producto("605.00", "DOP");
    private String categoriaRecibida;
    private int consultasDeTasas;

    private final ConsultarProductosCasoDeUso consultar = new ConsultarProductosCasoDeUso(
            new LectorProductos() {
                @Override
                public Pagina<Producto> listar(String categoria, int pagina, int tamano) {
                    categoriaRecibida = categoria;
                    return new Pagina<>(List.of(enDolares, enPesos, enDolares), pagina, tamano, 3);
                }

                @Override
                public Optional<Producto> buscarActivo(UUID id) {
                    return Optional.of(enDolares).filter(p -> p.id().equals(id));
                }
            },
            new RepositorioProductos() {
                @Override
                public void crear(Producto p) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public Optional<Producto> buscarActivoParaModificar(UUID id) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public void actualizar(Producto p) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public boolean existe(UUID id) {
                    return id.equals(enDolares.id());
                }
            },
            new RepositorioHistorialPrecios() {
                @Override
                public void guardar(HistorialPrecio h) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public List<HistorialPrecio> listar(UUID id) {
                    return List.of(new HistorialPrecio(UUID.randomUUID(), id, enDolares.precio(), AHORA, "admin"));
                }
            },
            () -> {
                consultasDeTasas++;
                return new TablaTasas("USD", Map.of("DOP", new BigDecimal("60.5")), Instant.EPOCH);
            });

    private static Producto producto(String precio, String moneda) {
        return Producto.nuevo(UUID.randomUUID(), "S", "N", null,
                new Dinero(new BigDecimal(precio), moneda), "C", AHORA);
    }

    @Test
    @DisplayName("Sin moneda devuelve los precios originales y no consulta tasas")
    void sinConversion() {
        var r = consultar.listar(" Audio ", null, 0, 20);

        assertThat(r.elementos().get(1).precio().precio()).isEqualTo(enPesos.precio());
        assertThat(r.elementos().get(1).precio().tasaActualizadaEn()).isNull();
        assertThat(categoriaRecibida).isEqualTo("Audio");
        assertThat(consultasDeTasas).isZero();
    }

    @Test
    @DisplayName("Convierte toda la lista con una sola tabla de tasas y conserva el precio original")
    void conConversion() {
        var r = consultar.listar("", "dop", 0, 20);

        assertThat(r.elementos()).extracting(e -> e.precio().precio().monto().toPlainString())
                .containsExactly("605.00", "605.00", "605.00");
        assertThat(r.elementos().get(0).precio().original()).isEqualTo(enDolares.precio());
        assertThat(r.elementos().get(0).precio().tasaActualizadaEn()).isEqualTo(Instant.EPOCH);
        assertThat(r.elementos().get(1).precio().tasaActualizadaEn()).isNull(); // ya estaba en pesos
        assertThat(consultasDeTasas).isEqualTo(1);
        assertThat(categoriaRecibida).isNull();
    }

    @Test
    @DisplayName("Pedir la misma moneda del producto no necesita tasas")
    void mismaMoneda() {
        consultar.obtener(enDolares.id(), "USD");

        assertThat(consultasDeTasas).isZero();
    }

    @Test
    @DisplayName("El historial de precios también se convierte")
    void historial() {
        var h = consultar.historialPrecios(enDolares.id(), "DOP");

        assertThat(h).hasSize(1);
        assertThat(h.get(0).precio().precio().moneda()).isEqualTo("DOP");
    }

    @Test
    @DisplayName("Un producto desconocido es un 404 en detalle e historial")
    void desconocido() {
        assertThatThrownBy(() -> consultar.obtener(UUID.randomUUID(), null))
                .isInstanceOf(ProductoNoEncontradoException.class);
        assertThatThrownBy(() -> consultar.historialPrecios(UUID.randomUUID(), null))
                .isInstanceOf(ProductoNoEncontradoException.class);
    }

    @ParameterizedTest
    @CsvSource({"USD,-1,20", "USD,0,0", "USD,0,101", "ZZZ,0,20"})
    @DisplayName("Rechaza paginación fuera de rango y monedas inexistentes")
    void parametrosInvalidos(String moneda, int pagina, int tamano) {
        assertThatThrownBy(() -> consultar.listar(null, moneda, pagina, tamano))
                .isInstanceOf(ValidacionException.class);
    }
}
