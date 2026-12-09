package com.bateriasapp.service;

import com.bateriasapp.dto.BateriaUsadaResponse;
import com.bateriasapp.dto.PedidosPorEstadoResponse;
import com.bateriasapp.dto.ReporteVentasResponse;
import com.bateriasapp.dto.VentasPorMetodoPagoResponse;
import com.bateriasapp.exception.SolicitudInvalidaException;
import com.bateriasapp.model.EstadoPedido;
import com.bateriasapp.pricing.MetodoPago;
import com.bateriasapp.repository.PedidoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class ReporteService {

    /** Una venta cuenta desde que el pedido está pagado; cotizados, confirmados y cancelados no suman. */
    private static final List<String> ESTADOS_DE_VENTA = List.of(
            EstadoPedido.PAGADO.getValor(),
            EstadoPedido.EN_ENTREGA.getValor(),
            EstadoPedido.ENTREGADO.getValor(),
            EstadoPedido.FACTURADO.getValor());

     // Posición de cada columna en las filas Object[] que devuelven las consultas de PedidoRepository.
    private static final int COL_METODO_PAGO = 0;
    private static final int COL_CANTIDAD_VENTAS = 1;
    private static final int COL_TOTAL_VENTAS = 2;
    private static final int COL_ESTADO = 0;
    private static final int COL_CANTIDAD_PEDIDOS = 1;

    private final PedidoRepository pedidoRepository;
    private final BateriaUsadaService bateriaUsadaService;

    public ReporteService(PedidoRepository pedidoRepository, BateriaUsadaService bateriaUsadaService) {
        this.pedidoRepository = pedidoRepository;
        this.bateriaUsadaService = bateriaUsadaService;
    }

    /** Rango por fecha de creación del pedido (la tabla no guarda fecha de pago); "hasta" es inclusive. */
    @Transactional(readOnly = true)
    public ReporteVentasResponse ventas(LocalDate desde, LocalDate hasta) {
        if (desde.isAfter(hasta)) {
            throw new SolicitudInvalidaException("'desde' no puede ser posterior a 'hasta'");
        }
        List<Object[]> filas = pedidoRepository.resumirVentasPorMetodoPago(
                desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay(), ESTADOS_DE_VENTA);

        Map<String, Object[]> filasPorMetodo = indexarPorMetodoPago(filas);

        List<VentasPorMetodoPagoResponse> porMetodoPago = new ArrayList<>();
        long totalPedidos = 0;
        BigDecimal totalVentas = BigDecimal.ZERO;
        for (MetodoPago metodoPago : MetodoPago.values()) {
            VentasPorMetodoPagoResponse linea = lineaDeVentas(metodoPago, filasPorMetodo.get(metodoPago.getValor()));
            porMetodoPago.add(linea);
            totalPedidos += linea.cantidadPedidos();
            totalVentas = totalVentas.add(linea.totalVentas());
        }
        return new ReporteVentasResponse(desde, hasta, totalPedidos, totalVentas, porMetodoPago);
    }

    private static Map<String, Object[]> indexarPorMetodoPago(List<Object[]> filas) {
        Map<String, Object[]> filasPorMetodo = new HashMap<>();
        for (Object[] fila : filas) {
            filasPorMetodo.put((String) fila[COL_METODO_PAGO], fila);
        }
        return filasPorMetodo;
    }
   /** Un método de pago sin ventas aparece igual, con ceros, para que el reporte sea predecible. */
    private static VentasPorMetodoPagoResponse lineaDeVentas(MetodoPago metodoPago, Object[] fila) {
        long cantidad = fila == null ? 0 : ((Number) fila[COL_CANTIDAD_VENTAS]).longValue();
        BigDecimal total = fila == null
                ? BigDecimal.ZERO
                : ((BigDecimal) fila[COL_TOTAL_VENTAS]).setScale(0, RoundingMode.HALF_UP);
        return new VentasPorMetodoPagoResponse(metodoPago.getValor(), cantidad, total);
    }

    @Transactional(readOnly = true)
    public List<BateriaUsadaResponse> bateriasPendientesDeEvaluacion() {
        return bateriaUsadaService.listarPendientes();
    }

    /** Incluye los siete estados, aun los que tienen cero pedidos, para que el reporte sea predecible. */
    @Transactional(readOnly = true)
    public List<PedidosPorEstadoResponse> pedidosPorEstado() {
        Map<String, Long> conteos = new HashMap<>();
        for (Object[] fila : pedidoRepository.contarPorEstado()) {
            conteos.put((String) fila[COL_ESTADO], ((Number) fila[COL_CANTIDAD_PEDIDOS]).longValue());
        }
        List<PedidosPorEstadoResponse> resultado = new ArrayList<>();
        for (EstadoPedido estado : EstadoPedido.values()) {
            resultado.add(new PedidosPorEstadoResponse(estado.getValor(), conteos.getOrDefault(estado.getValor(), 0L)));
        }
        return resultado;
    }
}
