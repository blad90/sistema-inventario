package com.sistemainventario.productos.aplicacion.puerto.salida;

import com.sistemainventario.productos.dominio.modelo.Usuario;
import java.util.Optional;

public interface RepositorioUsuarios {

    Optional<Usuario> buscarPorNombre(String nombreUsuario);

    /** No hace nada si el nombre ya existe: varias instancias pueden arrancar a la vez. */
    void crearSiNoExiste(Usuario usuario);
}
