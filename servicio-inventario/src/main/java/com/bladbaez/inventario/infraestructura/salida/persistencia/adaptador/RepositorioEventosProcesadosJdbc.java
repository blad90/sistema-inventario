package com.sistemainventario.inventario.infraestructura.salida.persistencia.adaptador;

import com.sistemainventario.inventario.aplicacion.puerto.salida.RepositorioEventosProcesados;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;

@ApplicationScoped
public class RepositorioEventosProcesadosJdbc implements RepositorioEventosProcesados {

    private final Jdbc jdbc;

    public RepositorioEventosProcesadosJdbc(Jdbc jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean registrarSiNoExiste(UUID eventoId, String tipo) {
        return jdbc.actualizar(
                "INSERT INTO evento_procesado (evento_id, tipo) VALUES (?, ?) ON CONFLICT (evento_id) DO NOTHING",
                eventoId, tipo) == 1;
    }
}
