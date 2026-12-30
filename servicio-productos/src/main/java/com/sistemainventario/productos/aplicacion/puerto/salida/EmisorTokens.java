package com.sistemainventario.productos.aplicacion.puerto.salida;

import com.sistemainventario.productos.aplicacion.resultado.TokenEmitido;
import com.sistemainventario.productos.dominio.modelo.Usuario;

public interface EmisorTokens {

    TokenEmitido emitir(Usuario usuario);
}
