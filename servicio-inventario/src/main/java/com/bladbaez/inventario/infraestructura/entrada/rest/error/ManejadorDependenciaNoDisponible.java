package com.sistemainventario.inventario.infraestructura.entrada.rest.error;

import com.sistemainventario.inventario.aplicacion.puerto.salida.DependenciaNoDisponibleException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/** 503: el cliente puede reintentar. El detalle técnico va al log, no a la respuesta. */
@Provider
public class ManejadorDependenciaNoDisponible implements ExceptionMapper<DependenciaNoDisponibleException> {

    private static final System.Logger LOG = System.getLogger(ManejadorDependenciaNoDisponible.class.getName());

    @Override
    public Response toResponse(DependenciaNoDisponibleException e) {
        LOG.log(System.Logger.Level.ERROR, "Dependencia no disponible", e);
        return Response.status(503)
                .header("Retry-After", 5)
                .type(Problema.TIPO_DE_CONTENIDO)
                .entity(Problema.de(503, "Servicio no disponible", "Vuelva a intentarlo en unos segundos"))
                .build();
    }
}
