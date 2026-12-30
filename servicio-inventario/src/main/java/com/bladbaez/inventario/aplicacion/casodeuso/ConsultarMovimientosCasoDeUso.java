package com.sistemainventario.inventario.aplicacion.casodeuso;

import com.sistemainventario.inventario.aplicacion.puerto.entrada.ConsultarMovimientos;
import com.sistemainventario.inventario.aplicacion.puerto.salida.RepositorioMovimientos;
import com.sistemainventario.inventario.aplicacion.puerto.salida.RepositorioProductosInventario;
import com.sistemainventario.inventario.aplicacion.resultado.Pagina;
import com.sistemainventario.inventario.dominio.excepcion.ProductoNoEncontradoException;
import com.sistemainventario.inventario.dominio.excepcion.ValidacionException;
import com.sistemainventario.inventario.dominio.modelo.MovimientoInventario;
import java.util.Objects;
import java.util.UUID;

public final class ConsultarMovimientosCasoDeUso implements ConsultarMovimientos {

    /** Tope de tamaño de página: evita que una sola petición cargue el historial completo. */
    public static final int TAMANO_MAXIMO = 100;

    private final RepositorioProductosInventario productos;
    private final RepositorioMovimientos movimientos;

    public ConsultarMovimientosCasoDeUso(
            RepositorioProductosInventario productos, RepositorioMovimientos movimientos) {
        this.productos = Objects.requireNonNull(productos);
        this.movimientos = Objects.requireNonNull(movimientos);
    }

    @Override
    public Pagina<MovimientoInventario> ejecutar(UUID productoId, int pagina, int tamano) {
        if (pagina < 0) {
            throw new ValidacionException("'pagina' no puede ser negativa");
        }
        if (tamano < 1 || tamano > TAMANO_MAXIMO) {
            throw new ValidacionException("'tamano' debe estar entre 1 y " + TAMANO_MAXIMO);
        }
        // Distingue "producto inexistente" (404) de "producto sin movimientos" (200 con página vacía).
        productos.buscarPorId(productoId).orElseThrow(() -> new ProductoNoEncontradoException(productoId));
        return movimientos.listarPorProducto(productoId, pagina, tamano);
    }
}
