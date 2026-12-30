package com.sistemainventario.inventario.infraestructura.entrada.rest;

import com.sistemainventario.inventario.aplicacion.puerto.entrada.ConsultarMovimientos;
import com.sistemainventario.inventario.aplicacion.puerto.entrada.ConsultarStock;
import com.sistemainventario.inventario.aplicacion.puerto.entrada.RegistrarMovimiento;
import com.sistemainventario.inventario.dominio.excepcion.ValidacionException;
import com.sistemainventario.inventario.infraestructura.entrada.rest.dto.RespuestaMovimiento;
import com.sistemainventario.inventario.infraestructura.entrada.rest.dto.RespuestaMovimientos;
import com.sistemainventario.inventario.infraestructura.entrada.rest.dto.RespuestaStock;
import com.sistemainventario.inventario.infraestructura.entrada.rest.dto.SolicitudMovimiento;
import com.sistemainventario.inventario.infraestructura.seguridad.Roles;
import io.smallrye.common.annotation.Blocking;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import java.util.UUID;

@Path("/api/inventario/{productoId}")
@Produces(MediaType.APPLICATION_JSON)
@Blocking
public class RecursoInventario {

    private final RegistrarMovimiento registrarMovimiento;
    private final ConsultarStock consultarStock;
    private final ConsultarMovimientos consultarMovimientos;

    public RecursoInventario(
            RegistrarMovimiento registrarMovimiento,
            ConsultarStock consultarStock,
            ConsultarMovimientos consultarMovimientos) {
        this.registrarMovimiento = registrarMovimiento;
        this.consultarStock = consultarStock;
        this.consultarMovimientos = consultarMovimientos;
    }

    @POST
    @Path("/movimientos")
    @Consumes(MediaType.APPLICATION_JSON)
    @RolesAllowed(Roles.ADMIN)
    public Response registrar(
            @PathParam("productoId") UUID productoId,
            SolicitudMovimiento solicitud,
            @Context SecurityContext seguridad) {
        if (solicitud == null) {
            throw new ValidacionException("El cuerpo de la petición es obligatorio");
        }
        // El usuario sale del token, nunca del cuerpo: el historial es un registro de auditoría.
        var comando = solicitud.aComando(productoId, seguridad.getUserPrincipal().getName());
        var resultado = registrarMovimiento.ejecutar(comando);
        return Response.status(Response.Status.CREATED).entity(RespuestaMovimiento.de(resultado)).build();
    }

    @GET
    @Path("/stock")
    @RolesAllowed({Roles.ADMIN, Roles.USUARIO})
    public RespuestaStock stock(@PathParam("productoId") UUID productoId) {
        return RespuestaStock.de(consultarStock.ejecutar(productoId));
    }

    @GET
    @Path("/movimientos")
    @RolesAllowed({Roles.ADMIN, Roles.USUARIO})
    public RespuestaMovimientos movimientos(
            @PathParam("productoId") UUID productoId,
            @QueryParam("pagina") @DefaultValue("0") int pagina,
            @QueryParam("tamano") @DefaultValue("20") int tamano) {
        return RespuestaMovimientos.de(consultarMovimientos.ejecutar(productoId, pagina, tamano));
    }
}
