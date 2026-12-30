package com.sistemainventario.productos.aplicacion.puerto.entrada;

import com.sistemainventario.productos.aplicacion.comando.ComandoActualizarProducto;
import com.sistemainventario.productos.aplicacion.comando.ComandoCrearProducto;
import com.sistemainventario.productos.dominio.modelo.Producto;
import java.util.UUID;

/** Escrituras del catálogo. */
public interface GestionarProductos {

    Producto crear(ComandoCrearProducto comando);

    Producto actualizar(ComandoActualizarProducto comando);

    void eliminar(UUID id);
}
