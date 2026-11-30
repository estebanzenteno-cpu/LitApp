package mx.lilapp.facade;

import mx.lilapp.delegate.DelegatePago;
import mx.lilapp.delegate.DelegatePedido;
import mx.lilapp.entity.EstatusPago;
import mx.lilapp.entity.EstatusPedido;
import mx.lilapp.entity.MetodoPago;
import mx.lilapp.entity.Pago;
import mx.lilapp.entity.Pedido;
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

    public List<Pedido> pedidosDelCliente(String nombre) {
        if (nombre == null || nombre.isBlank()) throw new NegocioException("Inicia sesión para consultar tus pagos.");
        return delegatePago.pedidosDelCliente(nombre);
    }
    public List<Pago> pagosDelCliente(String nombre) {
        if (nombre == null || nombre.isBlank()) throw new NegocioException("Inicia sesión para consultar tus pagos.");
        return delegatePago.pagosDelCliente(nombre);
    }

    public List<Pago> listarParaCancelar(boolean gerente) {
        if (!gerente) throw new NegocioException("Solo el gerente puede cancelar pagos.");
        return delegatePago.listarParaCancelar();
    }

    public void cancelarPago(Integer idPago, boolean gerente) {
        if (!gerente) throw new NegocioException("Solo el gerente puede cancelar pagos.");
        if (idPago == null || !delegatePago.cancelarSiActivo(idPago)) {
            throw new NegocioException("El estado actual del pago no permite cancelarlo.");
        }
    }

    /** Da formato de dinero a un monto, por ejemplo $1,350.00. */
    public static String dinero(BigDecimal monto) {
        return String.format(Locale.US, "$%,.2f", monto);
    }

    /** Devuelve el pedido con su cliente; lanza NegocioException si ya no existe. */
    public Pedido consultarPedido(Integer idPedido) {
        Pedido pedido = idPedido == null ? null : delegatePedido.buscarConDetalles(idPedido);
        if (pedido == null) {
            throw new NegocioException(MSG_PEDIDO_NO_EXISTE);
        }
        return pedido;
    }

    /** Devuelve los pagos del pedido, vigentes y cancelados, del mas antiguo al mas reciente. */
    public List<Pago> listarPagos(Integer idPedido) {
        return delegatePago.listarPorPedido(idPedido);
    }

    /** Suma los pagos vigentes; los cancelados no cuentan. */
    public BigDecimal calcularTotalPagado(List<Pago> pagos) {
        return pagos.stream().filter(this::esVigente).map(Pago::getMonto).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Total del pedido menos lo pagado; nunca es negativo. */
    public BigDecimal calcularSaldoPendiente(Pedido pedido, List<Pago> pagos) {
        return pedido.getTotal().subtract(calcularTotalPagado(pagos)).max(BigDecimal.ZERO);
    }

    /** Anticipo minimo que debe cubrir el primer pago del pedido. */
    public BigDecimal calcularAnticipoMinimo(Pedido pedido) {
        return pedido.getTotal().multiply(PORCENTAJE_ANTICIPO).setScale(2, RoundingMode.HALF_UP);
    }

    /** Valida el formulario y las reglas del pedido; devuelve los errores por campo (vacio si todo es correcto). */
    public Map<String, String> validarCampos(Integer idPedido, String monto, MetodoPago metodoPago, TipoPago tipoPago) {
        return validar(consultarPedido(idPedido), listarPagos(idPedido), monto, metodoPago, tipoPago);
    }

    /** Registra un pago vigente del pedido a nombre del usuario; si es el anticipo, el pedido pasa a en proceso. */
    public Pago registrarPago(Integer idPedido, String monto, MetodoPago metodoPago, TipoPago tipoPago,
                              String nombreUsuario) {
        Pedido pedido = consultarPedido(idPedido);
        if (!validar(pedido, listarPagos(idPedido), monto, metodoPago, tipoPago).isEmpty()) {
            throw new NegocioException(MSG_REVISAR_CAMPOS);
        }
        Pago pago = new Pago();
        pago.setPedido(pedido);
        pago.setMonto(convertirMonto(monto));
        pago.setMetodoPago(metodoPago);
        pago.setTipo(tipoPago);
        pago.setFecha(LocalDateTime.now());
        pago.setEstatus(EstatusPago.activo);
        delegatePago.guardar(pago, nombreUsuario);
        if (tipoPago == TipoPago.anticipo && pedido.getEstatus() == EstatusPedido.pendiente_anticipo) {
            delegatePedido.cambiarEstatus(idPedido, EstatusPedido.en_proceso);
        }
        return pago;
    }

    private boolean esVigente(Pago pago) {
        return pago.getEstatus() == EstatusPago.activo;
    }

    /** Junta los errores de formato del formulario y los de las reglas del pedido. */
    private Map<String, String> validar(Pedido pedido, List<Pago> pagos, String monto, MetodoPago metodoPago,
                                        TipoPago tipoPago) {
        Map<String, String> errores = validarFormato(monto, metodoPago, tipoPago);
        if (errores.isEmpty()) {
            errores = validarReglas(pedido, pagos, convertirMonto(monto), tipoPago);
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
    private Map<String, String> validarReglas(Pedido pedido, List<Pago> pagos, BigDecimal monto, TipoPago tipoPago) {
        if (pedido.getEstatus() == EstatusPedido.cancelado) {
            throw new NegocioException("No se pueden registrar pagos en un pedido cancelado.");
        }
        BigDecimal saldo = calcularSaldoPendiente(pedido, pagos);
        if (saldo.signum() == 0) {
            throw new NegocioException("El pedido ya está liquidado.");
        }
        Map<String, String> errores = new HashMap<>();
        if (monto.compareTo(saldo) > 0) {
            errores.put("monto", "El monto no puede ser mayor al saldo pendiente (" + dinero(saldo) + ").");
        }
        BigDecimal anticipoMinimo = calcularAnticipoMinimo(pedido);
        boolean primerPago = pagos.stream().noneMatch(this::esVigente);
        if (primerPago && tipoPago != TipoPago.anticipo) {
            errores.put("tipoPago", "El primer pago del pedido debe ser un anticipo.");
        } else if (primerPago && !errores.containsKey("monto") && monto.compareTo(anticipoMinimo) < 0) {
            errores.put("monto", "El anticipo debe cubrir al menos el anticipo mínimo (" + dinero(anticipoMinimo) + ").");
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
