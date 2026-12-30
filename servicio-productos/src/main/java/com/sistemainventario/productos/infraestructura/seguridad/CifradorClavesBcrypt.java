package com.sistemainventario.productos.infraestructura.seguridad;

import com.sistemainventario.productos.aplicacion.puerto.salida.CifradorClaves;
import io.quarkus.elytron.security.common.BcryptUtil;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class CifradorClavesBcrypt implements CifradorClaves {

    @Override
    public String cifrar(String clave) {
        return BcryptUtil.bcryptHash(clave);
    }

    @Override
    public boolean coincide(String clave, String hash) {
        return BcryptUtil.matches(clave, hash);
    }
}
