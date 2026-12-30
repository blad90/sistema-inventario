package com.sistemainventario.productos.aplicacion.casodeuso;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sistemainventario.productos.aplicacion.comando.UsuarioInicial;
import com.sistemainventario.productos.aplicacion.puerto.salida.CifradorClaves;
import com.sistemainventario.productos.aplicacion.puerto.salida.RepositorioUsuarios;
import com.sistemainventario.productos.aplicacion.resultado.TokenEmitido;
import com.sistemainventario.productos.dominio.excepcion.CredencialesInvalidasException;
import com.sistemainventario.productos.dominio.excepcion.ValidacionException;
import com.sistemainventario.productos.dominio.modelo.Rol;
import com.sistemainventario.productos.dominio.modelo.Usuario;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SesionCasoDeUsoTest {

    private final Map<String, Usuario> usuarios = new HashMap<>();
    private int cifrados;
    private int comparaciones;

    private final RepositorioUsuarios repositorio = new RepositorioUsuarios() {
        @Override
        public Optional<Usuario> buscarPorNombre(String nombre) {
            return Optional.ofNullable(usuarios.get(nombre));
        }

        @Override
        public void crearSiNoExiste(Usuario u) {
            usuarios.putIfAbsent(u.nombreUsuario(), u);
        }
    };
    private final CifradorClaves cifrador = new CifradorClaves() {
        @Override
        public String cifrar(String clave) {
            cifrados++;
            return "hash:" + clave;
        }

        @Override
        public boolean coincide(String clave, String hash) {
            comparaciones++;
            return hash.equals("hash:" + clave);
        }
    };
    private final SembrarUsuariosCasoDeUso sembrar =
            new SembrarUsuariosCasoDeUso(repositorio, cifrador, UUID::randomUUID);
    private IniciarSesionCasoDeUso sesion;

    @BeforeEach
    void preparar() {
        sembrar.ejecutar(List.of(new UsuarioInicial("admin", "secreta", Rol.ADMIN)));
        sesion = new IniciarSesionCasoDeUso(
                repositorio, cifrador, u -> new TokenEmitido(u.nombreUsuario() + "/" + u.rol(), 60));
    }

    @Test
    @DisplayName("Con credenciales correctas emite un token para ese usuario y rol")
    void correcta() {
        assertThat(sesion.ejecutar("admin", "secreta").token()).isEqualTo("admin/ADMIN");
    }

    @Test
    @DisplayName("Clave errónea y usuario inexistente son indistinguibles, también en trabajo realizado")
    void incorrecta() {
        assertThatThrownBy(() -> sesion.ejecutar("admin", "otra")).isInstanceOf(CredencialesInvalidasException.class);
        assertThatThrownBy(() -> sesion.ejecutar("nadie", "otra")).isInstanceOf(CredencialesInvalidasException.class);
        assertThat(comparaciones).isEqualTo(2);
    }

    @Test
    @DisplayName("El hash señuelo no permite entrar sin usuario")
    void senuelo() {
        assertThatThrownBy(() -> sesion.ejecutar("nadie", "clave-que-nadie-usa"))
                .isInstanceOf(CredencialesInvalidasException.class);
    }

    @Test
    @DisplayName("Un usuario inactivo no puede entrar")
    void inactivo() {
        usuarios.put("ex", new Usuario(UUID.randomUUID(), "ex", "hash:x", Rol.USUARIO, false));

        assertThatThrownBy(() -> sesion.ejecutar("ex", "x")).isInstanceOf(CredencialesInvalidasException.class);
    }

    @Test
    @DisplayName("Rechaza credenciales vacías o demasiado largas")
    void invalidas() {
        assertThatThrownBy(() -> sesion.ejecutar(null, "x")).isInstanceOf(ValidacionException.class);
        assertThatThrownBy(() -> sesion.ejecutar("admin", "x".repeat(73))).isInstanceOf(ValidacionException.class);
    }

    @Test
    @DisplayName("Sembrar de nuevo no cambia la clave existente ni vuelve a cifrar")
    void sembrarDosVeces() {
        int antes = cifrados;
        sembrar.ejecutar(List.of(new UsuarioInicial("admin", "nueva", Rol.ADMIN)));

        assertThat(usuarios.get("admin").claveHash()).isEqualTo("hash:secreta");
        assertThat(cifrados).isEqualTo(antes);
    }

    @Test
    @DisplayName("Las claves y los tokens no aparecen en toString")
    void sinSecretosEnLogs() {
        assertThat(new UsuarioInicial("a", "secreta", Rol.ADMIN).toString()).doesNotContain("secreta");
        assertThat(usuarios.get("admin").toString()).doesNotContain("hash");
        assertThat(new TokenEmitido("abc", 1).toString()).doesNotContain("abc");
    }
}
