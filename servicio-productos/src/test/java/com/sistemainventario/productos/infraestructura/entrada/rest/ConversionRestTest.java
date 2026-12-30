package com.sistemainventario.productos.infraestructura.entrada.rest;

import static org.assertj.core.api.Assertions.assertThat;

import com.sistemainventario.productos.aplicacion.resultado.HistorialConsultado;
import com.sistemainventario.productos.aplicacion.resultado.Pagina;
import com.sistemainventario.productos.aplicacion.resultado.PrecioConsultado;
import com.sistemainventario.productos.aplicacion.resultado.ProductoConsultado;
import com.sistemainventario.productos.dominio.excepcion.CredencialesInvalidasException;
import com.sistemainventario.productos.dominio.excepcion.ProductoNoEncontradoException;
import com.sistemainventario.productos.dominio.excepcion.SkuDuplicadoException;
import com.sistemainventario.productos.dominio.excepcion.ValidacionException;
import com.sistemainventario.productos.dominio.modelo.Dinero;
import com.sistemainventario.productos.dominio.modelo.HistorialPrecio;
import com.sistemainventario.productos.dominio.modelo.Producto;
import com.sistemainventario.productos.infraestructura.entrada.rest.dto.RespuestaHistorialPrecio;
import com.sistemainventario.productos.infraestructura.entrada.rest.dto.RespuestaProducto;
import com.sistemainventario.productos.infraestructura.entrada.rest.dto.RespuestaProductos;
import com.sistemainventario.productos.infraestructura.entrada.rest.dto.SolicitudCrearProducto;
import com.sistemainventario.productos.infraestructura.entrada.rest.dto.SolicitudSesion;
import com.sistemainventario.productos.infraestructura.entrada.rest.error.Problema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ConversionRestTest {

    private static final Dinero DOLARES = new Dinero(new BigDecimal("10"), "USD");
    private static final PrecioConsultado EN_PESOS =
            new PrecioConsultado(new Dinero(new BigDecimal("605"), "DOP"), DOLARES, Instant.EPOCH);
    private static final Producto PRODUCTO =
            Producto.nuevo(UUID.randomUUID(), "S", "N", null, DOLARES, "C", Instant.EPOCH);

    @Test
    @DisplayName("Al crear sin moneda se usa la moneda base")
    void monedaPorDefecto() {
        var sin = new SolicitudCrearProducto("S", "N", null, BigDecimal.TEN, null, "C").aComando("USD", "admin");
        var con = new SolicitudCrearProducto("S", "N", null, BigDecimal.TEN, "DOP", "C").aComando("USD", "admin");

        assertThat(sin.precio().moneda()).isEqualTo("USD");
        assertThat(con.precio().moneda()).isEqualTo("DOP");
        assertThat(sin.usuario()).isEqualTo("admin");
    }

    @Test
    @DisplayName("La respuesta explica la conversión solo si la hubo")
    void conversion() {
        assertThat(RespuestaProducto.de(PRODUCTO).conversion()).isNull();

        var r = RespuestaProductos.de(new Pagina<>(List.of(new ProductoConsultado(PRODUCTO, EN_PESOS)), 0, 20, 1));
        assertThat(r.elementos().get(0).moneda()).isEqualTo("DOP");
        assertThat(r.elementos().get(0).conversion().precioOriginal()).isEqualByComparingTo("10");

        var h = new HistorialPrecio(UUID.randomUUID(), PRODUCTO.id(), DOLARES, Instant.EPOCH, "admin");
        assertThat(RespuestaHistorialPrecio.de(new HistorialConsultado(h, EN_PESOS)).precio())
                .isEqualByComparingTo("605");
    }

    @Test
    @DisplayName("Cada excepción de negocio tiene su código HTTP")
    void codigos() {
        assertThat(Problema.de(new ValidacionException("x")).status()).isEqualTo(400);
        assertThat(Problema.de(new CredencialesInvalidasException()).status()).isEqualTo(401);
        assertThat(Problema.de(new ProductoNoEncontradoException(UUID.randomUUID())).status()).isEqualTo(404);
        assertThat(Problema.de(new SkuDuplicadoException("S")).status()).isEqualTo(409);
    }

    @Test
    @DisplayName("La clave no aparece en el toString de la solicitud de sesión")
    void sinClave() {
        assertThat(new SolicitudSesion("admin", "secreta").toString()).doesNotContain("secreta");
    }
}
