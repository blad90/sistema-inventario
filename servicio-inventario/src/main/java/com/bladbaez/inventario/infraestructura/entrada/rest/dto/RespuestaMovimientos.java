package com.sistemainventario.inventario.infraestructura.entrada.rest.dto;

import com.sistemainventario.inventario.aplicacion.resultado.Pagina;
import com.sistemainventario.inventario.dominio.modelo.MovimientoInventario;
import java.util.List;

public record RespuestaMovimientos(
        List<RespuestaMovimiento> elementos, int pagina, int tamano, long total, int totalPaginas) {

    public static RespuestaMovimientos de(Pagina<MovimientoInventario> p) {
        return new RespuestaMovimientos(p.elementos().stream().map(RespuestaMovimiento::de).toList(),
                p.pagina(), p.tamano(), p.total(), p.totalPaginas());
    }
}
