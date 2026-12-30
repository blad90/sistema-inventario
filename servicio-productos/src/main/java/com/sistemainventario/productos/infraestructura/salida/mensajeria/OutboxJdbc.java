package com.sistemainventario.productos.infraestructura.salida.mensajeria;

import com.sistemainventario.productos.aplicacion.puerto.salida.RegistroEventosSalientes;
import com.sistemainventario.productos.dominio.evento.EventoProducto;
import com.sistemainventario.productos.infraestructura.salida.persistencia.adaptador.Jdbc;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Tabla {@code evento_saliente}. El orden por {@code secuencia} es correcto por producto: la fila del producto queda
 * bloqueada antes de insertar el evento, así que dos eventos del mismo producto nunca se insertan a la vez.
 */
@ApplicationScoped
public class OutboxJdbc implements RegistroEventosSalientes {

    static final String TOPICO = "productos.eventos";
    /** Identificador arbitrario, pero fijo, del bloqueo asesor del publicador. */
    private static final long BLOQUEO_PUBLICADOR = 7_301_002L;

    /** Evento pendiente de publicar. */
    public record Pendiente(long secuencia, UUID clave, String topico, String carga) {
    }

    private final Jdbc jdbc;
    private final SerializadorEventoProducto serializador;

    public OutboxJdbc(Jdbc jdbc, SerializadorEventoProducto serializador) {
        this.jdbc = jdbc;
        this.serializador = serializador;
    }

    @Override
    public void registrar(EventoProducto e) {
        jdbc.actualizar("""
                INSERT INTO evento_saliente (id, agregado_id, tipo, topico, carga, creado_en)
                VALUES (?, ?, ?, ?, ?::jsonb, ?)
                """,
                e.eventoId(), e.productoId(), SerializadorEventoProducto.tipo(e), TOPICO,
                serializador.serializar(e), e.ocurridoEn().atOffset(ZoneOffset.UTC));
    }

    /** Bloqueo de TRANSACCIÓN: se libera solo al terminar, aunque la conexión vuelva a un pool. */
    boolean adquirirTurno() {
        return jdbc.consultar("SELECT pg_try_advisory_xact_lock(?)", filas -> {
            filas.next();
            return filas.getBoolean(1);
        }, BLOQUEO_PUBLICADOR);
    }

    List<Pendiente> pendientes(int maximo) {
        return jdbc.consultar("""
                SELECT secuencia, agregado_id, topico, carga::text
                  FROM evento_saliente
                 WHERE publicado_en IS NULL
                 ORDER BY secuencia
                 LIMIT ?
                """,
                filas -> {
                    List<Pendiente> lote = new ArrayList<>();
                    while (filas.next()) {
                        lote.add(new Pendiente(filas.getLong(1), filas.getObject(2, UUID.class),
                                filas.getString(3), filas.getString(4)));
                    }
                    return lote;
                },
                maximo);
    }

    void marcarPublicado(long secuencia) {
        jdbc.actualizar("UPDATE evento_saliente SET publicado_en = now() WHERE secuencia = ?", secuencia);
    }
}
