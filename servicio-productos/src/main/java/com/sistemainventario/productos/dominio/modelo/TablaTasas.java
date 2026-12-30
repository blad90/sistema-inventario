package com.sistemainventario.productos.dominio.modelo;

import static com.sistemainventario.productos.dominio.modelo.Validaciones.noNulo;

import com.sistemainventario.productos.dominio.excepcion.ValidacionException;
import java.math.BigDecimal;
import java.math.MathContext;
import java.time.Instant;
import java.util.Map;

/**
 * Tasas de una moneda base hacia las demás. Con una sola tabla se convierte entre cualquier par de monedas
 * (origen → base → destino), así que basta con una petición al proveedor y una entrada en caché.
 *
 * @param actualizadaEn fecha de las tasas según el proveedor
 */
public record TablaTasas(String base, Map<String, BigDecimal> tasas, Instant actualizadaEn) {

    public TablaTasas {
        noNulo(base, "base");
        tasas = Map.copyOf(tasas);
        noNulo(actualizadaEn, "actualizadaEn");
    }

    public Dinero convertir(Dinero origen, String destino) {
        BigDecimal monto = origen.monto()
                .multiply(tasa(destino))
                .divide(tasa(origen.moneda()), MathContext.DECIMAL128); // se redondea una sola vez, al final
        return Dinero.redondeado(monto, destino);
    }

    private BigDecimal tasa(String moneda) {
        if (moneda.equals(base)) {
            return BigDecimal.ONE;
        }
        BigDecimal tasa = tasas.get(moneda);
        if (tasa == null || tasa.signum() <= 0) {
            throw new ValidacionException("No hay tasa de cambio disponible para " + moneda);
        }
        return tasa;
    }
}
