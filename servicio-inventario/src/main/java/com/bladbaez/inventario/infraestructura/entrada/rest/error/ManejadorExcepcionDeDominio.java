package com.sistemainventario.inventario.infraestructura.entrada.rest.error;

import com.sistemainventario.inventario.dominio.excepcion.ExcepcionDeDominio;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class ManejadorExcepcionDeDominio implements ExceptionMapper<ExcepcionDeDominio> {

    @Override
    public Response toResponse(ExcepcionDeDominio e) {
        Problema problema = Problema.de(e);
        return Response.status(problema.status()).type(Problema.TIPO_DE_CONTENIDO).entity(problema).build();
    }
}
