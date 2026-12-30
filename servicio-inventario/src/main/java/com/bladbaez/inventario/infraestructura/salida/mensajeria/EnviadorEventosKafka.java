package com.sistemainventario.inventario.infraestructura.salida.mensajeria;

import com.sistemainventario.inventario.infraestructura.configuracion.ConfiguracionOutbox;
import io.smallrye.reactive.messaging.MutinyEmitter;
import io.smallrye.reactive.messaging.kafka.api.OutgoingKafkaRecordMetadata;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Message;

@ApplicationScoped
public class EnviadorEventosKafka implements EnviadorEventos {

    private final MutinyEmitter<String> emisor;
    private final ConfiguracionOutbox configuracion;

    public EnviadorEventosKafka(
            @Channel("inventario-eventos-salida") MutinyEmitter<String> emisor, ConfiguracionOutbox configuracion) {
        this.emisor = emisor;
        this.configuracion = configuracion;
    }

    @Override
    public void enviar(String topico, String clave, String carga) {
        var metadatos = OutgoingKafkaRecordMetadata.<String>builder().withTopic(topico).withKey(clave).build();
        emisor.sendMessage(Message.of(carga).addMetadata(metadatos))
                .await().atMost(configuracion.esperaEnvio());
    }
}
