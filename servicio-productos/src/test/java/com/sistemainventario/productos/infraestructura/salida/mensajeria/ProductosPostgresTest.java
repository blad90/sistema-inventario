package com.sistemainventario.productos.infraestructura.salida.mensajeria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sistemainventario.productos.aplicacion.casodeuso.GestionarProductosCasoDeUso;
import com.sistemainventario.productos.aplicacion.comando.ComandoActualizarProducto;
import com.sistemainventario.productos.aplicacion.comando.ComandoCrearProducto;
import com.sistemainventario.productos.dominio.excepcion.ProductoNoEncontradoException;
import com.sistemainventario.productos.dominio.excepcion.SkuDuplicadoException;
import com.sistemainventario.productos.dominio.excepcion.ValidacionException;
import com.sistemainventario.productos.dominio.modelo.Dinero;
import com.sistemainventario.productos.dominio.modelo.Producto;
import com.sistemainventario.productos.dominio.modelo.Rol;
import com.sistemainventario.productos.dominio.modelo.Usuario;
import com.sistemainventario.productos.infraestructura.apoyo.BaseDeDatosPrueba;
import com.sistemainventario.productos.infraestructura.salida.persistencia.adaptador.Jdbc;
import com.sistemainventario.productos.infraestructura.salida.persistencia.adaptador.RepositorioHistorialPreciosJdbc;
import com.sistemainventario.productos.infraestructura.salida.persistencia.adaptador.RepositorioProductosJdbc;
import com.sistemainventario.productos.infraestructura.salida.persistencia.adaptador.RepositorioUsuariosJdbc;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/** Escrituras del catálogo sobre los adaptadores JDBC y un PostgreSQL real. Requiere PRUEBAS_BD_URL. */
@EnabledIfEnvironmentVariable(named = BaseDeDatosPrueba.VARIABLE_URL, matches = ".+")
class ProductosPostgresTest {

    private BaseDeDatosPrueba bd;
    private Jdbc jdbc;
    private RepositorioProductosJdbc productos;
    private RepositorioHistorialPreciosJdbc historial;
    private OutboxJdbc outbox;
    private GestionarProductosCasoDeUso gestionar;
    private int invalidaciones;
    private boolean cacheCaida;

    @BeforeEach
    void preparar() {
        bd = new BaseDeDatosPrueba();
        jdbc = new Jdbc(bd.origen());
        productos = new RepositorioProductosJdbc(jdbc);
        historial = new RepositorioHistorialPreciosJdbc(jdbc);
        outbox = new OutboxJdbc(jdbc, new SerializadorEventoProducto(new ObjectMapper()));
        gestionar = new GestionarProductosCasoDeUso(productos, historial, outbox, () -> {
            if (cacheCaida) {
                throw new IllegalStateException("Redis no disponible (simulado)");
            }
            invalidaciones++;
        }, bd.transaccion(), UUID::randomUUID, Clock.tick(Clock.systemUTC(), Duration.ofNanos(1_000)));
    }

    @AfterEach
    void limpiar() {
        bd.close();
    }

    private Producto crear(String sku, String nombre, String categoria) {
        return gestionar.crear(new ComandoCrearProducto(
                sku, nombre, "desc", new Dinero(new BigDecimal("10.50"), "USD"), categoria, "admin"));
    }

    private Producto actualizar(Producto p, String nombre, String precio, String moneda) {
        return gestionar.actualizar(new ComandoActualizarProducto(
                p.id(), nombre, "desc", new BigDecimal(precio), moneda, p.categoria(), "editor"));
    }

    private List<String> publicados() {
        List<String> cargas = new ArrayList<>();
        new PublicadorOutbox(outbox, (topico, clave, carga) -> {
            assertThat(topico).isEqualTo("productos.eventos");
            cargas.add(carga);
        }, bd.transaccion(), 10).publicarPendientes();
        return cargas;
    }

    @Test
    @DisplayName("Crear guarda producto, precio inicial y evento, y lo leído coincide con lo devuelto")
    void crear() {
        var p = crear("TEC-1", "Teclado", "Periféricos");

        assertThat(productos.buscarActivo(p.id())).contains(p);
        assertThat(historial.listar(p.id())).hasSize(1);
        assertThat(publicados()).hasSize(1).allSatisfy(c -> assertThat(c).contains("ProductoCreado"));
        assertThat(invalidaciones).isEqualTo(1);
    }

    @Test
    @DisplayName("Un SKU repetido se rechaza sin dejar rastro, aunque cambien las mayúsculas o esté eliminado")
    void skuDuplicado() {
        gestionar.eliminar(crear("TEC-1", "Teclado", "Periféricos").id());

        assertThatThrownBy(() -> crear("tec-1", "Otro", "Periféricos")).isInstanceOf(SkuDuplicadoException.class);
        assertThat(bd.contar("SELECT count(*) FROM producto")).isEqualTo(1);
        assertThat(bd.contar("SELECT count(*) FROM historial_precio")).isEqualTo(1);
        assertThat(bd.contar("SELECT count(*) FROM evento_saliente")).isEqualTo(2);
    }

    @Test
    @DisplayName("El historial solo crece cuando cambia el precio o la moneda, y registra quién lo cambió")
    void historialDePrecios() {
        var p = crear("TEC-1", "Teclado", "Periféricos");
        actualizar(p, "Teclado 75%", "10.5", null);
        actualizar(p, "Teclado 75%", "12", null);
        actualizar(p, "Teclado 75%", "12", "EUR");

        var h = historial.listar(p.id());
        assertThat(h).extracting(x -> x.precio().monto().toPlainString() + x.precio().moneda())
                .containsExactly("12.00EUR", "12.00USD", "10.50USD");
        assertThat(h.get(0).modificadoPor()).isEqualTo("editor");
        assertThat(h.get(2).modificadoPor()).isEqualTo("admin");
    }

    @Test
    @DisplayName("Actualizar sin cambios no genera versión ni evento")
    void sinCambios() {
        var p = crear("TEC-1", "Teclado", "Periféricos");

        assertThat(actualizar(p, "Teclado", "10.5", null)).isEqualTo(p);
        assertThat(bd.contar("SELECT count(*) FROM evento_saliente")).isEqualTo(1);
    }

    @Test
    @DisplayName("Un producto eliminado desaparece de las consultas, conserva su historial y no se puede modificar")
    void eliminar() {
        var p = crear("TEC-1", "Teclado", "Periféricos");
        gestionar.eliminar(p.id());

        assertThat(productos.buscarActivo(p.id())).isEmpty();
        assertThat(productos.listar(null, 0, 10).total()).isZero();
        assertThat(productos.existe(p.id())).isTrue();
        assertThat(historial.listar(p.id())).hasSize(1);
        assertThatThrownBy(() -> gestionar.eliminar(p.id())).isInstanceOf(ProductoNoEncontradoException.class);
        assertThatThrownBy(() -> actualizar(p, "X", "1", null)).isInstanceOf(ProductoNoEncontradoException.class);
    }

    @Test
    @DisplayName("Un dato inválido al actualizar no cambia nada")
    void invalido() {
        var p = crear("TEC-1", "Teclado", "Periféricos");

        assertThatThrownBy(() -> actualizar(p, " ", "1", null)).isInstanceOf(ValidacionException.class);
        assertThatThrownBy(() -> actualizar(p, "X", "1.999", null)).isInstanceOf(ValidacionException.class);
        assertThat(productos.buscarActivo(p.id())).contains(p);
    }

    @Test
    @DisplayName("El listado filtra por categoría sin distinguir mayúsculas, ordena por nombre y pagina")
    void listar() {
        crear("1", "ratón", "Periféricos");
        crear("2", "Monitor", "Pantallas");
        crear("3", "Alfombrilla", "periféricos");
        crear("4", "Teclado", "Periféricos");

        assertThat(productos.listar("PERIFÉRICOS", 0, 2).elementos()).extracting(Producto::nombre)
                .containsExactly("Alfombrilla", "ratón");
        assertThat(productos.listar("PERIFÉRICOS", 1, 2).elementos()).extracting(Producto::nombre)
                .containsExactly("Teclado");
        assertThat(productos.listar(null, 0, 10).total()).isEqualTo(4);
        assertThat(productos.listar("' OR 1=1 --", 0, 10).total()).isZero();
    }

    @Test
    @DisplayName("20 actualizaciones simultáneas: versiones 1..20 sin huecos y eventos publicados en ese orden")
    void actualizacionesConcurrentes() throws Exception {
        var p = crear("TEC-1", "Teclado", "Periféricos");
        var ejecutor = Executors.newFixedThreadPool(20);
        var salida = new CountDownLatch(1);
        List<Future<?>> futuros = new ArrayList<>();
        for (int i = 1; i <= 20; i++) {
            String precio = String.valueOf(100 + i);
            futuros.add(ejecutor.submit(() -> {
                salida.await();
                return actualizar(p, "Teclado", precio, null);
            }));
        }
        salida.countDown();
        for (var f : futuros) {
            f.get(60, TimeUnit.SECONDS);
        }
        ejecutor.shutdown();

        assertThat(productos.buscarActivo(p.id()).orElseThrow().version()).isEqualTo(20);
        assertThat(historial.listar(p.id())).hasSize(21);
        var json = new ObjectMapper();
        List<Long> versiones = new ArrayList<>();
        for (String carga : publicados()) {
            versiones.add(json.readTree(carga).get("versionProducto").longValue());
        }
        assertThat(versiones).hasSize(21).isSorted().doesNotHaveDuplicates();
    }

    @Test
    @DisplayName("Si la caché falla, el cambio confirmado no se reporta como error")
    void cacheCaida() {
        cacheCaida = true;

        assertThat(productos.buscarActivo(crear("TEC-1", "Teclado", "Periféricos").id())).isPresent();
    }

    @Test
    @DisplayName("Crear un usuario existente no lo modifica")
    void usuarios() {
        var usuarios = new RepositorioUsuariosJdbc(jdbc);
        var admin = new Usuario(UUID.randomUUID(), "admin", "hash", Rol.ADMIN, true);
        usuarios.crearSiNoExiste(admin);
        usuarios.crearSiNoExiste(new Usuario(UUID.randomUUID(), "admin", "otro", Rol.USUARIO, true));

        assertThat(usuarios.buscarPorNombre("admin")).contains(admin);
        assertThat(usuarios.buscarPorNombre("nadie")).isEmpty();
    }
}
