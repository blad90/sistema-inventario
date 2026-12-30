package com.sistemainventario.productos.infraestructura.entrada.rest.dto;

import com.sistemainventario.productos.aplicacion.resultado.PrecioConsultado;
import java.math.BigDecimal;
import java.time.Instant;

/** Datos de la conversión aplicada, para que el cliente sepa de qué precio y de qué fecha de tasas proviene. */
public record RespuestaConversion(BigDecimal precioOriginal, String monedaOriginal, Instant tasaActualizadaEn) {

    /** Devuelve {@code null} si el precio no se convirtió. */
    static RespuestaConversion de(PrecioConsultado p) {
        return p.tasaActualizadaEn() == null
                ? null
                : new RespuestaConversion(p.original().monto(), p.original().moneda(), p.tasaActualizadaEn());
    }
}
