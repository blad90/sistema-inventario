package com.sistemainventario.productos.aplicacion.puerto.salida;

public interface CifradorClaves {

    String cifrar(String clave);

    boolean coincide(String clave, String hash);
}
