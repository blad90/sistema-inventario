package com.sistemainventario.productos.infraestructura.entrada.rest;

import com.sistemainventario.productos.aplicacion.puerto.entrada.ConsultarProductos;
import com.sistemainventario.productos.aplicacion.puerto.entrada.GestionarProductos;
import com.sistemainventario.productos.dominio.excepcion.ValidacionException;
import com.sistemainventario.productos.infraestructura.configuracion.ConfiguracionTasas;
import com.sistemainventario.productos.infraestructura.entrada.rest.dto.RespuestaHistorialPrecio;
import com.sistemainventario.productos.infraestructura.entrada.rest.dto.RespuestaProducto;
import com.sistemainventario.productos.infraestructura.entrada.rest.dto.RespuestaProductos;
import com.sistemainventario.productos.infraestructura.entrada.rest.dto.SolicitudActualizarProducto;
import com.sistemainventario.productos.infraestructura.entrada.rest.dto.SolicitudCrearProducto;
import com.sistemainventario.productos.infraestructura.seguridad.Roles;
import io.smallrye.common.annotation.Blocking;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import java.net.URI;
import java.util.List;
import java.util.UUID;

@Path("/api/productos")
@Produces(MediaType.APPLICATION_JSON)
@Blocking
public class RecursoProductos {

    private final GestionarProductos gestionar;
    private final ConsultarProductos consultar;
    private final ConfiguracionTasas configuracion;

    public RecursoProductos(
            GestionarProductos gestionar, ConsultarProductos consultar, ConfiguracionTasas configuracion) {
        this.gestionar = gestionar;
        this.consultar = consultar;
        this.configuracion = configuracion;
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @RolesAllowed(Roles.ADMIN)
    public Response crear(SolicitudCrearProducto solicitud, @Context SecurityContext seguridad) {
        var comando = obligatorio(solicitud).aComando(configuracion.monedaBase(), usuario(seguridad));
        var producto = gestionar.crear(comando);
        return Response.created(URI.create("/api/productos/" + producto.id()))
                .entity(RespuestaProducto.de(producto))
                .build();
    }

    @GET
    @RolesAllowed({Roles.ADMIN, Roles.USUARIO})
    public RespuestaProductos listar(
            @QueryParam("categoria") String categoria,
            @QueryParam("moneda") String moneda,
            @QueryParam("pagina") @DefaultValue("0") int pagina,
            @QueryParam("tamano") @DefaultValue("20") int tamano) {
        return RespuestaProductos.de(consultar.listar(categoria, moneda, pagina, tamano));
    }

    @GET
    @Path("/{id}")
    @RolesAllowed({Roles.ADMIN, Roles.USUARIO})
    public RespuestaProducto obtener(@PathParam("id") UUID id, @QueryParam("moneda") String moneda) {
        return RespuestaProducto.de(consultar.obtener(id, moneda));
    }

    @PUT
    @Path("/{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    @RolesAllowed(Roles.ADMIN)
    public RespuestaProducto actualizar(
            @PathParam("id") UUID id, SolicitudActualizarProducto solicitud, @Context SecurityContext seguridad) {
        return RespuestaProducto.de(gestionar.actualizar(obligatorio(solicitud).aComando(id, usuario(seguridad))));
    }

    @DELETE
    @Path("/{id}")
    @RolesAllowed(Roles.ADMIN)
    public void eliminar(@PathParam("id") UUID id) {
        gestionar.eliminar(id);
    }

    @GET
    @Path("/{id}/historial-precios")
    @RolesAllowed({Roles.ADMIN, Roles.USUARIO})
    public List<RespuestaHistorialPrecio> historialPrecios(
            @PathParam("id") UUID id, @QueryParam("moneda") String moneda) {
        return consultar.historialPrecios(id, moneda).stream().map(RespuestaHistorialPrecio::de).toList();
    }

    private static <T> T obligatorio(T cuerpo) {
        if (cuerpo == null) {
            throw new ValidacionException("El cuerpo de la petición es obligatorio");
        }
        return cuerpo;
    }

    private static String usuario(SecurityContext seguridad) {
        return seguridad.getUserPrincipal().getName();
    }
}
