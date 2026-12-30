package com.sistemainventario.productos.infraestructura.seguridad;

import com.sistemainventario.productos.aplicacion.comando.UsuarioInicial;
import com.sistemainventario.productos.aplicacion.puerto.entrada.SembrarUsuarios;
import com.sistemainventario.productos.dominio.modelo.Rol;
import com.sistemainventario.productos.infraestructura.configuracion.ConfiguracionUsuarios;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import java.util.List;

/** Al arrancar, después de las migraciones, crea los usuarios iniciales que falten. */
@ApplicationScoped
public class ArranqueUsuarios {

    private final SembrarUsuarios sembrarUsuarios;
    private final ConfiguracionUsuarios configuracion;

    public ArranqueUsuarios(SembrarUsuarios sembrarUsuarios, ConfiguracionUsuarios configuracion) {
        this.sembrarUsuarios = sembrarUsuarios;
        this.configuracion = configuracion;
    }

    void alArrancar(@Observes StartupEvent evento) {
        var admin = configuracion.admin();
        var basico = configuracion.basico();
        sembrarUsuarios.ejecutar(List.of(
                new UsuarioInicial(admin.nombre(), admin.clave(), Rol.ADMIN),
                new UsuarioInicial(basico.nombre(), basico.clave(), Rol.USUARIO)));
    }
}
