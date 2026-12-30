package com.sistemainventario.productos.aplicacion.casodeuso;

import com.sistemainventario.productos.aplicacion.comando.UsuarioInicial;
import com.sistemainventario.productos.aplicacion.puerto.entrada.SembrarUsuarios;
import com.sistemainventario.productos.aplicacion.puerto.salida.CifradorClaves;
import com.sistemainventario.productos.aplicacion.puerto.salida.GeneradorIdentificadores;
import com.sistemainventario.productos.aplicacion.puerto.salida.RepositorioUsuarios;
import com.sistemainventario.productos.dominio.modelo.Usuario;
import com.sistemainventario.productos.dominio.modelo.Validaciones;
import java.util.List;

public final class SembrarUsuariosCasoDeUso implements SembrarUsuarios {

    private final RepositorioUsuarios usuarios;
    private final CifradorClaves cifrador;
    private final GeneradorIdentificadores ids;

    public SembrarUsuariosCasoDeUso(
            RepositorioUsuarios usuarios, CifradorClaves cifrador, GeneradorIdentificadores ids) {
        this.usuarios = usuarios;
        this.cifrador = cifrador;
        this.ids = ids;
    }

    @Override
    public void ejecutar(List<UsuarioInicial> iniciales) {
        for (var u : iniciales) {
            Validaciones.textoObligatorio(u.clave(), "clave", IniciarSesionCasoDeUso.CLAVE_MAXIMA);
            if (usuarios.buscarPorNombre(u.nombre()).isEmpty()) { // evita cifrar en cada arranque
                usuarios.crearSiNoExiste(
                        new Usuario(ids.nuevo(), u.nombre(), cifrador.cifrar(u.clave()), u.rol(), true));
            }
        }
    }
}
