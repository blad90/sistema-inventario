package com.sistemainventario.productos.aplicacion.puerto.salida;

import com.sistemainventario.productos.dominio.modelo.TablaTasas;

public interface ProveedorTasas {

    /** Tasas vigentes. Lanza {@link DependenciaNoDisponibleException} si no hay ninguna tabla utilizable. */
    TablaTasas obtener();
}
