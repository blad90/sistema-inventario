package com.sistemainventario.productos.aplicacion.resultado;

import com.sistemainventario.productos.dominio.modelo.Producto;

public record ProductoConsultado(Producto producto, PrecioConsultado precio) {
}
