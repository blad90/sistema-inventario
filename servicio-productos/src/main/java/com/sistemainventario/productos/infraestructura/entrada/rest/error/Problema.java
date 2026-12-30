package com.sistemainventario.productos.infraestructura.entrada.rest.error;

import com.sistemainventario.productos.dominio.excepcion.CredencialesInvalidasException;
import com.sistemainventario.productos.dominio.excepcion.ExcepcionDeDominio;
import com.sistemainventario.productos.dominio.excepcion.ProductoNoEncontradoException;
import com.sistemainventario.productos.dominio.excepcion.SkuDuplicadoException;
import com.sistemainventario.productos.dominio.excepcion.ValidacionException;

/** Cuerpo de error según RFC 9457 ({@code application/problem+json}). */
public record Problema(String type, String title, int status, String detail) {

    public static final String TIPO_DE_CONTENIDO = "application/problem+json";

    public static Problema de(int estado, String titulo, String detalle) {
        return new Problema("about:blank", titulo, estado, detalle);
    }

    public static Problema de(ExcepcionDeDominio e) {
        if (e instanceof ValidacionException) {
            return de(400, "Solicitud inválida", e.getMessage());
        }
        if (e instanceof CredencialesInvalidasException) {
            return de(401, "Credenciales inválidas", e.getMessage());
        }
        if (e instanceof ProductoNoEncontradoException) {
            return de(404, "Producto no encontrado", e.getMessage());
        }
        if (e instanceof SkuDuplicadoException) {
            return de(409, "SKU duplicado", e.getMessage());
        }
        return de(422, "Operación no permitida", e.getMessage());
    }
}
