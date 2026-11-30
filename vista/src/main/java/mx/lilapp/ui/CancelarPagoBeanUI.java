package mx.lilapp.ui;

import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import mx.lilapp.entity.EstatusPago;
import mx.lilapp.entity.Pago;
import mx.lilapp.exception.NegocioException;
import mx.lilapp.integration.ServiceFacadeLocator;
import mx.lilapp.seguridad.RolAcceso;
import java.io.Serializable;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

@Named("cancelarPagoUI")
@ViewScoped
public class CancelarPagoBeanUI implements Serializable {
    private static final Logger LOGGER = Logger.getLogger(CancelarPagoBeanUI.class.getName());
    private List<Pago> pagos = new ArrayList<>();
    private Pago seleccionado;
    private String busqueda;
    private String mensaje;
    private String paso = "lista";

    private boolean gerente() {
        return FacesContext.getCurrentInstance().getExternalContext().getSessionMap().get(LoginBeanUI.ROL_SESION) == RolAcceso.GERENTE;
    }
    public void cargar() {
        paso = "lista"; seleccionado = null; mensaje = null; busqueda = null;
        try { pagos = ServiceFacadeLocator.getInstanceFacadePago().listarParaCancelar(gerente()); }
        catch (RuntimeException e) {
            LOGGER.log(Level.WARNING, "No se pudieron cargar los pagos", e);
            pagos = new ArrayList<>(); mensaje = "No se pudieron cargar los pagos. Inténtalo de nuevo.";
        }
    }
    public void seleccionar(Pago pago) {
        if (!gerente() || pago == null) return;
        seleccionado = pago; mensaje = null; paso = "confirmar";
    }
    public void confirmar() {
        if (seleccionado == null) return;
        try {
            ServiceFacadeLocator.getInstanceFacadePago().cancelarPago(seleccionado.getIdPago(), gerente());
            seleccionado.setEstatus(EstatusPago.cancelado); paso = "exito";
        } catch (NegocioException e) { mensaje = e.getMessage(); paso = "error"; }
        catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudo cancelar el pago", e);
            mensaje = "No se pudo cancelar el pago. Inténtalo de nuevo."; paso = "error";
        }
    }
    public void noConfirmar() { paso = "sinCambios"; }
    public List<Pago> getFiltrados() {
        if (busqueda == null || busqueda.isBlank()) return pagos;
        String texto = busqueda.strip().toLowerCase(Locale.ROOT);
        return pagos.stream().filter(p -> folio(p).toLowerCase(Locale.ROOT).contains(texto)).toList();
    }
    public String folio(Pago p) { return p == null ? "" : String.format("PAGO-%04d", p.getIdPago()); }
    public String fecha(Pago p) { return p == null || p.getFecha() == null ? "" : p.getFecha().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")); }
    public String getPaso() { return paso; }
    public Pago getSeleccionado() { return seleccionado; }
    public String getMensaje() { return mensaje; }
    public String getBusqueda() { return busqueda; }
    public void setBusqueda(String busqueda) { this.busqueda = busqueda; }
}
