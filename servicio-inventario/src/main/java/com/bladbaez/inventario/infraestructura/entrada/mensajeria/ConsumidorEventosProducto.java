package com.sistemainventario.inventario.infraestructura.entrada.mensajeria;

import com.sistemainventario.inventario.aplicacion.puerto.entrada.ProcesarEventoProducto;
import io.smallrye.reactive.messaging.annotations.Blocking;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import org.eclipse.microprofile.reactive.messaging.Incoming;
import org.eclipse.microprofile.reactive.messaging.Message;

/**
 * Consume {@code productos.eventos} de uno en uno y en orden. Confirmación manual: {@code ack} si se procesó
 * o se descartó, {@code nack} (que lo envía a la DLQ) si es irrecuperable.
 */
@ApplicationScoped
public class ConsumidorEventosProducto {

    private static final System.Logger LOG = System.getLogger(ConsumidorEventosProducto.class.getName());

    private final DecodificadorEventoProducto decodificador;
    private final ProcesarEventoProducto procesarEvento;
    private final PoliticaReintentos reintentos;

    public ConsumidorEventosProducto(
            DecodificadorEventoProducto decodificador,
            ProcesarEventoProducto procesarEvento,
            PoliticaReintentos reintentos) {
        this.decodificador = decodificador;
        this.procesarEvento = procesarEvento;
        this.reintentos = reintentos;
    }

    @Incoming("productos-eventos-entrada")
    @Blocking
    public CompletionStage<Void> consumir(Message<String> mensaje) {
        try {
            reintentos.ejecutar(() -> procesarEvento.ejecutar(decodificador.decodificar(mensaje.getPayload())));
            return mensaje.ack();
        } catch (InterruptedException e) {
            // El servicio se está deteniendo: sin ack ni nack, el mensaje se vuelve a entregar al arrancar.
            Thread.currentThread().interrupt();
            return CompletableFuture.completedFuture(null);
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.ERROR, "Mensaje irrecuperable, se envía a la DLQ", e);
            return mensaje.nack(e);
        }
    }
}
