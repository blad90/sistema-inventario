package com.sistemainventario.inventario.aplicacion.puerto.entrada;

import com.sistemainventario.inventario.aplicacion.comando.EventoProductoRecibido;
import com.sistemainventario.inventario.aplicacion.resultado.ResultadoProcesamiento;

/** Sincroniza la réplica local de productos a partir de los eventos de Productos. Es idempotente. */
public interface ProcesarEventoProducto {

    ResultadoProcesamiento ejecutar(EventoProductoRecibido evento);
}
