package com.sistemainventario.inventario.infraestructura.salida.persistencia.adaptador;

import com.sistemainventario.inventario.aplicacion.puerto.salida.DependenciaNoDisponibleException;
import jakarta.enterprise.context.ApplicationScoped;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLRecoverableException;
import java.sql.SQLTransientException;
import javax.sql.DataSource;

/**
 * Acceso JDBC mínimo. Dentro de una transacción, el pool entrega siempre la conexión asociada a ella, de modo
 * que "cerrar" la conexión aquí no confirma ni revierte nada.
 */
@ApplicationScoped
public class Jdbc {

    /** Lee el resultado completo de una consulta. */
    @FunctionalInterface
    public interface Lector<T> {
        T leer(ResultSet filas) throws SQLException;
    }

    private final DataSource origen;

    public Jdbc(DataSource origen) {
        this.origen = origen;
    }

    public <T> T consultar(String sql, Lector<T> lector, Object... parametros) {
        try (var conexion = origen.getConnection();
                var sentencia = conexion.prepareStatement(sql)) {
            asignar(sentencia, parametros);
            try (var filas = sentencia.executeQuery()) {
                return lector.leer(filas);
            }
        } catch (SQLException e) {
            throw traducir(e);
        }
    }

    /** Ejecuta una escritura y devuelve el número de filas afectadas. */
    public int actualizar(String sql, Object... parametros) {
        try (var conexion = origen.getConnection();
                var sentencia = conexion.prepareStatement(sql)) {
            asignar(sentencia, parametros);
            return sentencia.executeUpdate();
        } catch (SQLException e) {
            throw traducir(e);
        }
    }

    private static void asignar(PreparedStatement sentencia, Object... parametros) throws SQLException {
        for (int i = 0; i < parametros.length; i++) {
            sentencia.setObject(i + 1, parametros[i]);
        }
    }

    static RuntimeException traducir(SQLException e) {
        return esTransitorio(e)
                ? new DependenciaNoDisponibleException("Base de datos no disponible temporalmente", e)
                : new ErrorDePersistenciaException(e);
    }

    /**
     * Clases SQLSTATE transitorias: 08 (conexión), 40 (serialización e interbloqueo), 53 (recursos agotados) y
     * 57 (intervención del operador, p. ej. reinicio). Sin SQLSTATE, el fallo es del pool, no de la sentencia.
     */
    private static boolean esTransitorio(SQLException e) {
        if (e instanceof SQLTransientException || e instanceof SQLRecoverableException) {
            return true;
        }
        String estado = e.getSQLState();
        return estado == null || estado.startsWith("08") || estado.startsWith("40")
                || estado.startsWith("53") || estado.startsWith("57");
    }
}
