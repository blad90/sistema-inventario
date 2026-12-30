package com.sistemainventario.inventario.aplicacion.puerto.entrada;

import com.sistemainventario.inventario.aplicacion.resultado.ResultadoStock;
import java.util.UUID;

public interface ConsultarStock {

    ResultadoStock ejecutar(UUID productoId);
}
