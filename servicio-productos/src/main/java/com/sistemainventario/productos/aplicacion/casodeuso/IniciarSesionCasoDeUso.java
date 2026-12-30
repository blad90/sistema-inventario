package com.sistemainventario.productos.aplicacion.casodeuso;

import com.sistemainventario.productos.aplicacion.puerto.entrada.IniciarSesion;
import com.sistemainventario.productos.aplicacion.puerto.salida.CifradorClaves;
import com.sistemainventario.productos.aplicacion.puerto.salida.EmisorTokens;
import com.sistemainventario.productos.aplicacion.puerto.salida.RepositorioUsuarios;
import com.sistemainventario.productos.aplicacion.resultado.TokenEmitido;
import com.sistemainventario.productos.dominio.excepcion.CredencialesInvalidasException;
import com.sistemainventario.productos.dominio.modelo.Usuario;
import com.sistemainventario.productos.dominio.modelo.Validaciones;

public final class IniciarSesionCasoDeUso implements IniciarSesion {

    /** bcrypt ignora lo que pase de 72 bytes; el límite también evita cifrar entradas enormes. */
    static final int CLAVE_MAXIMA = 72;

    private final RepositorioUsuarios usuarios;
    private final CifradorClaves cifrador;
    private final EmisorTokens emisor;
    private final String hashSenuelo;

    public IniciarSesionCasoDeUso(RepositorioUsuarios usuarios, CifradorClaves cifrador, EmisorTokens emisor) {
        this.usuarios = usuarios;
        this.cifrador = cifrador;
        this.emisor = emisor;
        this.hashSenuelo = cifrador.cifrar("clave-que-nadie-usa");
    }

    @Override
    public TokenEmitido ejecutar(String nombreUsuario, String clave) {
        Validaciones.textoObligatorio(nombreUsuario, "nombreUsuario", Usuario.NOMBRE_MAXIMO);
        Validaciones.textoObligatorio(clave, "clave", CLAVE_MAXIMA);
        var usuario = usuarios.buscarPorNombre(nombreUsuario).filter(Usuario::activo);
        // Se comprueba siempre un hash: si no, el tiempo de respuesta revelaría qué usuarios existen.
        boolean coincide = cifrador.coincide(clave, usuario.map(Usuario::claveHash).orElse(hashSenuelo));
        if (usuario.isEmpty() || !coincide) {
            throw new CredencialesInvalidasException();
        }
        return emisor.emitir(usuario.get());
    }
}
