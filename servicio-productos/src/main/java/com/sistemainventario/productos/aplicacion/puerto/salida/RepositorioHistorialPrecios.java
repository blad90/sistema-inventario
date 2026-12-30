package com.sistemainventario.productos.aplicacion.puerto.salida;

import com.sistemainventario.productos.dominio.modelo.HistorialPrecio;
import java.util.List;
import java.util.UUID;

public interface RepositorioHistorialPrecios {

    void guardar(HistorialPrecio historial);

    /** Del más reciente al más antiguo. */
    List<HistorialPrecio> listar(UUID productoId);
}
