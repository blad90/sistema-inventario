package com.sistemainventario.inventario.aplicacion.casodeuso;

import com.sistemainventario.inventario.aplicacion.puerto.entrada.ConsultarStock;
import com.sistemainventario.inventario.aplicacion.puerto.salida.RepositorioProductosInventario;
import com.sistemainventario.inventario.aplicacion.resultado.ResultadoStock;
import com.sistemainventario.inventario.dominio.excepcion.ProductoNoEncontradoException;
import java.util.Objects;
import java.util.UUID;

/** Consulta el stock actual. Un producto inactivo sigue siendo consultable (conserva su stock e historial). */
public final class ConsultarStockCasoDeUso implements ConsultarStock {

    private final RepositorioProductosInventario productos;

    public ConsultarStockCasoDeUso(RepositorioProductosInventario productos) {
        this.productos = Objects.requireNonNull(productos);
    }

    @Override
    public ResultadoStock ejecutar(UUID productoId) {
        return productos
                .buscarPorId(productoId)
                .map(p -> new ResultadoStock(p.productoId(), p.sku(), p.nombre(), p.activo(), p.stockActual()))
                .orElseThrow(() -> new ProductoNoEncontradoException(productoId));
    }
}
