package com.sistemainventario.inventario.infraestructura.entrada.mensajeria;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sistemainventario.inventario.aplicacion.comando.EventoProductoRecibido;
import com.sistemainventario.inventario.dominio.evento.TipoEventoProducto;
import com.sistemainventario.inventario.dominio.excepcion.ValidacionException;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;

/**
 * Traduce los mensajes de {@code productos.eventos} según {@code contratos/eventos}. Ignora los campos que no
 * conoce (así Productos puede añadir campos opcionales), pero rechaza versiones de esquema desconocidas.
 */
@ApplicationScoped
public class DecodificadorEventoProducto {

    private static final int VERSION_ESQUEMA = 1;

    private final ObjectMapper json;

    public DecodificadorEventoProducto(ObjectMapper json) {
        this.json = json;
    }

    public EventoProductoRecibido decodificar(String carga) {
        JsonNode sobre = leer(carga);
        long versionEsquema = entero(sobre, "versionEsquema");
        if (versionEsquema != VERSION_ESQUEMA) {
            throw new MensajeInvalidoException("versionEsquema no soportada: " + versionEsquema);
        }
        JsonNode datos = sobre.path("datos");
        try {
            return new EventoProductoRecibido(
                    uuid(sobre, "eventoId"),
                    tipo(texto(sobre, "tipo")),
                    uuid(sobre, "productoId"),
                    entero(sobre, "versionProducto"),
                    texto(datos, "sku"),
                    texto(datos, "nombre"),
                    texto(datos, "categoria"));
        } catch (ValidacionException e) {
            throw new MensajeInvalidoException("Evento inválido: " + e.getMessage(), e);
        }
    }

    private JsonNode leer(String carga) {
        if (carga == null) {
            throw new MensajeInvalidoException("Mensaje sin contenido");
        }
        try {
            JsonNode nodo = json.readTree(carga);
            if (nodo == null || !nodo.isObject()) {
                throw new MensajeInvalidoException("El mensaje no es un objeto JSON");
            }
            return nodo;
        } catch (JsonProcessingException e) {
            throw new MensajeInvalidoException("JSON inválido", e);
        }
    }

    private static TipoEventoProducto tipo(String tipo) {
        return switch (tipo == null ? "" : tipo) {
            case "ProductoCreado" -> TipoEventoProducto.CREADO;
            case "ProductoActualizado" -> TipoEventoProducto.ACTUALIZADO;
            case "ProductoEliminado" -> TipoEventoProducto.ELIMINADO;
            default -> throw new MensajeInvalidoException("Tipo de evento desconocido: " + tipo);
        };
    }

    /** Devuelve {@code null} si falta; la obligatoriedad la decide {@link EventoProductoRecibido}. */
    private static String texto(JsonNode nodo, String campo) {
        JsonNode valor = nodo.path(campo);
        if (valor.isMissingNode() || valor.isNull()) {
            return null;
        }
        if (!valor.isTextual()) {
            throw new MensajeInvalidoException("'" + campo + "' debe ser texto");
        }
        return valor.textValue();
    }

    private static long entero(JsonNode nodo, String campo) {
        JsonNode valor = nodo.path(campo);
        if (!valor.isIntegralNumber() || !valor.canConvertToLong()) {
            throw new MensajeInvalidoException("'" + campo + "' debe ser un entero");
        }
        return valor.longValue();
    }

    private static UUID uuid(JsonNode nodo, String campo) {
        String valor = texto(nodo, campo);
        try {
            return valor == null ? null : UUID.fromString(valor);
        } catch (IllegalArgumentException e) {
            throw new MensajeInvalidoException("'" + campo + "' no es un UUID", e);
        }
    }
}
