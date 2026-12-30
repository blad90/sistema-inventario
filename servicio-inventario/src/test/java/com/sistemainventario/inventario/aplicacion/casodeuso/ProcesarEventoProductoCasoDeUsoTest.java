package com.sistemainventario.inventario.aplicacion.casodeuso;

import static com.sistemainventario.inventario.aplicacion.doble.Escenario.PRODUCTO;
import static com.sistemainventario.inventario.aplicacion.resultado.ResultadoProcesamiento.APLICADO;
import static com.sistemainventario.inventario.aplicacion.resultado.ResultadoProcesamiento.DUPLICADO;
import static com.sistemainventario.inventario.aplicacion.resultado.ResultadoProcesamiento.OBSOLETO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sistemainventario.inventario.aplicacion.comando.EventoProductoRecibido;
import com.sistemainventario.inventario.aplicacion.doble.Escenario;
import com.sistemainventario.inventario.dominio.evento.TipoEventoProducto;
import com.sistemainventario.inventario.dominio.excepcion.EventoNoAplicableException;
import com.sistemainventario.inventario.dominio.excepcion.ValidacionException;
import com.sistemainventario.inventario.dominio.modelo.ProductoInventario;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ProcesarEventoProductoCasoDeUsoTest {

    private final Escenario e = new Escenario();

    private static UUID evento(int n) {
        return new UUID(1, n);
    }

    private static EventoProductoRecibido creado(int n, long version, String nombre) {
        return new EventoProductoRecibido(evento(n), TipoEventoProducto.CREADO, PRODUCTO, version, "TEC-0001", nombre, "Periféricos");
    }

    private static EventoProductoRecibido actualizado(int n, long version, String nombre) {
        return new EventoProductoRecibido(evento(n), TipoEventoProducto.ACTUALIZADO, PRODUCTO, version, "TEC-0001", nombre, "Periféricos");
    }

    private static EventoProductoRecibido eliminado(int n, long version) {
        return new EventoProductoRecibido(evento(n), TipoEventoProducto.ELIMINADO, PRODUCTO, version, "TEC-0001", null, null);
    }

    private ProductoInventario almacenado() {
        return e.estado.productos.get(PRODUCTO);
    }

    @Test
    @DisplayName("ProductoCreado crea el producto activo y con stock cero")
    void creado() {
        var r = e.procesarEvento().ejecutar(creado(1, 0, "Teclado"));

        assertThat(r).isEqualTo(APLICADO);
        assertThat(almacenado()).isEqualTo(ProductoInventario.nuevo(PRODUCTO, "TEC-0001", "Teclado", "Periféricos", 0));
    }

    @Test
    @DisplayName("Reentregar el mismo evento no tiene efecto (idempotencia)")
    void duplicado() {
        var caso = e.procesarEvento();
        caso.ejecutar(creado(1, 0, "Teclado"));
        e.sembrar(PRODUCTO, 40, true, 0); // el stock cambió después, por movimientos
        var antes = almacenado();

        var r = caso.ejecutar(creado(1, 0, "Teclado"));

        assertThat(r).isEqualTo(DUPLICADO);
        assertThat(almacenado()).isEqualTo(antes);
    }

    @Test
    @DisplayName("ProductoActualizado cambia el catálogo y conserva el stock")
    void actualizado() {
        e.sembrar(PRODUCTO, 50, true, 0);

        var r = e.procesarEvento().ejecutar(actualizado(1, 1, "Teclado 75%"));

        assertThat(r).isEqualTo(APLICADO);
        assertThat(almacenado().nombre()).isEqualTo("Teclado 75%");
        assertThat(almacenado().versionProducto()).isEqualTo(1);
        assertThat(almacenado().stockActual()).isEqualTo(50);
    }

    @Test
    @DisplayName("Un evento con versión no posterior se descarta, pero queda registrado como procesado")
    void obsoleto() {
        e.sembrar(PRODUCTO, 5, true, 3);

        var r = e.procesarEvento().ejecutar(actualizado(1, 2, "Nombre viejo"));

        assertThat(r).isEqualTo(OBSOLETO);
        assertThat(almacenado().nombre()).isEqualTo("Teclado");
        assertThat(almacenado().versionProducto()).isEqualTo(3);
        assertThat(e.estado.eventosProcesados).containsExactly(evento(1));
    }

    @Test
    @DisplayName("Si otra actualización se adelantó (UPDATE sin filas), la actualización se trata como obsoleta")
    void actualizacionPerdidaEnCarrera() {
        e.sembrar(PRODUCTO, 5, true, 0);
        e.productos.rechazarActualizacionDeCatalogo = true;

        assertThat(e.procesarEvento().ejecutar(actualizado(1, 1, "Nuevo"))).isEqualTo(OBSOLETO);
        assertThat(e.procesarEvento().ejecutar(eliminado(2, 2))).isEqualTo(OBSOLETO);
        assertThat(almacenado().nombre()).isEqualTo("Teclado");
        assertThat(almacenado().activo()).isTrue();
    }

    @Test
    @DisplayName("Un ProductoCreado repetido con otro eventoId no pisa un producto ya sincronizado")
    void creadoRepetidoConOtroId() {
        var caso = e.procesarEvento();
        caso.ejecutar(creado(1, 0, "Teclado"));

        var r = caso.ejecutar(creado(2, 0, "Otro nombre"));

        assertThat(r).isEqualTo(OBSOLETO);
        assertThat(almacenado().nombre()).isEqualTo("Teclado");
    }

    @Test
    @DisplayName("Una actualización que llega antes que la creación crea el producto con el estado completo")
    void actualizadoDesconocido() {
        var r = e.procesarEvento().ejecutar(actualizado(1, 1, "Teclado 75%"));

        assertThat(r).isEqualTo(APLICADO);
        assertThat(almacenado().nombre()).isEqualTo("Teclado 75%");
        assertThat(almacenado().stockActual()).isZero();
        assertThat(almacenado().versionProducto()).isEqualTo(1);
    }

    @Test
    @DisplayName("ProductoEliminado desactiva el producto y conserva stock e historial")
    void eliminado() {
        e.sembrar(PRODUCTO, 12, true, 1);

        var r = e.procesarEvento().ejecutar(eliminado(1, 2));

        assertThat(r).isEqualTo(APLICADO);
        assertThat(almacenado().activo()).isFalse();
        assertThat(almacenado().stockActual()).isEqualTo(12);
        assertThat(almacenado().versionProducto()).isEqualTo(2);
    }

    @Test
    @DisplayName("Una eliminación con versión no posterior se descarta y el producto sigue activo")
    void eliminadoObsoleto() {
        e.sembrar(PRODUCTO, 12, true, 3);

        assertThat(e.procesarEvento().ejecutar(eliminado(1, 3))).isEqualTo(OBSOLETO);
        assertThat(almacenado().activo()).isTrue();
    }

    @Test
    @DisplayName("Solo un evento aplicado invalida la caché, después del commit y sin fallar si Redis no responde")
    void invalidaCache() {
        var caso = e.procesarEvento();
        caso.ejecutar(creado(1, 0, "Teclado"));
        caso.ejecutar(creado(1, 0, "Teclado"));

        assertThat(e.cache.invalidados).containsExactly(PRODUCTO);
        assertThat(e.cache.algunaDentroDeTransaccion).isFalse();

        e.cache.fallar = true;
        assertThat(caso.ejecutar(eliminado(2, 1))).isEqualTo(APLICADO);
    }

    @Test
    @DisplayName("Eliminar un producto desconocido falla y no deja rastro, así que el reintento se procesa")
    void eliminadoDesconocidoPermiteReintento() {
        var caso = e.procesarEvento();

        assertThatThrownBy(() -> caso.ejecutar(eliminado(1, 1))).isInstanceOf(EventoNoAplicableException.class);
        assertThat(e.estado.eventosProcesados).isEmpty(); // se revirtió el registro de idempotencia

        caso.ejecutar(creado(2, 0, "Teclado")); // la creación llega después
        assertThat(caso.ejecutar(eliminado(1, 1))).isEqualTo(APLICADO); // el mismo evento, reintentado
        assertThat(almacenado().activo()).isFalse();
    }

    @Test
    @DisplayName("Reproducir toda la secuencia por segunda vez deja el mismo estado")
    void secuenciaCompletaIdempotente() {
        var caso = e.procesarEvento();
        var secuencia = java.util.List.of(creado(1, 0, "Teclado"), actualizado(2, 1, "Teclado 75%"), eliminado(3, 2));
        secuencia.forEach(caso::ejecutar);
        var despues = almacenado();

        var segundaVuelta = secuencia.stream().map(caso::ejecutar).toList();

        assertThat(segundaVuelta).containsOnly(DUPLICADO);
        assertThat(almacenado()).isEqualTo(despues);
        assertThat(despues.activo()).isFalse();
        assertThat(despues.versionProducto()).isEqualTo(2);
    }

    @Test
    @DisplayName("El evento exige nombre y categoría salvo en la eliminación")
    void validacion() {
        assertThatThrownBy(() -> actualizado(1, 1, null)).isInstanceOf(ValidacionException.class);
        assertThatThrownBy(() -> new EventoProductoRecibido(evento(1), TipoEventoProducto.CREADO, PRODUCTO, 0, "", "N", "C"))
                .isInstanceOf(ValidacionException.class);
        assertThatThrownBy(() -> creado(1, -1, "N")).isInstanceOf(ValidacionException.class);
        assertThat(eliminado(1, 1).nombre()).isNull(); // válido
    }
}
