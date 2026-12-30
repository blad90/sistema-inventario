package com.sistemainventario.inventario.aplicacion.puerto.entrada;

import com.sistemainventario.inventario.aplicacion.comando.ComandoRegistrarMovimiento;
import com.sistemainventario.inventario.aplicacion.resultado.ResultadoMovimiento;

/** Registra una entrada o salida de stock. Es la única vía de modificación del stock. */
public interface RegistrarMovimiento {

    ResultadoMovimiento ejecutar(ComandoRegistrarMovimiento comando);
}
