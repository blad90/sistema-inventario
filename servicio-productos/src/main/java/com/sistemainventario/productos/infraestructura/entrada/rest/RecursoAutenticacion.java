package com.sistemainventario.productos.infraestructura.entrada.rest;

import com.sistemainventario.productos.aplicacion.puerto.entrada.IniciarSesion;
import com.sistemainventario.productos.dominio.excepcion.ValidacionException;
import com.sistemainventario.productos.infraestructura.entrada.rest.dto.RespuestaSesion;
import com.sistemainventario.productos.infraestructura.entrada.rest.dto.SolicitudSesion;
import io.smallrye.common.annotation.Blocking;
import jakarta.annotation.security.PermitAll;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/api/auth")
@Blocking
public class RecursoAutenticacion {

    private final IniciarSesion iniciarSesion;

    public RecursoAutenticacion(IniciarSesion iniciarSesion) {
        this.iniciarSesion = iniciarSesion;
    }

    @POST
    @Path("/iniciar-sesion")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    @PermitAll
    public RespuestaSesion iniciarSesion(SolicitudSesion solicitud) {
        if (solicitud == null) {
            throw new ValidacionException("El cuerpo de la petición es obligatorio");
        }
        return RespuestaSesion.de(iniciarSesion.ejecutar(solicitud.nombreUsuario(), solicitud.clave()));
    }
}
