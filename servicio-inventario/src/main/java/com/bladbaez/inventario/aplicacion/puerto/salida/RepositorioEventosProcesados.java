package com.sistemainventario.inventario.aplicacion.puerto.salida;

import java.util.UUID;

/** Registro de eventos ya procesados: base de la idempotencia del consumidor. */
public interface RepositorioEventosProcesados {

    /**
     * Registra el evento si no estaba registrado.
     * <p>
     * Contrato de implementación SQL: {@code INSERT ... ON CONFLICT (evento_id) DO NOTHING} y comprobar las filas
     * afectadas. No debe capturarse una violación de clave primaria: en PostgreSQL un error dentro de una
     * transacción la deja abortada y el resto del trabajo fallaría.
     *
     * @return {@code true} si es la primera vez que se ve; {@code false} si es un duplicado
     */
    boolean registrarSiNoExiste(UUID eventoId, String tipo);
}
