package com.sistemainventario.inventario.aplicacion.doble;

import com.sistemainventario.inventario.aplicacion.puerto.salida.RegistroEventosSalientes;
import com.sistemainventario.inventario.dominio.evento.InventarioAjustado;

public final class RegistroEventosSalientesEnMemoria implements RegistroEventosSalientes {

    private final EstadoEnMemoria estado;

    public RegistroEventosSalientesEnMemoria(EstadoEnMemoria estado) {
        this.estado = estado;
    }

    @Override
    public void registrar(InventarioAjustado evento) {
        estado.eventosSalientes.add(evento);
    }
}
