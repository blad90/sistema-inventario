package com.sistemainventario.productos.aplicacion.puerto.salida;

import com.sistemainventario.productos.aplicacion.resultado.Pagina;
import com.sistemainventario.productos.dominio.modelo.Producto;
import java.util.Optional;
import java.util.UUID;

/** Lecturas del catálogo activo. Es el puerto que se decora con la caché; las escrituras no lo usan. */
public interface LectorProductos {

    /** Ordenados por nombre. {@code categoria} nula significa todas. */
    Pagina<Producto> listar(String categoria, int pagina, int tamano);

    Optional<Producto> buscarActivo(UUID id);
}
