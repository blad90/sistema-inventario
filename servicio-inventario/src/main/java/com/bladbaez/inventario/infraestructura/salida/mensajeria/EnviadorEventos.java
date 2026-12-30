package com.sistemainventario.inventario.infraestructura.salida.mensajeria;

/** Envío síncrono al broker: retorna solo cuando el broker confirmó el mensaje; si no, lanza una excepción. */
public interface EnviadorEventos {

    void enviar(String topico, String clave, String carga);
}
