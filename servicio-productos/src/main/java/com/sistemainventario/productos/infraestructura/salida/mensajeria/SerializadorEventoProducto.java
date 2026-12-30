package com.sistemainventario.productos.infraestructura.salida.mensajeria;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sistemainventario.productos.dominio.evento.EventoProducto;
import com.sistemainventario.productos.dominio.evento.TipoEventoProducto;
import jakarta.enterprise.context.ApplicationScoped;

/** Traduce los eventos de dominio a los contratos {@code contratos/eventos/producto-*.schema.json}. */
@ApplicationScoped
public class SerializadorEventoProducto {

    private static final int VERSION_ESQUEMA = 1;

    private final ObjectMapper json;

    public SerializadorEventoProducto(ObjectMapper json) {
        this.json = json;
    }

    static String tipo(EventoProducto e) {
        return switch (e.tipo()) {
            case CREADO -> "ProductoCreado";
            case ACTUALIZADO -> "ProductoActualizado";
            case ELIMINADO -> "ProductoEliminado";
        };
    }

    public String serializar(EventoProducto e) {
        var sobre = json.createObjectNode()
                .put("eventoId", e.eventoId().toString())
                .put("tipo", tipo(e))
                .put("versionEsquema", VERSION_ESQUEMA)
                .put("ocurridoEn", e.ocurridoEn().toString())
                .put("productoId", e.productoId().toString())
                .put("versionProducto", e.versionProducto());
        var datos = sobre.putObject("datos").put("sku", e.sku());
        if (e.tipo() != TipoEventoProducto.ELIMINADO) {
            datos.put("nombre", e.nombre()).put("categoria", e.categoria());
        }
        return sobre.toString();
    }
}
