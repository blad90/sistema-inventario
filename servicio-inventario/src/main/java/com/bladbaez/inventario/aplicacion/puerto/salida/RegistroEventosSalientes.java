package com.sistemainventario.inventario.aplicacion.puerto.salida;

import com.sistemainventario.inventario.dominio.evento.InventarioAjustado;

/**
 * Outbox: guarda el evento en la base de datos, dentro de la transacción en curso. Un publicador independiente
 * lo enviará después al broker. No publica nada por sí mismo.
 */
public interface RegistroEventosSalientes {

    void registrar(InventarioAjustado evento);
}
