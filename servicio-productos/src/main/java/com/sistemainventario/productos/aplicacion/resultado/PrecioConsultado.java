package com.sistemainventario.productos.aplicacion.resultado;

import com.sistemainventario.productos.dominio.modelo.Dinero;
import java.time.Instant;

/**
 * Precio en la moneda pedida.
 *
 * @param original precio almacenado; coincide con {@code precio} si no hubo conversión
 * @param tasaActualizadaEn fecha de las tasas usadas, o {@code null} si no hubo conversión
 */
public record PrecioConsultado(Dinero precio, Dinero original, Instant tasaActualizadaEn) {
}
