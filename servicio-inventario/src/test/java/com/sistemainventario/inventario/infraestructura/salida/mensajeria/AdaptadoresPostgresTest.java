package com.sistemainventario.inventario.infraestructura.salida.mensajeria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sistemainventario.inventario.aplicacion.casodeuso.ConsultarMovimientosCasoDeUso;
import com.sistemainventario.inventario.aplicacion.casodeuso.ProcesarEventoProductoCasoDeUso;
import com.sistemainventario.inventario.aplicacion.casodeuso.RegistrarMovimientoCasoDeUso;
import com.sistemainventario.inventario.aplicacion.comando.ComandoRegistrarMovimiento;
import com.sistemainventario.inventario.aplicacion.comando.EventoProductoRecibido;
import com.sistemainventario.inventario.aplicacion.puerto.salida.DependenciaNoDisponibleException;
import com.sistemainventario.inventario.aplicacion.resultado.ResultadoProcesamiento;
import com.sistemainventario.inventario.dominio.evento.TipoEventoProducto;
import com.sistemainventario.inventario.dominio.excepcion.EventoNoAplicableException;
import com.sistemainventario.inventario.dominio.excepcion.ProductoInactivoException;
import com.sistemainventario.inventario.dominio.excepcion.StockInsuficienteException;
import com.sistemainventario.inventario.dominio.excepcion.ValidacionException;
import com.sistemainventario.inventario.dominio.modelo.TipoMovimiento;
import com.sistemainventario.inventario.infraestructura.apoyo.BaseDeDatosPrueba;
import com.sistemainventario.inventario.infraestructura.salida.persistencia.adaptador.ErrorDePersistenciaException;
import com.sistemainventario.inventario.infraestructura.salida.persistencia.adaptador.Jdbc;
import com.sistemainventario.inventario.infraestructura.salida.persistencia.adaptador.RepositorioEventosProcesadosJdbc;
import com.sistemainventario.inventario.infraestructura.salida.persistencia.adaptador.RepositorioMovimientosJdbc;
import com.sistemainventario.inventario.infraestructura.salida.persistencia.adaptador.RepositorioProductosInventarioJdbc;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/** Casos de uso sobre los adaptadores JDBC y un PostgreSQL real. Requiere PRUEBAS_BD_URL; si falta, se omite. */
@EnabledIfEnvironmentVariable(named = BaseDeDatosPrueba.VARIABLE_URL, matches = ".+")
class AdaptadoresPostgresTest {

    private static final UUID PRODUCTO = UUID.randomUUID();

    private BaseDeDatosPrueba bd;
    private RepositorioProductosInventarioJdbc productos;
    private OutboxJdbc outbox;
    private RegistrarMovimientoCasoDeUso registrar;
    private ProcesarEventoProductoCasoDeUso procesar;
    private ConsultarMovimientosCasoDeUso consultarMovimientos;

    @BeforeEach
    void preparar() {
        bd = new BaseDeDatosPrueba();
        var jdbc = new Jdbc(bd.origen());
        productos = new RepositorioProductosInventarioJdbc(jdbc);
        var movimientos = new RepositorioMovimientosJdbc(jdbc);
        outbox = new OutboxJdbc(jdbc, new SerializadorInventarioAjustado(new ObjectMapper()));
        var reloj = Clock.tick(Clock.systemUTC(), Duration.ofNanos(1_000));
        registrar = new RegistrarMovimientoCasoDeUso(
                productos, movimientos, outbox, id -> { }, bd.transaccion(), UUID::randomUUID, reloj);
        procesar = new ProcesarEventoProductoCasoDeUso(
                productos, new RepositorioEventosProcesadosJdbc(jdbc), id -> { }, bd.transaccion());
        consultarMovimientos = new ConsultarMovimientosCasoDeUso(productos, movimientos);
        procesar.ejecutar(evento(TipoEventoProducto.CREADO, 0, "Teclado"));
    }

    @AfterEach
    void limpiar() {
        bd.close();
    }

    private static EventoProductoRecibido evento(TipoEventoProducto tipo, long version, String nombre) {
        return new EventoProductoRecibido(UUID.randomUUID(), tipo, PRODUCTO, version, "TEC-1", nombre, "Periféricos");
    }

    private void mover(TipoMovimiento tipo, long cantidad) {
        registrar.ejecutar(new ComandoRegistrarMovimiento(PRODUCTO, tipo, cantidad, "motivo \"ñ\"", "admin"));
    }

    private long stock() {
        return productos.buscarPorId(PRODUCTO).orElseThrow().stockActual();
    }

    /** Lanza las tareas a la vez y devuelve la excepción de cada una (o null). */
    private static List<Throwable> aLaVez(List<Callable<?>> tareas) throws Exception {
        var ejecutor = Executors.newFixedThreadPool(tareas.size());
        var salida = new CountDownLatch(1);
        try {
            var futuros = tareas.stream().map(t -> ejecutor.submit(() -> {
                salida.await();
                try {
                    t.call();
                    return (Throwable) null;
                } catch (Exception e) {
                    return e;
                }
            })).toList();
            salida.countDown();
            List<Throwable> errores = new ArrayList<>();
            for (var f : futuros) {
                errores.add(f.get(60, TimeUnit.SECONDS));
            }
            return errores;
        } finally {
            ejecutor.shutdownNow();
        }
    }

    @Test
    @DisplayName("40 salidas simultáneas sobre 25 unidades: exactamente 25 tienen éxito y el stock queda en cero")
    void salidasConcurrentes() throws Exception {
        mover(TipoMovimiento.ENTRADA, 25);

        var errores = aLaVez(Collections.nCopies(40, () -> {
            mover(TipoMovimiento.SALIDA, 1);
            return null;
        }));

        assertThat(errores.stream().filter(e -> e == null).count()).isEqualTo(25);
        assertThat(errores.stream().filter(e -> e instanceof StockInsuficienteException).count()).isEqualTo(15);
        assertThat(stock()).isZero();
        assertThat(bd.contar("SELECT count(*) FROM movimiento_inventario")).isEqualTo(26);
        assertThat(bd.contar("SELECT count(*) FROM evento_saliente")).isEqualTo(26);
        assertThat(bd.contar("SELECT count(DISTINCT stock_resultante) FROM movimiento_inventario WHERE tipo = 'SALIDA'"))
                .isEqualTo(25);
    }

    @Test
    @DisplayName("Movimientos y actualizaciones de catálogo simultáneos no se pisan")
    void sinActualizacionesPerdidas() throws Exception {
        List<Callable<?>> tareas = new ArrayList<>();
        for (int i = 1; i <= 15; i++) {
            long version = i;
            tareas.add(() -> {
                mover(TipoMovimiento.ENTRADA, 1);
                return null;
            });
            tareas.add(() -> procesar.ejecutar(evento(TipoEventoProducto.ACTUALIZADO, version, "v" + version)));
        }

        assertThat(aLaVez(tareas)).containsOnlyNulls();

        assertThat(stock()).isEqualTo(15);
        var p = productos.buscarPorId(PRODUCTO).orElseThrow();
        assertThat(p.versionProducto()).isEqualTo(15);
        assertThat(p.nombre()).isEqualTo("v15");
    }

    @Test
    @DisplayName("El mismo evento entregado 10 veces a la vez se aplica una sola vez")
    void duplicadosConcurrentes() throws Exception {
        var evento = evento(TipoEventoProducto.ACTUALIZADO, 1, "Nuevo");
        List<ResultadoProcesamiento> resultados = Collections.synchronizedList(new ArrayList<>());

        assertThat(aLaVez(Collections.nCopies(10, () -> resultados.add(procesar.ejecutar(evento)))))
                .containsOnlyNulls();

        assertThat(Collections.frequency(resultados, ResultadoProcesamiento.APLICADO)).isEqualTo(1);
        assertThat(Collections.frequency(resultados, ResultadoProcesamiento.DUPLICADO)).isEqualTo(9);
    }

    @Test
    @DisplayName("Un evento que falla no queda registrado como procesado")
    void rollbackDeIdempotencia() {
        long antes = bd.contar("SELECT count(*) FROM evento_procesado");
        var desconocido = new EventoProductoRecibido(
                UUID.randomUUID(), TipoEventoProducto.ELIMINADO, UUID.randomUUID(), 1, "X", null, null);

        assertThatThrownBy(() -> procesar.ejecutar(desconocido)).isInstanceOf(EventoNoAplicableException.class);

        assertThat(bd.contar("SELECT count(*) FROM evento_procesado")).isEqualTo(antes);
    }

    @Test
    @DisplayName("Tras eliminar el producto se conserva el stock y se rechazan movimientos")
    void eliminado() {
        mover(TipoMovimiento.ENTRADA, 4);
        procesar.ejecutar(evento(TipoEventoProducto.ELIMINADO, 1, null));

        assertThatThrownBy(() -> mover(TipoMovimiento.ENTRADA, 1)).isInstanceOf(ProductoInactivoException.class);
        assertThat(stock()).isEqualTo(4);
    }

    @Test
    @DisplayName("El historial se pagina del más reciente al más antiguo y conserva los datos")
    void historial() {
        IntStream.rangeClosed(1, 5).forEach(i -> mover(TipoMovimiento.ENTRADA, i));

        var pagina = consultarMovimientos.ejecutar(PRODUCTO, 1, 2);

        assertThat(pagina.total()).isEqualTo(5);
        assertThat(pagina.elementos()).extracting(m -> m.cantidad()).containsExactly(3L, 2L);
        assertThat(pagina.elementos().get(0).motivo()).isEqualTo("motivo \"ñ\"");
        assertThat(consultarMovimientos.ejecutar(PRODUCTO, Integer.MAX_VALUE, 100).elementos()).isEmpty();
    }

    @Test
    @DisplayName("Superar el máximo de stock es un error de validación, no un 500")
    void desbordamiento() {
        mover(TipoMovimiento.ENTRADA, 1);

        assertThatThrownBy(() -> mover(TipoMovimiento.ENTRADA, Long.MAX_VALUE)).isInstanceOf(ValidacionException.class);
        assertThat(stock()).isEqualTo(1);
    }

    @Test
    @DisplayName("Los errores de base de datos se clasifican en transitorios y permanentes")
    void clasificacionDeErrores() {
        var jdbc = new Jdbc(bd.origen());

        assertThatThrownBy(() -> jdbc.actualizar("INSERT INTO producto_inventario (producto_id) VALUES (?)", PRODUCTO))
                .isInstanceOf(ErrorDePersistenciaException.class);
        assertThatThrownBy(() -> jdbc.consultar("SELECT pg_terminate_backend(pg_backend_pid())", f -> null))
                .isInstanceOf(DependenciaNoDisponibleException.class);
    }

    @Test
    @DisplayName("El Outbox publica en orden, con el contrato correcto y una sola vez")
    void outboxPublica() throws Exception {
        IntStream.rangeClosed(1, 5).forEach(i -> mover(TipoMovimiento.ENTRADA, i));
        List<String> enviados = new ArrayList<>();
        var publicador = new PublicadorOutbox(outbox, (topico, clave, carga) -> {
            assertThat(topico).isEqualTo("inventario.eventos");
            assertThat(clave).isEqualTo(PRODUCTO.toString());
            enviados.add(carga);
        }, bd.transaccion(), 2);

        assertThat(publicador.publicarPendientes()).isEqualTo(5);
        assertThat(publicador.publicarPendientes()).isZero();

        var json = new ObjectMapper();
        for (int i = 0; i < 5; i++) {
            var sobre = json.readTree(enviados.get(i));
            assertThat(sobre.get("tipo").textValue()).isEqualTo("InventarioAjustado");
            assertThat(sobre.get("versionEsquema").intValue()).isEqualTo(1);
            assertThat(sobre.get("datos").get("cantidad").longValue()).isEqualTo(i + 1);
            assertThat(sobre.get("datos").get("motivo").textValue()).isEqualTo("motivo \"ñ\"");
        }
    }

    @Test
    @DisplayName("Si el broker falla a mitad de lote, conserva lo confirmado y reanuda en el mismo evento")
    void outboxReanuda() {
        IntStream.rangeClosed(1, 4).forEach(i -> mover(TipoMovimiento.ENTRADA, i));
        List<String> enviados = new ArrayList<>();
        boolean[] caido = {true};
        var publicador = new PublicadorOutbox(outbox, (topico, clave, carga) -> {
            if (caido[0] && enviados.size() == 2) {
                caido[0] = false; // falla solo este envío: el siguiente funcionaría, y no debe intentarse
                throw new IllegalStateException("Kafka no disponible (simulado)");
            }
            enviados.add(carga);
        }, bd.transaccion(), 100);

        assertThat(publicador.publicarPendientes()).isEqualTo(2);
        assertThat(bd.contar("SELECT count(*) FROM evento_saliente WHERE publicado_en IS NULL")).isEqualTo(2);

        assertThat(publicador.publicarPendientes()).isEqualTo(2);
        assertThat(enviados).hasSize(4);
        for (int i = 0; i < 4; i++) {
            assertThat(enviados.get(i)).contains("\"cantidad\": " + (i + 1));
        }
    }

    @Test
    @DisplayName("Mientras una instancia publica, otra no obtiene el turno")
    void unSoloPublicador() {
        mover(TipoMovimiento.ENTRADA, 1);
        List<Integer> segundaInstancia = Collections.synchronizedList(new ArrayList<>());
        var otra = new PublicadorOutbox(outbox, (t, c, x) -> { }, bd.transaccion(), 10);
        var publicador = new PublicadorOutbox(outbox, (topico, clave, carga) -> {
            var hilo = new Thread(() -> segundaInstancia.add(otra.publicarPendientes()));
            hilo.start();
            try {
                hilo.join();
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
        }, bd.transaccion(), 10);

        assertThat(publicador.publicarPendientes()).isEqualTo(1);
        assertThat(segundaInstancia).containsExactly(0);
    }
}
