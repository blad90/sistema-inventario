package com.sistemainventario.productos.infraestructura.salida.persistencia.adaptador;

import com.sistemainventario.productos.aplicacion.puerto.salida.RepositorioHistorialPrecios;
import com.sistemainventario.productos.dominio.modelo.HistorialPrecio;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@ApplicationScoped
public class RepositorioHistorialPreciosJdbc implements RepositorioHistorialPrecios {

    private final Jdbc jdbc;

    public RepositorioHistorialPreciosJdbc(Jdbc jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void guardar(HistorialPrecio h) {
        jdbc.actualizar("""
                INSERT INTO historial_precio (id, producto_id, precio, moneda, vigente_desde, modificado_por)
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                h.id(), h.productoId(), h.precio().monto(), h.precio().moneda(),
                h.vigenteDesde().atOffset(ZoneOffset.UTC), h.modificadoPor());
    }

    @Override
    public List<HistorialPrecio> listar(UUID productoId) {
        return jdbc.consultar("""
                SELECT id, producto_id, precio, moneda, vigente_desde, modificado_por
                  FROM historial_precio
                 WHERE producto_id = ?
                 ORDER BY vigente_desde DESC, id DESC
                """,
                filas -> {
                    List<HistorialPrecio> lista = new ArrayList<>();
                    while (filas.next()) {
                        lista.add(new HistorialPrecio(
                                filas.getObject("id", UUID.class),
                                filas.getObject("producto_id", UUID.class),
                                RepositorioProductosJdbc.dinero(filas),
                                filas.getObject("vigente_desde", OffsetDateTime.class).toInstant(),
                                filas.getString("modificado_por")));
                    }
                    return lista;
                },
                productoId);
    }
}
