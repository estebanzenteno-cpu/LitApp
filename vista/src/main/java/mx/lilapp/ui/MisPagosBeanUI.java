package mx.lilapp.ui;

import jakarta.annotation.PostConstruct;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.lilapp.entity.Pago;
import mx.lilapp.entity.Pedido;
import mx.lilapp.helper.PagoHelper;
import mx.lilapp.seguridad.RolAcceso;

@Named("misPagosUI") @ViewScoped
public class MisPagosBeanUI implements Serializable {
    private List<Pedido> pedidos = new ArrayList<>();
    private List<Pago> pagos = new ArrayList<>();
    private String error;
    private final PagoHelper helper = new PagoHelper();
    @PostConstruct public void init() {
        var sesion = FacesContext.getCurrentInstance().getExternalContext().getSessionMap();
        if (sesion.get(LoginBeanUI.ROL_SESION) != RolAcceso.CLIENTE || sesion.get(LoginBeanUI.USUARIO_SESION) == null) {
            error = "Inicia sesión como cliente para consultar tus pagos."; return;
        }
        try {
            String usuario = (String) sesion.get(LoginBeanUI.USUARIO_SESION);
            pedidos = helper.pedidosDelCliente(usuario);
            pagos = helper.pagosDelCliente(usuario);
        } catch (RuntimeException e) {
            Logger.getLogger(MisPagosBeanUI.class.getName()).log(Level.SEVERE, "Error consultando pagos", e);
            error = "No se pudieron cargar tus pagos. Intenta nuevamente.";
        }
    }
    public List<Pedido> getPedidos() { return pedidos; }
    public String getError() { return error; }
    public List<Pago> pagosDe(Pedido pedido) { return pagos.stream().filter(p -> p.getPedido().getIdPedido().equals(pedido.getIdPedido())).toList(); }
    public BigDecimal pagado(Pedido pedido) { return helper.calcularTotalPagado(pagosDe(pedido)); }
    public BigDecimal saldo(Pedido pedido) { return helper.calcularSaldoPendiente(pedido, pagosDe(pedido)); }
}
