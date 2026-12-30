package com.sistemainventario.productos.infraestructura.entrada.rest.dto;

import com.sistemainventario.productos.aplicacion.resultado.HistorialConsultado;
import java.math.BigDecimal;
import java.time.Instant;

public record RespuestaHistorialPrecio(
        BigDecimal precio, String moneda, RespuestaConversion conversion, Instant vigenteDesde, String modificadoPor) {

    public static RespuestaHistorialPrecio de(HistorialConsultado h) {
        return new RespuestaHistorialPrecio(h.precio().precio().monto(), h.precio().precio().moneda(),
                RespuestaConversion.de(h.precio()), h.historial().vigenteDesde(), h.historial().modificadoPor());
    }
}
