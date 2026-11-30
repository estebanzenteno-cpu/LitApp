package mx.lilapp.ui;

import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import mx.lilapp.entity.EstatusPago;
import mx.lilapp.entity.Pago;
import mx.lilapp.entity.Pedido;
import mx.lilapp.exception.NegocioException;
import mx.lilapp.facade.FacadePago;
import mx.lilapp.helper.PagoHelper;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

@Named("consultaPagosUI")
@ViewScoped
public class ConsultaPagosBeanUI implements Serializable {

    private static final Logger LOGGER = Logger.getLogger(ConsultaPagosBeanUI.class.getName());
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final PagoHelper helper = new PagoHelper();
    private List<Pedido> pedidos = new ArrayList<>();
    private Pedido pedido;
    private List<Pago> pagos = new ArrayList<>();
    private String mensajeError;

    /** Carga la lista de pedidos para elegir uno y deja cerrada la consulta anterior. */
    public void cargarPedidos() {
        pedido = null;
        mensajeError = null;
        try {
            pedidos = helper.listarPedidos();
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudieron cargar los pedidos para consultar pagos", e);
            pedidos = new ArrayList<>();
            mensajeError = "No se pudo cargar la lista de pedidos. Inténtalo de nuevo.";
        }
    }

    /** Consulta los pagos del pedido elegido. */
    public void cargarPagos(Integer idPedido) {
        mensajeError = null;
        try {
            pedido = helper.consultarPedido(idPedido);
            pagos = helper.listarPagos(idPedido);
        } catch (NegocioException e) {
            cargarPedidos();
            mensajeError = e.getMessage();
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudieron consultar los pagos del pedido", e);
            pedido = null;
            mensajeError = "No se pudieron consultar los pagos. Inténtalo de nuevo.";
        }
    }

    /** Regresa a la lista de pedidos. */
    public void regresar() {
        cargarPedidos();
    }

    public boolean isEnConsulta() {
        return pedido != null;
    }

    /** Indica si el pedido consultado no tiene ningun pago (ni siquiera cancelados). */
    public boolean isSinPagos() {
        return pedido != null && pagos.isEmpty();
    }

    public String getMensajeSinPagos() {
        return FacadePago.MSG_SIN_PAGOS;
    }

    public BigDecimal getTotalPagado() {
        return helper.calcularTotalPagado(pagos);
    }

    public BigDecimal getSaldoPendiente() {
        return helper.calcularSaldoPendiente(pedido, pagos);
    }

    public BigDecimal getAnticipoMinimo() {
        return helper.calcularAnticipoMinimo(pedido);
    }

    public String fecha(Pago pago) {
        return pago.getFecha() == null ? "" : pago.getFecha().format(FECHA);
    }

    /** Devuelve el valor del enum con la primera letra en mayuscula (efectivo -> Efectivo). */
    public String texto(Enum<?> valor) {
        String nombre = valor == null ? "" : valor.name();
        return nombre.isEmpty() ? "" : Character.toUpperCase(nombre.charAt(0)) + nombre.substring(1);
    }

    public String textoEstatus(EstatusPago estatus) {
        return estatus == EstatusPago.activo ? "Vigente" : "Cancelado";
    }

    public List<Pedido> getPedidos() { return pedidos; }
    public Pedido getPedido() { return pedido; }
    public List<Pago> getPagos() { return pagos; }
    public String getMensajeError() { return mensajeError; }
}
