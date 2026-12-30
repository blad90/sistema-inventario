package com.sistemainventario.inventario.aplicacion.comando;

import static com.sistemainventario.inventario.dominio.modelo.Validaciones.noNulo;
import static com.sistemainventario.inventario.dominio.modelo.Validaciones.positivo;
import static com.sistemainventario.inventario.dominio.modelo.Validaciones.textoObligatorio;
import static com.sistemainventario.inventario.dominio.modelo.Validaciones.textoOpcional;

import com.sistemainventario.inventario.dominio.modelo.MovimientoInventario;
import com.sistemainventario.inventario.dominio.modelo.TipoMovimiento;
import java.util.UUID;

/** Solicitud de entrada o salida de stock. {@code usuario} proviene del JWT, nunca del cuerpo de la petición. */
public record ComandoRegistrarMovimiento(
        UUID productoId, TipoMovimiento tipo, long cantidad, String motivo, String usuario) {

    public ComandoRegistrarMovimiento {
        noNulo(productoId, "productoId");
        noNulo(tipo, "tipo");
        positivo(cantidad, "cantidad");
        textoOpcional(motivo, "motivo", MovimientoInventario.MOTIVO_MAXIMO);
        textoObligatorio(usuario, "usuario", MovimientoInventario.USUARIO_MAXIMO);
    }
}
