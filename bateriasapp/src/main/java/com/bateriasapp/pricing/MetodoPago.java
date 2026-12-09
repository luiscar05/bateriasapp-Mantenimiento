package com.bateriasapp.pricing;

import java.math.BigDecimal;
import java.util.Locale;

/**
 * Método de pago y su recargo sobre el subtotal.
 * El porcentaje es BigDecimal (fracción: 0.13 = 13%) para no arrastrar errores de punto flotante.
 */
public enum MetodoPago {
    EFECTIVO("0"),
    TRANSFERENCIA("0"),
    TARJETA("0.06"),
    ADDI("0.13");

    private final BigDecimal porcentajeRecargo;

    MetodoPago(String porcentajeRecargo) {
        this.porcentajeRecargo = new BigDecimal(porcentajeRecargo);
    }

    public BigDecimal getPorcentajeRecargo() {
        return porcentajeRecargo;
    }

     /** Valor tal como se guarda en la BD (minúscula, coincide con el CHECK de la tabla pedidos). */

     public String getValor() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static MetodoPago desdeValor(String valor) {
        return valueOf(valor.toUpperCase(Locale.ROOT));
    }
}
