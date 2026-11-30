package mx.lilapp.facade;

import mx.lilapp.delegate.DelegatePago;
import mx.lilapp.delegate.DelegatePedido;
import mx.lilapp.entity.EstatusPago;
import mx.lilapp.entity.EstatusPedido;
import mx.lilapp.entity.MetodoPago;
import mx.lilapp.entity.Pago;
import mx.lilapp.entity.Pedido;
import mx.lilapp.entity.ResumenPagos;
import mx.lilapp.entity.TipoPago;
import mx.lilapp.exception.NegocioException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class FacadePago {

    public static final String MSG_REVISAR_CAMPOS = "Revisa los campos marcados para continuar.";
    public static final String MSG_SIN_PAGOS = "Este pedido no tiene pagos registrados.";
    public static final String MSG_PEDIDO_NO_EXISTE = "El pedido ya no existe.";

    /** El anticipo minimo es el 30% del total del pedido. */
    private static final BigDecimal PORCENTAJE_ANTICIPO = new BigDecimal("0.30");
    /** Maximo que admite la columna decimal(10,2). */
    private static final BigDecimal MONTO_MAXIMO = new BigDecimal("99999999.99");

    private final DelegatePedido delegatePedido = new DelegatePedido();
    private final DelegatePago delegatePago = new DelegatePago();

    /** Da formato de dinero a un monto, por ejemplo $1,350.00. */
    public static String dinero(BigDecimal monto) {
        return String.format(Locale.US, "$%,.2f", monto);
    }

    /** Devuelve el pedido con sus pagos, el total pagado (sin cancelados), el saldo pendiente y el anticipo minimo. */
    public ResumenPagos consultarPagos(Integer idPedido) {
        Pedido pedido = idPedido == null ? null : delegatePedido.buscarConDetalles(idPedido);
        if (pedido == null) {
            throw new NegocioException(MSG_PEDIDO_NO_EXISTE);
        }
        List<Pago> pagos = delegatePago.listarPorPedido(idPedido);
        BigDecimal totalPagado = calcularTotalPagado(pagos);
        ResumenPagos resumen = new ResumenPagos();
        resumen.setPedido(pedido);
        resumen.setPagos(pagos);
        resumen.setTotalPagado(totalPagado);
        resumen.setSaldoPendiente(pedido.getTotal().subtract(totalPagado).max(BigDecimal.ZERO));
        resumen.setAnticipoMinimo(pedido.getTotal().multiply(PORCENTAJE_ANTICIPO).setScale(2, RoundingMode.HALF_UP));
        return resumen;
    }

    /** Valida el formulario y las reglas del pedido; devuelve los errores por campo (vacio si todo es correcto). */
    public Map<String, String> validarCampos(Integer idPedido, String monto, MetodoPago metodoPago, TipoPago tipoPago) {
        return validar(consultarPagos(idPedido), monto, metodoPago, tipoPago);
    }

    /** Registra un pago vigente del pedido a nombre del usuario; si es el anticipo, el pedido pasa a en proceso. */
    public Pago registrarPago(Integer idPedido, String monto, MetodoPago metodoPago, TipoPago tipoPago,
                              String nombreUsuario) {
        ResumenPagos resumen = consultarPagos(idPedido);
        if (!validar(resumen, monto, metodoPago, tipoPago).isEmpty()) {
            throw new NegocioException(MSG_REVISAR_CAMPOS);
        }
        Pago pago = new Pago();
        pago.setPedido(resumen.getPedido());
        pago.setMonto(convertirMonto(monto));
        pago.setMetodoPago(metodoPago);
        pago.setTipo(tipoPago);
        pago.setFecha(LocalDateTime.now());
        pago.setEstatus(EstatusPago.activo);
        delegatePago.guardar(pago, nombreUsuario);
        if (tipoPago == TipoPago.anticipo && resumen.getPedido().getEstatus() == EstatusPedido.pendiente_anticipo) {
            delegatePedido.cambiarEstatus(idPedido, EstatusPedido.en_proceso);
        }
        return pago;
    }

    /** Suma los pagos vigentes; los cancelados no cuentan. */
    private BigDecimal calcularTotalPagado(List<Pago> pagos) {
        return pagos.stream().filter(this::esVigente).map(Pago::getMonto).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private boolean esVigente(Pago pago) {
        return pago.getEstatus() == EstatusPago.activo;
    }

    /** Junta los errores de formato del formulario y los de las reglas del pedido. */
    private Map<String, String> validar(ResumenPagos resumen, String monto, MetodoPago metodoPago, TipoPago tipoPago) {
        Map<String, String> errores = validarFormato(monto, metodoPago, tipoPago);
        if (errores.isEmpty()) {
            errores = validarReglas(resumen, convertirMonto(monto), tipoPago);
        }
        return errores;
    }

    /** Revisa que el monto sea un numero mayor a cero con maximo dos decimales y que se elijan metodo y tipo. */
    private Map<String, String> validarFormato(String monto, MetodoPago metodoPago, TipoPago tipoPago) {
        Map<String, String> errores = new HashMap<>();
        BigDecimal valor = convertirMonto(monto);
        if (monto == null || monto.isBlank()) {
            errores.put("monto", "El monto es obligatorio.");
        } else if (valor == null) {
            errores.put("monto", "El monto debe ser un número válido.");
        } else if (valor.signum() <= 0) {
            errores.put("monto", "El monto debe ser mayor a cero.");
        } else if (valor.scale() > 2) {
            errores.put("monto", "El monto admite máximo 2 decimales.");
        } else if (valor.compareTo(MONTO_MAXIMO) > 0) {
            errores.put("monto", "El monto es demasiado grande.");
        }
        if (metodoPago == null) {
            errores.put("metodoPago", "Selecciona un método de pago.");
        }
        if (tipoPago == null) {
            errores.put("tipoPago", "Selecciona un tipo de pago.");
        }
        return errores;
    }

    /** Aplica las reglas del pedido: no cancelado ni liquidado, no exceder el saldo y primer pago como anticipo. */
    private Map<String, String> validarReglas(ResumenPagos resumen, BigDecimal monto, TipoPago tipoPago) {
        if (resumen.getPedido().getEstatus() == EstatusPedido.cancelado) {
            throw new NegocioException("No se pueden registrar pagos en un pedido cancelado.");
        }
        if (resumen.getSaldoPendiente().signum() == 0) {
            throw new NegocioException("El pedido ya está liquidado.");
        }
        Map<String, String> errores = new HashMap<>();
        if (monto.compareTo(resumen.getSaldoPendiente()) > 0) {
            errores.put("monto", "El monto no puede ser mayor al saldo pendiente ("
                    + dinero(resumen.getSaldoPendiente()) + ").");
        }
        boolean primerPago = resumen.getPagos().stream().noneMatch(this::esVigente);
        if (primerPago && tipoPago != TipoPago.anticipo) {
            errores.put("tipoPago", "El primer pago del pedido debe ser un anticipo.");
        } else if (primerPago && !errores.containsKey("monto") && monto.compareTo(resumen.getAnticipoMinimo()) < 0) {
            errores.put("monto", "El anticipo debe cubrir al menos el anticipo mínimo ("
                    + dinero(resumen.getAnticipoMinimo()) + ").");
        }
        return errores;
    }

    /** Convierte el texto a monto; null si esta vacio o no es un numero. */
    private BigDecimal convertirMonto(String monto) {
        try {
            return monto == null || monto.isBlank() ? null : new BigDecimal(monto.strip());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
