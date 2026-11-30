package mx.lilapp.helper;

import jakarta.faces.context.FacesContext;
import mx.lilapp.entity.MetodoPago;
import mx.lilapp.entity.Pago;
import mx.lilapp.entity.Pedido;
import mx.lilapp.entity.ResumenPagos;
import mx.lilapp.entity.TipoPago;
import mx.lilapp.integration.ServiceFacadeLocator;
import mx.lilapp.ui.LoginBeanUI;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

public class PagoHelper implements Serializable {

    /** Devuelve los pedidos vigentes para elegir al que se le consultan o registran pagos. */
    public List<Pedido> listarPedidos() {
        return ServiceFacadeLocator.getInstanceFacadePedido().listarPedidos();
    }

    /** Devuelve el pedido con sus pagos, total pagado, saldo pendiente y anticipo minimo. */
    public ResumenPagos consultarPagos(Integer idPedido) {
        return ServiceFacadeLocator.getInstanceFacadePago().consultarPagos(idPedido);
    }

    /** Valida los datos del formulario y devuelve los errores por campo (vacio si todo es correcto). */
    public Map<String, String> validarCampos(Integer idPedido, String monto, MetodoPago metodoPago, TipoPago tipoPago) {
        return ServiceFacadeLocator.getInstanceFacadePago().validarCampos(idPedido, monto, metodoPago, tipoPago);
    }

    /** Registra el pago a nombre del usuario en sesion. */
    public Pago registrarPago(Integer idPedido, String monto, MetodoPago metodoPago, TipoPago tipoPago) {
        String usuario = (String) FacesContext.getCurrentInstance().getExternalContext()
                .getSessionMap().get(LoginBeanUI.USUARIO_SESION);
        return ServiceFacadeLocator.getInstanceFacadePago().registrarPago(idPedido, monto, metodoPago, tipoPago, usuario);
    }
}
