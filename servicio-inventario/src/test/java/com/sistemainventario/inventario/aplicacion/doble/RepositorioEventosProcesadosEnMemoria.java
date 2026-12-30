package com.sistemainventario.inventario.aplicacion.doble;

import com.sistemainventario.inventario.aplicacion.puerto.salida.RepositorioEventosProcesados;
import java.util.UUID;

public final class RepositorioEventosProcesadosEnMemoria implements RepositorioEventosProcesados {

    private final EstadoEnMemoria estado;

    public RepositorioEventosProcesadosEnMemoria(EstadoEnMemoria estado) {
        this.estado = estado;
    }

    @Override
    public boolean registrarSiNoExiste(UUID eventoId, String tipo) {
        return estado.eventosProcesados.add(eventoId);
    }
}
