package com.sistemainventario.productos.aplicacion.resultado;

import com.sistemainventario.productos.dominio.modelo.HistorialPrecio;

public record HistorialConsultado(HistorialPrecio historial, PrecioConsultado precio) {
}
