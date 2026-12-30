package com.sistemainventario.inventario.infraestructura.entrada.mensajeria;

import com.sistemainventario.inventario.aplicacion.puerto.salida.DependenciaNoDisponibleException;
import java.time.Duration;

/**
 * Reintentos con espera exponencial:
 * <ul>
 *   <li>mensaje inválido: ninguno, se propaga de inmediato;
 *   <li>dependencia no disponible: sin límite, porque el mensaje es correcto y no debe acabar en la DLQ;
 *   <li>cualquier otro fallo: hasta {@code intentosMaximos}, y se propaga.
 * </ul>
 */
public final class PoliticaReintentos {

    private static final System.Logger LOG = System.getLogger(PoliticaReintentos.class.getName());

    /** Pausa entre intentos; se sustituye en las pruebas. */
    @FunctionalInterface
    public interface Pausa {
        void esperar(Duration duracion) throws InterruptedException;
    }

    private final int intentosMaximos;
    private final Duration esperaInicial;
    private final Duration esperaMaxima;
    private final Pausa pausa;

    public PoliticaReintentos(int intentosMaximos, Duration esperaInicial, Duration esperaMaxima, Pausa pausa) {
        this.intentosMaximos = intentosMaximos;
        this.esperaInicial = esperaInicial;
        this.esperaMaxima = esperaMaxima;
        this.pausa = pausa;
    }

    /** Lanza {@link InterruptedException} si el servicio se detiene durante una espera. */
    public void ejecutar(Runnable trabajo) throws InterruptedException {
        int fallosNoTransitorios = 0;
        Duration espera = esperaInicial;
        while (true) {
            try {
                trabajo.run();
                return;
            } catch (MensajeInvalidoException e) {
                throw e;
            } catch (DependenciaNoDisponibleException e) {
                LOG.log(System.Logger.Level.WARNING, "Dependencia no disponible; reintento en " + espera, e);
            } catch (RuntimeException e) {
                fallosNoTransitorios++;
                if (fallosNoTransitorios >= intentosMaximos) {
                    throw e;
                }
                LOG.log(System.Logger.Level.WARNING, "Intento " + fallosNoTransitorios + " fallido: " + e.getMessage());
            }
            pausa.esperar(espera);
            Duration doble = espera.multipliedBy(2);
            espera = doble.compareTo(esperaMaxima) > 0 ? esperaMaxima : doble;
        }
    }
}
