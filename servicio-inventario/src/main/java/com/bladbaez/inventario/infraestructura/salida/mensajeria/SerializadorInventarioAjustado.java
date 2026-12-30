package com.sistemainventario.inventario.infraestructura.salida.mensajeria;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sistemainventario.inventario.dominio.evento.InventarioAjustado;
import jakarta.enterprise.context.ApplicationScoped;

/** Traduce el evento de dominio al contrato {@code contratos/eventos/inventario-ajustado.schema.json}. */
@ApplicationScoped
public class SerializadorInventarioAjustado {

    static final String TIPO = "InventarioAjustado";
    private static final int VERSION_ESQUEMA = 1;

    private final ObjectMapper json;

    public SerializadorInventarioAjustado(ObjectMapper json) {
        this.json = json;
    }

    public String serializar(InventarioAjustado e) {
        var sobre = json.createObjectNode()
                .put("eventoId", e.eventoId().toString())
                .put("tipo", TIPO)
                .put("versionEsquema", VERSION_ESQUEMA)
                .put("ocurridoEn", e.ocurridoEn().toString())
                .put("productoId", e.productoId().toString());
        var datos = sobre.putObject("datos")
                .put("movimientoId", e.movimientoId().toString())
                .put("tipoMovimiento", e.tipoMovimiento().name())
                .put("cantidad", e.cantidad())
                .put("stockAnterior", e.stockAnterior())
                .put("stockResultante", e.stockResultante())
                .put("usuario", e.usuario());
        if (e.motivo() != null) { // opcional en el contrato: se omite, no se envía null
            datos.put("motivo", e.motivo());
        }
        return sobre.toString();
    }
}
