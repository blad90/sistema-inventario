package com.sistemainventario.productos.aplicacion.puerto.entrada;

import com.sistemainventario.productos.aplicacion.comando.UsuarioInicial;
import java.util.List;

/** Crea los usuarios iniciales que falten. No modifica los existentes. */
public interface SembrarUsuarios {

    void ejecutar(List<UsuarioInicial> usuarios);
}
