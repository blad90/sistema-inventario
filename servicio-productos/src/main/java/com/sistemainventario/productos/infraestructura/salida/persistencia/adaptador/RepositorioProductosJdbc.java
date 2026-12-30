package com.sistemainventario.productos.infraestructura.salida.persistencia.adaptador;

import com.sistemainventario.productos.aplicacion.puerto.salida.LectorProductos;
import com.sistemainventario.productos.aplicacion.puerto.salida.RepositorioProductos;
import com.sistemainventario.productos.aplicacion.resultado.Pagina;
import com.sistemainventario.productos.dominio.excepcion.SkuDuplicadoException;
import com.sistemainventario.productos.dominio.modelo.Dinero;
import com.sistemainventario.productos.dominio.modelo.Producto;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Sin anotación CDI: lo publica {@code Ensamblaje}, porque como lector va decorado con la caché. */
public class RepositorioProductosJdbc implements RepositorioProductos, LectorProductos {

    private static final String CLAVE_DUPLICADA = "23505";
    private static final String COLUMNAS =
            "id, sku, nombre, descripcion, precio, moneda, categoria, activo, version, creado_en, actualizado_en";

    private final Jdbc jdbc;

    public RepositorioProductosJdbc(Jdbc jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void crear(Producto p) {
        try {
            jdbc.actualizar("INSERT INTO producto (" + COLUMNAS + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    p.id(), p.sku(), p.nombre(), p.descripcion(), p.precio().monto(), p.precio().moneda(),
                    p.categoria(), p.activo(), p.version(), p.creadoEn().atOffset(ZoneOffset.UTC),
                    p.actualizadoEn().atOffset(ZoneOffset.UTC));
        } catch (ErrorDePersistenciaException e) {
            if (CLAVE_DUPLICADA.equals(e.estadoSql())) {
                throw new SkuDuplicadoException(p.sku());
            }
            throw e;
        }
    }

    @Override
    public Optional<Producto> buscarActivoParaModificar(UUID id) {
        return uno("SELECT " + COLUMNAS + " FROM producto WHERE id = ? AND activo FOR UPDATE", id);
    }

    @Override
    public void actualizar(Producto p) {
        jdbc.actualizar("""
                UPDATE producto
                   SET nombre = ?, descripcion = ?, precio = ?, moneda = ?, categoria = ?, activo = ?, version = ?,
                       actualizado_en = ?
                 WHERE id = ?
                """,
                p.nombre(), p.descripcion(), p.precio().monto(), p.precio().moneda(), p.categoria(), p.activo(),
                p.version(), p.actualizadoEn().atOffset(ZoneOffset.UTC), p.id());
    }

    @Override
    public boolean existe(UUID id) {
        return jdbc.consultar("SELECT 1 FROM producto WHERE id = ?", ResultSet::next, id);
    }

    @Override
    public Optional<Producto> buscarActivo(UUID id) {
        return uno("SELECT " + COLUMNAS + " FROM producto WHERE id = ? AND activo", id);
    }

    @Override
    public Pagina<Producto> listar(String categoria, int pagina, int tamano) {
        String filtro = " FROM producto WHERE activo";
        List<Object> parametros = new ArrayList<>();
        if (categoria != null) {
            filtro += " AND lower(categoria) = lower(?)";
            parametros.add(categoria);
        }
        long total = jdbc.consultar("SELECT count(*)" + filtro, filas -> {
            filas.next();
            return filas.getLong(1);
        }, parametros.toArray());
        parametros.add(tamano);
        parametros.add((long) pagina * tamano);
        List<Producto> elementos = jdbc.consultar(
                "SELECT " + COLUMNAS + filtro + " ORDER BY lower(nombre), id LIMIT ? OFFSET ?",
                filas -> {
                    List<Producto> lista = new ArrayList<>();
                    while (filas.next()) {
                        lista.add(leer(filas));
                    }
                    return lista;
                },
                parametros.toArray());
        return new Pagina<>(elementos, pagina, tamano, total);
    }

    private Optional<Producto> uno(String sql, UUID id) {
        return jdbc.consultar(sql, filas -> filas.next() ? Optional.of(leer(filas)) : Optional.empty(), id);
    }

    private static Producto leer(ResultSet f) throws SQLException {
        return new Producto(
                f.getObject("id", UUID.class),
                f.getString("sku"),
                f.getString("nombre"),
                f.getString("descripcion"),
                dinero(f),
                f.getString("categoria"),
                f.getBoolean("activo"),
                f.getLong("version"),
                f.getObject("creado_en", OffsetDateTime.class).toInstant(),
                f.getObject("actualizado_en", OffsetDateTime.class).toInstant());
    }

    static Dinero dinero(ResultSet f) throws SQLException {
        return new Dinero(f.getBigDecimal("precio"), f.getString("moneda"));
    }
}
