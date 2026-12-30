package com.sistemainventario.inventario.aplicacion.doble;

import com.sistemainventario.inventario.aplicacion.puerto.salida.RepositorioMovimientos;
import com.sistemainventario.inventario.aplicacion.resultado.Pagina;
import com.sistemainventario.inventario.dominio.modelo.MovimientoInventario;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public final class RepositorioMovimientosEnMemoria implements RepositorioMovimientos {

    private final EstadoEnMemoria estado;
    public boolean fallarAlGuardar;

    public RepositorioMovimientosEnMemoria(EstadoEnMemoria estado) {
        this.estado = estado;
    }

    @Override
    public void guardar(MovimientoInventario movimiento) {
        if (fallarAlGuardar) {
            throw new IllegalStateException("Fallo simulado al guardar el movimiento");
        }
        estado.movimientos.add(movimiento);
    }

    @Override
    public Pagina<MovimientoInventario> listarPorProducto(UUID productoId, int pagina, int tamano) {
        List<MovimientoInventario> todos = new ArrayList<>(
                estado.movimientos.stream().filter(m -> m.productoId().equals(productoId)).toList());
        Collections.reverse(todos); // el más reciente primero
        int desde = Math.min(pagina * tamano, todos.size());
        int hasta = Math.min(desde + tamano, todos.size());
        return new Pagina<>(todos.subList(desde, hasta), pagina, tamano, todos.size());
    }
}
