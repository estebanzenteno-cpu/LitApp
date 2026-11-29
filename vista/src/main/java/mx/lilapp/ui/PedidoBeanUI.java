package mx.lilapp.ui;

import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import mx.lilapp.entity.Cliente;
import mx.lilapp.entity.EstatusPedido;
import mx.lilapp.entity.Pedido;
import mx.lilapp.exception.NegocioException;
import mx.lilapp.facade.FacadePedido;
import mx.lilapp.integration.ServiceFacadeLocator;
import mx.lilapp.seguridad.RolAcceso;

import java.io.Serializable;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

@Named("pedidoUI")
@ViewScoped
public class PedidoBeanUI implements Serializable {

    private static final Logger LOGGER = Logger.getLogger(PedidoBeanUI.class.getName());
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private List<Pedido> pedidos = new ArrayList<>();
    private String errorConsulta;
    private Pedido pedidoDetalle;
    private Pedido pedidoEliminar;
    private String avisoError;
    private String avisoExito;

    /** Vuelve a leer los pedidos de la base de datos. */
    public void cargarPedidos() {
        pedidoDetalle = null;
        try {
            pedidos = ServiceFacadeLocator.getInstanceFacadePedido().listarPedidos();
            errorConsulta = null;
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudieron consultar los pedidos", e);
            pedidos = new ArrayList<>();
            errorConsulta = FacadePedido.MSG_ERROR_CONSULTA;
        }
    }

    /** Muestra el detalle del pedido elegido. */
    public void verDetalle(Pedido pedido) {
        try {
            pedidoDetalle = ServiceFacadeLocator.getInstanceFacadePedido().obtenerDetalle(pedido.getIdPedido());
        } catch (NegocioException e) {
            mostrarMensaje(FacesMessage.SEVERITY_ERROR, e.getMessage());
            cargarPedidos();
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudo consultar el detalle del pedido", e);
            mostrarMensaje(FacesMessage.SEVERITY_ERROR, "No se pudo abrir el pedido. Inténtalo de nuevo.");
        }
    }

    /** Regresa del detalle a la lista actualizada. */
    public void volverALista() {
        cargarPedidos();
    }

    public String folio(Pedido pedido) {
        return pedido == null ? "" : String.format("PED-%04d", pedido.getIdPedido());
    }

    public String nombreCliente(Pedido pedido) {
        if (pedido == null || pedido.getCliente() == null) {
            return "";
        }
        Cliente c = pedido.getCliente();
        String materno = c.getApellidoMaterno() == null ? "" : " " + c.getApellidoMaterno();
        return c.getNombres() + " " + c.getApellidoPaterno() + materno;
    }

    public String fecha(Pedido pedido) {
        return pedido == null || pedido.getFechaRegistro() == null ? "" : pedido.getFechaRegistro().format(FECHA);
    }

    public String origen(Pedido pedido) {
        return pedido != null && pedido.getCotizacion() != null ? "Cotización" : "Directo";
    }

    public String origenDetalle(Pedido pedido) {
        return pedido != null && pedido.getCotizacion() != null
                ? String.format("Cotización COT-%04d", pedido.getCotizacion().getIdCotizacion())
                : "Directo";
    }

    public String textoEstatus(EstatusPedido estatus) {
        if (estatus == null) {
            return "";
        }
        switch (estatus) {
            case pendiente_anticipo: return "Pendiente de anticipo";
            case en_proceso: return "En proceso";
            case finalizado: return "Finalizado";
            case entregado: return "Entregado";
            default: return "Cancelado";
        }
    }

    public void seleccionarParaEliminar(Pedido pedido) {
        pedidoEliminar = pedido;
        avisoError = null;
        avisoExito = null;
    }

    /** Elimina (cancela) el pedido confirmado y recarga la lista. */
    public void eliminarPedido() {
        if (pedidoEliminar == null) {
            return;
        }
        try {
            ServiceFacadeLocator.getInstanceFacadePedido()
                    .eliminarPedido(pedidoEliminar.getIdPedido(), esGerente());
            avisoExito = FacadePedido.MSG_ELIMINACION_EXITOSA;
            mostrarMensaje(FacesMessage.SEVERITY_INFO, avisoExito);
        } catch (NegocioException e) {
            avisoError = e.getMessage();
            mostrarMensaje(FacesMessage.SEVERITY_ERROR, avisoError);
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudo eliminar el pedido", e);
            avisoError = FacadePedido.MSG_ERROR_ELIMINAR;
            mostrarMensaje(FacesMessage.SEVERITY_ERROR, avisoError);
        }
        pedidoEliminar = null;
        cargarPedidos();
    }

    /** Cierra la confirmación y limpia los avisos. */
    public void cancelarEliminar() {
        pedidoEliminar = null;
        avisoError = null;
        avisoExito = null;
    }

    private boolean esGerente() {
        return FacesContext.getCurrentInstance().getExternalContext().getSessionMap()
                .get(LoginBeanUI.ROL_SESION) == RolAcceso.GERENTE;
    }

    private void mostrarMensaje(FacesMessage.Severity tipo, String mensaje) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(tipo, mensaje, null));
    }


    public Pedido getPedidoEliminar() { return pedidoEliminar; }
    public String getAvisoError() { return avisoError; }
    public String getAvisoExito() { return avisoExito; }
    public List<Pedido> getPedidos() { return pedidos; }
    public String getErrorConsulta() { return errorConsulta; }
    public boolean isErrorCarga() { return errorConsulta != null; }
    public Pedido getPedidoDetalle() { return pedidoDetalle; }
    public boolean isEnDetalle() { return pedidoDetalle != null; }
    public String getMensajeVacio() { return FacadePedido.MSG_SIN_PEDIDOS; }

    public String getResumen() {
        int total = pedidos.size();
        return total + (total == 1 ? " pedido" : " pedidos");
    }
}