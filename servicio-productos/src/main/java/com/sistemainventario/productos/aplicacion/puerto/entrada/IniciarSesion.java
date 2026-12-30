package com.sistemainventario.productos.aplicacion.puerto.entrada;

import com.sistemainventario.productos.aplicacion.resultado.TokenEmitido;

public interface IniciarSesion {

    TokenEmitido ejecutar(String nombreUsuario, String clave);
}
