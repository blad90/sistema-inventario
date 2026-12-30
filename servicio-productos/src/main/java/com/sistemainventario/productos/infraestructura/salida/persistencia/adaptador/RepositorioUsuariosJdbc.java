package com.sistemainventario.productos.infraestructura.salida.persistencia.adaptador;

import com.sistemainventario.productos.aplicacion.puerto.salida.RepositorioUsuarios;
import com.sistemainventario.productos.dominio.modelo.Rol;
import com.sistemainventario.productos.dominio.modelo.Usuario;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class RepositorioUsuariosJdbc implements RepositorioUsuarios {

    private final Jdbc jdbc;

    public RepositorioUsuariosJdbc(Jdbc jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Usuario> buscarPorNombre(String nombreUsuario) {
        return jdbc.consultar(
                "SELECT id, nombre_usuario, clave_hash, rol, activo FROM usuario WHERE nombre_usuario = ?",
                filas -> filas.next()
                        ? Optional.of(new Usuario(
                                filas.getObject("id", UUID.class),
                                filas.getString("nombre_usuario"),
                                filas.getString("clave_hash"),
                                Rol.valueOf(filas.getString("rol")),
                                filas.getBoolean("activo")))
                        : Optional.empty(),
                nombreUsuario);
    }

    @Override
    public void crearSiNoExiste(Usuario u) {
        jdbc.actualizar("""
                INSERT INTO usuario (id, nombre_usuario, clave_hash, rol, activo)
                VALUES (?, ?, ?, ?, ?)
                ON CONFLICT (nombre_usuario) DO NOTHING
                """,
                u.id(), u.nombreUsuario(), u.claveHash(), u.rol().name(), u.activo());
    }
}
