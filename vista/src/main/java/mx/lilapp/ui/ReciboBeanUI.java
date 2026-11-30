package mx.lilapp.ui;

import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import mx.lilapp.entity.Pedido;
import mx.lilapp.exception.NegocioException;
import mx.lilapp.integration.ServiceFacadeLocator;
import mx.lilapp.seguridad.RolAcceso;

import java.io.IOException;
import java.io.Serializable;
import java.util.logging.Level;
import java.util.logging.Logger;

@Named("reciboUI")
@ViewScoped
public class ReciboBeanUI implements Serializable {
    private static final Logger LOGGER = Logger.getLogger(ReciboBeanUI.class.getName());
    private Pedido pedido;
    private byte[] pdf;
    private String aviso;

    public void abrir(Pedido seleccionado) {
        pedido = seleccionado;
        pdf = null;
        aviso = null;
    }

    public void generar() {
        pdf = null;
        aviso = null;
        try {
            Object rol = FacesContext.getCurrentInstance().getExternalContext().getSessionMap().get(LoginBeanUI.ROL_SESION);
            var recibo = ServiceFacadeLocator.getInstanceFacadePedido().generarRecibo(
                    pedido == null ? null : pedido.getIdPedido(), rol instanceof RolAcceso && ((RolAcceso) rol).esInterno());
            pedido = recibo.pedido();
            pdf = recibo.pdf();
        } catch (NegocioException e) {
            aviso = e.getMessage();
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudo generar el recibo", e);
            aviso = "No se pudo generar el recibo. Vuelve a intentarlo desde este pedido.";
        }
    }

    public void descargar() throws IOException {
        Object rol = FacesContext.getCurrentInstance().getExternalContext().getSessionMap().get(LoginBeanUI.ROL_SESION);
        if (pdf == null || !(rol instanceof RolAcceso) || !((RolAcceso) rol).esInterno()) return;
        var externo = FacesContext.getCurrentInstance().getExternalContext();
        externo.responseReset();
        externo.setResponseContentType("application/pdf");
        externo.setResponseHeader("Content-Disposition", "attachment; filename=recibo-PED-" + pedido.getIdPedido() + ".pdf");
        externo.getResponseOutputStream().write(pdf);
        FacesContext.getCurrentInstance().responseComplete();
    }

    public void cerrar() { pedido = null; pdf = null; aviso = null; }
    public Pedido getPedido() { return pedido; }
    public String getAviso() { return aviso; }
    public boolean isAbierto() { return pedido != null; }
    public boolean isGenerado() { return pdf != null; }
}
