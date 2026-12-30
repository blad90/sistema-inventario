package com.sistemainventario.inventario.infraestructura.salida.persistencia.adaptador;

import com.sistemainventario.inventario.aplicacion.puerto.salida.RepositorioProductosInventario;
import com.sistemainventario.inventario.dominio.excepcion.ValidacionException;
import com.sistemainventario.inventario.dominio.modelo.ProductoInventario;
import com.sistemainventario.inventario.dominio.modelo.TipoMovimiento;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;

@ApplicationScoped
public class RepositorioProductosInventarioJdbc implements RepositorioProductosInventario {

    private static final String FUERA_DE_RANGO = "22003";

    private final Jdbc jdbc;

    public RepositorioProductosInventarioJdbc(Jdbc jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<ProductoInventario> buscarPorId(UUID productoId) {
        return jdbc.consultar("""
                SELECT producto_id, sku, nombre, categoria, activo, version_producto, stock_actual
                  FROM producto_inventario
                 WHERE producto_id = ?
                """,
                filas -> filas.next()
                        ? Optional.of(new ProductoInventario(
                                filas.getObject("producto_id", UUID.class),
                                filas.getString("sku"),
                                filas.getString("nombre"),
                                filas.getString("categoria"),
                                filas.getBoolean("activo"),
                                filas.getLong("version_producto"),
                                filas.getLong("stock_actual")))
                        : Optional.empty(),
                productoId);
    }

    @Override
    public void crear(ProductoInventario p) {
        jdbc.actualizar("""
                INSERT INTO producto_inventario
                       (producto_id, sku, nombre, categoria, activo, version_producto, stock_actual)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """,
                p.productoId(), p.sku(), p.nombre(), p.categoria(), p.activo(), p.versionProducto(), p.stockActual());
    }

    @Override
    public boolean actualizarCatalogo(ProductoInventario p) {
        return jdbc.actualizar("""
                UPDATE producto_inventario
                   SET sku = ?, nombre = ?, categoria = ?, activo = ?, version_producto = ?, actualizado_en = now()
                 WHERE producto_id = ? AND version_producto < ?
                """,
                p.sku(), p.nombre(), p.categoria(), p.activo(), p.versionProducto(),
                p.productoId(), p.versionProducto()) == 1;
    }

    @Override
    public OptionalLong aplicarMovimiento(UUID productoId, TipoMovimiento tipo, long cantidad) {
        long variacion = tipo.variacion(cantidad);
        try {
            return jdbc.consultar("""
                    UPDATE producto_inventario
                       SET stock_actual = stock_actual + ?, actualizado_en = now()
                     WHERE producto_id = ? AND activo AND stock_actual + ? >= 0
                    RETURNING stock_actual
                    """,
                    filas -> filas.next() ? OptionalLong.of(filas.getLong(1)) : OptionalLong.empty(),
                    variacion, productoId, variacion);
        } catch (ErrorDePersistenciaException e) {
            if (FUERA_DE_RANGO.equals(e.estadoSql())) {
                throw new ValidacionException("'cantidad' haría que el stock supere el máximo admitido");
            }
            throw e;
        }
    }
}
