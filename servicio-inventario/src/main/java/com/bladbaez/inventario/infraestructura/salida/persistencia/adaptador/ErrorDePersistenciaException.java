package com.sistemainventario.inventario.infraestructura.salida.persistencia.adaptador;

import java.sql.SQLException;

/** Error de base de datos NO transitorio (restricción violada, SQL inválido...): reintentar no lo arregla. */
public class ErrorDePersistenciaException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String estadoSql;

    public ErrorDePersistenciaException(SQLException causa) {
        super("Error de persistencia (SQLSTATE " + causa.getSQLState() + ")", causa);
        this.estadoSql = causa.getSQLState();
    }

    public String estadoSql() {
        return estadoSql;
    }
}
