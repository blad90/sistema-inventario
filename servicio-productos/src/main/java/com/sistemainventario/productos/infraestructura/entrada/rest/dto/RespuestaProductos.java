package com.sistemainventario.productos.infraestructura.entrada.rest.dto;

import com.sistemainventario.productos.aplicacion.resultado.Pagina;
import com.sistemainventario.productos.aplicacion.resultado.ProductoConsultado;
import java.util.List;

public record RespuestaProductos(
        List<RespuestaProducto> elementos, int pagina, int tamano, long total, int totalPaginas) {

    public static RespuestaProductos de(Pagina<ProductoConsultado> p) {
        return new RespuestaProductos(p.elementos().stream().map(RespuestaProducto::de).toList(),
                p.pagina(), p.tamano(), p.total(), p.totalPaginas());
    }
}
