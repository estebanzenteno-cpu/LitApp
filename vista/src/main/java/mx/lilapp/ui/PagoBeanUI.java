package mx.lilapp.ui;

import jakarta.faces.model.SelectItem;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import mx.lilapp.entity.MetodoPago;
import mx.lilapp.entity.Pago;
import mx.lilapp.entity.Pedido;
import mx.lilapp.entity.TipoPago;
import mx.lilapp.exception.NegocioException;
import mx.lilapp.facade.FacadePago;
import mx.lilapp.helper.PagoHelper;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

@Named("pagoUI")
@ViewScoped
public class PagoBeanUI implements Serializable {

    private static final Logger LOGGER = Logger.getLogger(PagoBeanUI.class.getName());

    private final PagoHelper helper = new PagoHelper();
    private List<Pedido> pedidos = new ArrayList<>();
    private Pedido pedido;
    private List<Pago> pagos = new ArrayList<>();
    private String monto;
    private MetodoPago metodoPago;
    private TipoPago tipoPago;
    private Map<String, String> errores = new HashMap<>();
    private String mensajeError;
    private String mensajeExito;

    /** Carga la lista de pedidos para elegir uno y deja cerrado el formulario anterior. */
    public void cargarPedidos() {
        pedido = null;
        limpiarFormulario();
        try {
            pedidos = helper.listarPedidos();
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudieron cargar los pedidos para registrar pagos", e);
            pedidos = new ArrayList<>();
            mensajeError = "No se pudo cargar la lista de pedidos. Inténtalo de nuevo.";
        }
    }

    /** Abre el formulario de pago del pedido elegido con su saldo pendiente. */
    public void cargarPedido(Integer idPedido) {
        limpiarFormulario();
        try {
            recargar(idPedido);
        } catch (NegocioException e) {
            cargarPedidos();
            mensajeError = e.getMessage();
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudo abrir el pedido para registrar un pago", e);
            mensajeError = "No se pudo abrir el pedido. Inténtalo de nuevo.";
        }
    }

    /** Valida y registra el pago; muestra el saldo restante o el error. */
    public void registrarPago() {
        mensajeError = null;
        mensajeExito = null;
        Integer idPedido = pedido.getIdPedido();
        try {
            errores = helper.validarCampos(idPedido, monto, metodoPago, tipoPago);
            if (!errores.isEmpty()) {
                mensajeError = FacadePago.MSG_REVISAR_CAMPOS;
                return;
            }
            helper.registrarPago(idPedido, monto, metodoPago, tipoPago);
            recargar(idPedido);
            limpiarFormulario();
            mensajeExito = "Pago registrado correctamente. Saldo restante: " + FacadePago.dinero(getSaldoPendiente()) + ".";
        } catch (NegocioException e) {
            mensajeError = e.getMessage();
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudo registrar el pago", e);
            mensajeError = "No se pudo registrar el pago. Inténtalo de nuevo.";
        }
    }

    /** Vuelve a leer el pedido y sus pagos para mostrar el estatus y los totales al dia. */
    private void recargar(Integer idPedido) {
        pedido = helper.consultarPedido(idPedido);
        pagos = helper.listarPagos(idPedido);
    }

    /** Borra los datos capturados, los errores y los mensajes. */
    public void limpiarFormulario() {
        monto = null;
        metodoPago = null;
        tipoPago = null;
        errores = new HashMap<>();
        mensajeError = null;
        mensajeExito = null;
    }

    /** Regresa a la lista de pedidos. */
    public void regresar() {
        cargarPedidos();
    }

    public boolean isEnFormulario() {
        return pedido != null;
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

    public List<SelectItem> getMetodos() {
        return List.of(new SelectItem(MetodoPago.efectivo, "Efectivo"),
                new SelectItem(MetodoPago.tarjeta, "Tarjeta"),
                new SelectItem(MetodoPago.transferencia, "Transferencia"));
    }

    public List<SelectItem> getTipos() {
        return List.of(new SelectItem(TipoPago.anticipo, "Anticipo"), new SelectItem(TipoPago.parcial, "Parcial"));
    }

    public List<Pedido> getPedidos() { return pedidos; }
    public Pedido getPedido() { return pedido; }
    public String getMonto() { return monto; }
    public void setMonto(String monto) { this.monto = monto; }
    public MetodoPago getMetodoPago() { return metodoPago; }
    public void setMetodoPago(MetodoPago metodoPago) { this.metodoPago = metodoPago; }
    public TipoPago getTipoPago() { return tipoPago; }
    public void setTipoPago(TipoPago tipoPago) { this.tipoPago = tipoPago; }
    public Map<String, String> getErrores() { return errores; }
    public String getMensajeError() { return mensajeError; }
    public String getMensajeExito() { return mensajeExito; }
}
