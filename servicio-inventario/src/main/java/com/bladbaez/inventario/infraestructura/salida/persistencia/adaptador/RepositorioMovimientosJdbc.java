package com.sistemainventario.inventario.infraestructura.salida.persistencia.adaptador;

import com.sistemainventario.inventario.aplicacion.puerto.salida.RepositorioMovimientos;
import com.sistemainventario.inventario.aplicacion.resultado.Pagina;
import com.sistemainventario.inventario.dominio.modelo.MovimientoInventario;
import com.sistemainventario.inventario.dominio.modelo.TipoMovimiento;
import jakarta.enterprise.context.ApplicationScoped;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@ApplicationScoped
public class RepositorioMovimientosJdbc implements RepositorioMovimientos {

    private final Jdbc jdbc;

    public RepositorioMovimientosJdbc(Jdbc jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void guardar(MovimientoInventario m) {
        jdbc.actualizar("""
                INSERT INTO movimiento_inventario
                       (id, producto_id, tipo, cantidad, stock_resultante, motivo, usuario, creado_en)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                m.id(), m.productoId(), m.tipo().name(), m.cantidad(), m.stockResultante(), m.motivo(), m.usuario(),
                m.creadoEn().atOffset(ZoneOffset.UTC));
    }

    @Override
    public Pagina<MovimientoInventario> listarPorProducto(UUID productoId, int pagina, int tamano) {
        long total = jdbc.consultar(
                "SELECT count(*) FROM movimiento_inventario WHERE producto_id = ?",
                filas -> {
                    filas.next();
                    return filas.getLong(1);
                },
                productoId);
        // El id desempata para que la paginación sea estable cuando coinciden las fechas.
        List<MovimientoInventario> elementos = jdbc.consultar("""
                SELECT id, producto_id, tipo, cantidad, stock_resultante, motivo, usuario, creado_en
                  FROM movimiento_inventario
                 WHERE producto_id = ?
                 ORDER BY creado_en DESC, id DESC
                 LIMIT ? OFFSET ?
                """,
                RepositorioMovimientosJdbc::leerTodos,
                productoId, tamano, (long) pagina * tamano);
        return new Pagina<>(elementos, pagina, tamano, total);
    }

    private static List<MovimientoInventario> leerTodos(ResultSet filas) throws SQLException {
        List<MovimientoInventario> movimientos = new ArrayList<>();
        while (filas.next()) {
            movimientos.add(new MovimientoInventario(
                    filas.getObject("id", UUID.class),
                    filas.getObject("producto_id", UUID.class),
                    TipoMovimiento.valueOf(filas.getString("tipo")),
                    filas.getLong("cantidad"),
                    filas.getLong("stock_resultante"),
                    filas.getString("motivo"),
                    filas.getString("usuario"),
                    filas.getObject("creado_en", OffsetDateTime.class).toInstant()));
        }
        return movimientos;
    }
}
