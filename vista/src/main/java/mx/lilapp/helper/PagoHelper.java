package mx.lilapp.helper;

import jakarta.faces.context.FacesContext;
import mx.lilapp.entity.MetodoPago;
import mx.lilapp.entity.Pago;
import mx.lilapp.entity.Pedido;
import mx.lilapp.entity.TipoPago;
import mx.lilapp.facade.FacadePago;
import mx.lilapp.integration.ServiceFacadeLocator;
import mx.lilapp.ui.LoginBeanUI;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public class PagoHelper implements Serializable {

    private FacadePago facade() {
        return ServiceFacadeLocator.getInstanceFacadePago();
    }

    /** Devuelve los pedidos vigentes para elegir al que se le consultan o registran pagos. */
    public List<Pedido> listarPedidos() {
        return ServiceFacadeLocator.getInstanceFacadePedido().listarPedidos();
    }

    /** Devuelve el pedido con su cliente. */
    public Pedido consultarPedido(Integer idPedido) {
        return facade().consultarPedido(idPedido);
    }

    /** Devuelve los pagos del pedido, vigentes y cancelados. */
    public List<Pago> listarPagos(Integer idPedido) {
        return facade().listarPagos(idPedido);
    }

    /** Total pagado, sin contar los pagos cancelados. */
    public BigDecimal calcularTotalPagado(List<Pago> pagos) {
        return facade().calcularTotalPagado(pagos);
    }

    /** Lo que falta por pagar del pedido. */
    public BigDecimal calcularSaldoPendiente(Pedido pedido, List<Pago> pagos) {
        return facade().calcularSaldoPendiente(pedido, pagos);
    }

    /** Anticipo minimo del pedido. */
    public BigDecimal calcularAnticipoMinimo(Pedido pedido) {
        return facade().calcularAnticipoMinimo(pedido);
    }

    /** Valida los datos del formulario y devuelve los errores por campo (vacio si todo es correcto). */
    public Map<String, String> validarCampos(Integer idPedido, String monto, MetodoPago metodoPago, TipoPago tipoPago) {
        return facade().validarCampos(idPedido, monto, metodoPago, tipoPago);
    }

    /** Registra el pago a nombre del usuario en sesion. */
    public Pago registrarPago(Integer idPedido, String monto, MetodoPago metodoPago, TipoPago tipoPago) {
        String usuario = (String) FacesContext.getCurrentInstance().getExternalContext()
                .getSessionMap().get(LoginBeanUI.USUARIO_SESION);
        return facade().registrarPago(idPedido, monto, metodoPago, tipoPago, usuario);
    }
    public java.util.List<mx.lilapp.entity.Pedido> pedidosDelCliente(String nombre) { return facade().pedidosDelCliente(nombre); }
    public java.util.List<mx.lilapp.entity.Pago> pagosDelCliente(String nombre) { return facade().pagosDelCliente(nombre); }
}
