package com.sistemainventario.inventario.infraestructura.salida.mensajeria;

import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class TareaPublicarOutbox {

    private final PublicadorOutbox publicador;

    public TareaPublicarOutbox(PublicadorOutbox publicador) {
        this.publicador = publicador;
    }

    @Scheduled(every = "{outbox.intervalo}", concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void ejecutar() {
        publicador.publicarPendientes();
    }
}
