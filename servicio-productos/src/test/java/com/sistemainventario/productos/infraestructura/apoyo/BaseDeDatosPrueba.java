package com.sistemainventario.productos.infraestructura.apoyo;

import com.sistemainventario.productos.aplicacion.puerto.salida.Transaccion;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.UUID;
import java.util.function.Supplier;
import javax.sql.DataSource;

/**
 * PostgreSQL real para las pruebas de los adaptadores. Trabaja en un esquema propio con nombre aleatorio y lo
 * borra al cerrar: no toca los datos existentes. Reproduce la semántica de Quarkus: dentro de
 * {@link #transaccion()}, todas las conexiones del hilo son la misma y "cerrarlas" no la cierra.
 */
public final class BaseDeDatosPrueba implements AutoCloseable {

    public static final String VARIABLE_URL = "PRUEBAS_BD_URL";

    private final String esquema = "prueba_" + UUID.randomUUID().toString().replace("-", "");
    private final ThreadLocal<Connection> enCurso = new ThreadLocal<>();

    public BaseDeDatosPrueba() {
        ejecutar("CREATE SCHEMA " + esquema);
        ejecutar(migracion("V1__crear_esquema_productos.sql"));
        ejecutar(migracion("V2__indices_de_consulta.sql"));
    }

    private static String migracion(String archivo) {
        try (var flujo = BaseDeDatosPrueba.class.getResourceAsStream("/db/migration/" + archivo)) {
            return new String(flujo.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public DataSource origen() {
        return (DataSource) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {DataSource.class},
                (proxy, metodo, args) -> {
                    if (!metodo.getName().equals("getConnection")) {
                        throw new UnsupportedOperationException(metodo.getName());
                    }
                    Connection actual = enCurso.get();
                    return actual == null ? conectar() : sinCierre(actual);
                });
    }

    public Transaccion transaccion() {
        return new Transaccion() {
            @Override
            public <T> T ejecutar(Supplier<T> trabajo) {
                try (Connection conexion = conectar()) {
                    conexion.setAutoCommit(false);
                    enCurso.set(conexion);
                    try {
                        T resultado = trabajo.get();
                        conexion.commit();
                        return resultado;
                    } catch (RuntimeException e) {
                        conexion.rollback();
                        throw e;
                    } finally {
                        enCurso.remove();
                    }
                } catch (SQLException e) {
                    throw new IllegalStateException(e);
                }
            }
        };
    }

    public void ejecutar(String sql) {
        try (var conexion = conectar(); var sentencia = conexion.createStatement()) {
            sentencia.execute(sql);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public long contar(String consulta) {
        try (var conexion = conectar();
                var sentencia = conexion.createStatement();
                var filas = sentencia.executeQuery(consulta)) {
            filas.next();
            return filas.getLong(1);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private Connection conectar() throws SQLException {
        Connection conexion = DriverManager.getConnection(System.getenv(VARIABLE_URL));
        conexion.setSchema(esquema);
        return conexion;
    }

    private static Connection sinCierre(Connection real) {
        return (Connection) Proxy.newProxyInstance(
                BaseDeDatosPrueba.class.getClassLoader(), new Class<?>[] {Connection.class},
                (proxy, metodo, args) -> {
                    if (metodo.getName().equals("close")) {
                        return null;
                    }
                    try {
                        return metodo.invoke(real, args);
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                });
    }

    @Override
    public void close() {
        ejecutar("DROP SCHEMA " + esquema + " CASCADE");
    }
}
