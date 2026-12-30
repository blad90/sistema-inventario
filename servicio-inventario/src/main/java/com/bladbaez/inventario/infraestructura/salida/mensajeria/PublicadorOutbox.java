package com.sistemainventario.inventario.infraestructura.salida.mensajeria;

import com.sistemainventario.inventario.aplicacion.puerto.salida.Transaccion;

/**
 * Publica los eventos pendientes en orden. Se detiene en el primer fallo: seguir con los siguientes podría
 * adelantar un evento posterior del mismo producto. Los ya confirmados quedan marcados.
 * <p>
 * Entrega al menos una vez: si el proceso cae entre el envío y el commit, el evento se reenvía.
 */
public final class PublicadorOutbox {

    private static final System.Logger LOG = System.getLogger(PublicadorOutbox.class.getName());

    private final OutboxJdbc outbox;
    private final EnviadorEventos enviador;
    private final Transaccion transaccion;
    private final int tamanoLote;

    public PublicadorOutbox(OutboxJdbc outbox, EnviadorEventos enviador, Transaccion transaccion, int tamanoLote) {
        this.outbox = outbox;
        this.enviador = enviador;
        this.transaccion = transaccion;
        this.tamanoLote = tamanoLote;
    }

    /** Publica lotes hasta vaciar la cola, fallar o no obtener el turno. Devuelve los eventos publicados. */
    public int publicarPendientes() {
        int total = 0;
        int publicados;
        do {
            publicados = transaccion.ejecutar(this::publicarLote);
            total += publicados;
        } while (publicados == tamanoLote);
        return total;
    }

    private int publicarLote() {
        if (!outbox.adquirirTurno()) {
            return 0; // otra instancia está publicando
        }
        int publicados = 0;
        for (var evento : outbox.pendientes(tamanoLote)) {
            try {
                enviador.enviar(evento.topico(), evento.clave().toString(), evento.carga());
            } catch (RuntimeException e) {
                LOG.log(System.Logger.Level.WARNING,
                        "No se pudo publicar el evento con secuencia " + evento.secuencia() + "; se reintentará", e);
                break;
            }
            outbox.marcarPublicado(evento.secuencia());
            publicados++;
        }
        return publicados;
    }
}
