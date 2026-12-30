package com.sistemainventario.inventario.infraestructura.entrada.rest.dto;

import static com.sistemainventario.inventario.dominio.modelo.Validaciones.noNulo;

import com.sistemainventario.inventario.aplicacion.comando.ComandoRegistrarMovimiento;
import com.sistemainventario.inventario.dominio.excepcion.ValidacionException;
import com.sistemainventario.inventario.dominio.modelo.TipoMovimiento;
import java.util.UUID;

/** Cuerpo de la petición. Las reglas viven en el comando y el dominio; aquí solo se convierte el formato. */
public record SolicitudMovimiento(String tipo, Long cantidad, String motivo) {

    public ComandoRegistrarMovimiento aComando(UUID productoId, String usuario) {
        return new ComandoRegistrarMovimiento(
                productoId, tipoMovimiento(), noNulo(cantidad, "cantidad"), motivo, usuario);
    }

    private TipoMovimiento tipoMovimiento() {
        try {
            return TipoMovimiento.valueOf(noNulo(tipo, "tipo"));
        } catch (IllegalArgumentException e) {
            throw new ValidacionException("'tipo' debe ser ENTRADA o SALIDA");
        }
    }
}
