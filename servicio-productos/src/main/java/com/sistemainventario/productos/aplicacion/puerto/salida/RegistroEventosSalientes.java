package com.sistemainventario.productos.aplicacion.puerto.salida;

import com.sistemainventario.productos.dominio.evento.EventoProducto;

/** Outbox: guarda el evento en la transacción en curso; otro proceso lo publica después. */
public interface RegistroEventosSalientes {

    void registrar(EventoProducto evento);
}
