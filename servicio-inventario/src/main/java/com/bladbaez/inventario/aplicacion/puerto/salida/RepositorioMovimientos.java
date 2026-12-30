package com.sistemainventario.inventario.aplicacion.puerto.salida;

import com.sistemainventario.inventario.aplicacion.resultado.Pagina;
import com.sistemainventario.inventario.dominio.modelo.MovimientoInventario;
import java.util.UUID;

public interface RepositorioMovimientos {

    void guardar(MovimientoInventario movimiento);

    /** Del más reciente al más antiguo. {@code pagina} es base cero. */
    Pagina<MovimientoInventario> listarPorProducto(UUID productoId, int pagina, int tamano);
}
