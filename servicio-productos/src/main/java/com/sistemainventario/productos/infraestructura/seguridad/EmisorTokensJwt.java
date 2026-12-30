package com.sistemainventario.productos.infraestructura.seguridad;

import com.sistemainventario.productos.aplicacion.puerto.salida.EmisorTokens;
import com.sistemainventario.productos.aplicacion.resultado.TokenEmitido;
import com.sistemainventario.productos.dominio.modelo.Usuario;
import io.smallrye.jwt.build.Jwt;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/** Firma con RS256 (ADR-0004). El emisor y la clave privada salen de la configuración {@code smallrye.jwt.*}. */
@ApplicationScoped
public class EmisorTokensJwt implements EmisorTokens {

    private final long duracionSegundos;

    public EmisorTokensJwt(@ConfigProperty(name = "smallrye.jwt.new-token.lifespan") long duracionSegundos) {
        this.duracionSegundos = duracionSegundos;
    }

    @Override
    public TokenEmitido emitir(Usuario usuario) {
        String token = Jwt.upn(usuario.nombreUsuario())
                .subject(usuario.id().toString())
                .groups(usuario.rol().name())
                .expiresIn(duracionSegundos)
                .sign();
        return new TokenEmitido(token, duracionSegundos);
    }
}
