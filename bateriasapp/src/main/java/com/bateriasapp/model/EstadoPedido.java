
package com.bateriasapp.model;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Máquina de estados del pedido.
 * Las reglas de comportamiento de los estados viven en un solo lugar.
 */
public enum EstadoPedido {

    COTIZADO, CONFIRMADO, PAGADO, EN_ENTREGA,
    ENTREGADO, FACTURADO, CANCELADO;

    public String getValor() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static EstadoPedido desdeValor(String valor) {
        return valueOf(valor.toUpperCase(Locale.ROOT));
    }

    /**
     * Avanza un paso en el flujo; CANCELADO solo es posible antes de ENTREGADO.
     */
    public boolean puedePasarA(EstadoPedido destino) {
        return switch (this) {
            case COTIZADO -> destino == CONFIRMADO || destino == CANCELADO;
            case CONFIRMADO -> destino == PAGADO || destino == CANCELADO;
            case PAGADO -> destino == EN_ENTREGA || destino == CANCELADO;
            case EN_ENTREGA -> destino == ENTREGADO || destino == CANCELADO;
            case ENTREGADO -> destino == FACTURADO;
            case FACTURADO, CANCELADO -> false;
        };
    }

    /**
     * ENTREGADO, FACTURADO y CANCELADO ya no admiten cambios de datos.
     */
    public boolean esModificable() {
        return this != ENTREGADO
                && this != FACTURADO
                && this != CANCELADO;
    }

    /**
     * Determina si el estado del pedido cuenta como una venta.
     */
    public boolean cuentaComoVenta() {
        return switch (this) {
            case PAGADO, EN_ENTREGA, ENTREGADO, FACTURADO -> true;
            case COTIZADO, CONFIRMADO, CANCELADO -> false;
        };
    }

    /**
     * Determina si el estado permite registrar la recepción de una batería usada.
     */
    public boolean permiteRegistrarBateriaUsada() {
        return switch (this) {
            case EN_ENTREGA, ENTREGADO, FACTURADO -> true;
            case COTIZADO, CONFIRMADO, PAGADO, CANCELADO -> false;
        };
    }

    /**
     * Retorna los valores de los estados que cuentan como ventas.
     */
    public static List<String> valoresDeEstadosDeVenta() {
        return Arrays.stream(values())
                .filter(EstadoPedido::cuentaComoVenta)
                .map(EstadoPedido::getValor)
                .toList();
    }
}
