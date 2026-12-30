package com.sistemainventario.inventario.aplicacion.puerto.entrada;

import com.sistemainventario.inventario.aplicacion.resultado.Pagina;
import com.sistemainventario.inventario.dominio.modelo.MovimientoInventario;
import java.util.UUID;

public interface ConsultarMovimientos {

    /** Movimientos del producto, del más reciente al más antiguo. {@code pagina} es base cero. */
    Pagina<MovimientoInventario> ejecutar(UUID productoId, int pagina, int tamano);
}
