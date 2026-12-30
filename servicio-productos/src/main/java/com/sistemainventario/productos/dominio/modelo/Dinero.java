package com.sistemainventario.productos.dominio.modelo;

import com.sistemainventario.productos.dominio.excepcion.ValidacionException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;

/**
 * Monto en una moneda ISO 4217. La escala es siempre la de la moneda (2 en USD, 0 en JPY), así que dos montos
 * iguales son iguales también según {@code equals}.
 */
public record Dinero(BigDecimal monto, String moneda) {

    /** Enteros que admite la columna NUMERIC(19,4). */
    private static final int ENTEROS_MAXIMOS = 15;
    private static final int DECIMALES_MAXIMOS = 4;

    public Dinero {
        Validaciones.noNulo(monto, "precio");
        int decimales = decimalesDe(moneda);
        // Los límites se comprueban antes de cambiar la escala: 1e999999999 agotaría la memoria al expandirse.
        if (monto.signum() < 0) {
            throw new ValidacionException("'precio' no puede ser negativo");
        }
        if ((long) monto.precision() - monto.scale() > ENTEROS_MAXIMOS || monto.scale() > 100) {
            throw new ValidacionException("'precio' está fuera del rango admitido");
        }
        try {
            monto = monto.setScale(decimales, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new ValidacionException("'precio' admite como máximo %d decimales en %s".formatted(decimales, moneda));
        }
    }

    /** Crea un monto redondeando (HALF_UP) a los decimales de la moneda. Solo para resultados de cálculo. */
    public static Dinero redondeado(BigDecimal monto, String moneda) {
        return new Dinero(monto.setScale(decimalesDe(moneda), RoundingMode.HALF_UP), moneda);
    }

    /** Comprueba que el código sea ISO 4217 y se use para precios (descarta oro, fondos, códigos de prueba...). */
    public static String monedaValida(String codigo) {
        decimalesDe(codigo);
        return codigo;
    }

    private static int decimalesDe(String codigo) {
        Validaciones.noNulo(codigo, "moneda");
        try {
            int decimales = Currency.getInstance(codigo).getDefaultFractionDigits();
            if (decimales >= 0 && decimales <= DECIMALES_MAXIMOS) {
                return decimales;
            }
        } catch (IllegalArgumentException e) {
            // código inexistente: se informa abajo
        }
        throw new ValidacionException("'moneda' debe ser un código ISO 4217 válido (por ejemplo, USD o DOP)");
    }
}
