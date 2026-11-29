package mx.lilapp.ui;

import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.model.SelectItem;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import mx.lilapp.entity.Cliente;
import mx.lilapp.entity.DetallePedido;
import mx.lilapp.entity.EstatusPedido;
import mx.lilapp.entity.Pedido;
import mx.lilapp.exception.NegocioException;
import mx.lilapp.facade.FacadePedido;
import mx.lilapp.helper.LineaPedidoEdicion;
import mx.lilapp.integration.ServiceFacadeLocator;
import mx.lilapp.seguridad.RolAcceso;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import java.math.BigDecimal;
import mx.lilapp.entity.Producto;

@Named("modificarPedidoUI")
@ViewScoped
public class ModificarPedidoBeanUI implements Serializable {
    private static final Logger LOGGER = Logger.getLogger(ModificarPedidoBeanUI.class.getName());
    private List<Pedido> pedidos = new ArrayList<>();
    private List<SelectItem> productos = new ArrayList<>();
    private List<Producto> catalogo = new ArrayList<>();
    private List<LineaPedidoEdicion> lineas = new ArrayList<>();
    private String busqueda;
    private String errorCarga;
    private String tipoTrabajo;
    private EstatusPedido estatus;
    private Integer idPedido;
    private String clientePedido;
    private String aviso;

    public void cargarPedidos() {
        errorCarga = null;
        try {
            FacadePedido facade = ServiceFacadeLocator.getInstanceFacadePedido();
            pedidos = facade.listarPedidos();
            catalogo = facade.listarProductosActivos();
            productos = catalogo.stream()
                    .map(p -> new SelectItem(p.getIdProducto(), p.getNombre()))
                    .collect(Collectors.toList());
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudieron cargar pedidos para modificarlos", e);
            pedidos = new ArrayList<>();
            productos = new ArrayList<>();
            errorCarga = "No se pudieron cargar los pedidos. Inténtalo de nuevo.";
        }
    }

    public void prepararEdicion(Pedido fila) {
        try {
            Pedido pedido = ServiceFacadeLocator.getInstanceFacadePedido().obtenerDetalle(fila.getIdPedido());
            if (pedido.getEstatus() == EstatusPedido.cancelado || pedido.getEstatus() == EstatusPedido.entregado) {
                throw new NegocioException("Los pedidos cancelados o entregados no se pueden modificar.");
            }
            idPedido = pedido.getIdPedido();
            Cliente cliente = pedido.getCliente();
            clientePedido = cliente == null ? "" : (cliente.getNombres() + " " + cliente.getApellidoPaterno()
                    + " " + (cliente.getApellidoMaterno() == null ? "" : cliente.getApellidoMaterno())).trim();
            tipoTrabajo = pedido.getTipoTrabajo();
            estatus = pedido.getEstatus();
            lineas = new ArrayList<>();
            for (DetallePedido detalle : pedido.getDetalles()) {
                LineaPedidoEdicion linea = new LineaPedidoEdicion();
                linea.setIdDetallePedido(detalle.getIdDetallePedido());
                linea.setIdProducto(detalle.getProducto().getIdProducto());
                linea.setIdProductoOriginal(detalle.getProducto().getIdProducto());
                linea.setNombreProducto(detalle.getProducto().getNombre());
                linea.setCantidad(detalle.getCantidad());
                linea.setPrecioUnitario(detalle.getPrecioUnitario());
                lineas.add(linea);
            }
            aviso = null;
        } catch (NegocioException e) {
            mensaje(FacesMessage.SEVERITY_WARN, e.getMessage());
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudo abrir el pedido para modificar", e);
            mensaje(FacesMessage.SEVERITY_ERROR, "No se pudo abrir el pedido. Inténtalo de nuevo.");
        }
    }

    public void guardarCambios() {
        try {
            List<Integer> idsDetalle = lineas.stream().map(LineaPedidoEdicion::getIdDetallePedido).toList();
            List<Integer> idsProducto = lineas.stream().map(LineaPedidoEdicion::getIdProducto).toList();
            List<Integer> cantidades = lineas.stream().map(LineaPedidoEdicion::getCantidad).toList();
            Object sesion = FacesContext.getCurrentInstance().getExternalContext().getSessionMap()
                    .get(LoginBeanUI.ROL_SESION);
            boolean interno = sesion instanceof RolAcceso && ((RolAcceso) sesion).esInterno();
            ServiceFacadeLocator.getInstanceFacadePedido().modificarPedido(
                    idPedido, tipoTrabajo, estatus, idsDetalle, idsProducto, cantidades, interno);
            String mensajeExito = FacadePedido.MSG_MODIFICACION_EXITOSA;
            cancelarEdicion();
            cargarPedidos();
            mensaje(FacesMessage.SEVERITY_INFO, mensajeExito);
        } catch (NegocioException e) {
            mensaje(FacesMessage.SEVERITY_WARN, e.getMessage());
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudo guardar la modificación del pedido", e);
            mensaje(FacesMessage.SEVERITY_ERROR, "No se pudieron guardar los cambios del pedido.");
        }
    }

    public void cancelarEdicion() {
        idPedido = null;
        clientePedido = null;
        tipoTrabajo = null;
        estatus = null;
        lineas = new ArrayList<>();
        aviso = null;
    }

    public List<Pedido> getPedidosFiltrados() {
        if (busqueda == null || busqueda.isBlank()) return pedidos;
        String q = busqueda.strip().toLowerCase(Locale.ROOT);
        return pedidos.stream().filter(p -> String.format("PED-%04d", p.getIdPedido()).toLowerCase(Locale.ROOT).contains(q)
                || nombreCliente(p).toLowerCase(Locale.ROOT).contains(q)).collect(Collectors.toList());
    }

    public String nombreCliente(Pedido p) {
        if (p == null || p.getCliente() == null) return "";
        return (p.getCliente().getNombres() + " " + p.getCliente().getApellidoPaterno() + " "
                + (p.getCliente().getApellidoMaterno() == null ? "" : p.getCliente().getApellidoMaterno())).trim();
    }

    public String folio(Pedido p) { return p == null ? "" : String.format("PED-%04d", p.getIdPedido()); }
    public String textoEstatus(EstatusPedido estado) {
        if (estado == null) return "";
        switch (estado) {
            case pendiente_anticipo: return "Pendiente de anticipo";
            case en_proceso: return "En proceso";
            case finalizado: return "Finalizado";
            case entregado: return "Entregado";
            default: return "Cancelado";
        }
    }
    public String getFolioEdicion() { return idPedido == null ? "" : String.format("PED-%04d", idPedido); }
    public String nombreProducto(LineaPedidoEdicion linea) {
        return catalogo.stream().filter(p -> p.getIdProducto().equals(linea.getIdProducto()))
                .map(Producto::getNombre).findFirst().orElse(linea.getNombreProducto());
    }
    public BigDecimal precioActual(LineaPedidoEdicion linea) {
        if (linea.getIdProductoOriginal() != null
                && linea.getIdProductoOriginal().equals(linea.getIdProducto())) {
            return linea.getPrecioUnitario();
        }
        return catalogo.stream().filter(p -> p.getIdProducto().equals(linea.getIdProducto()))
                .map(Producto::getPrecio).findFirst().orElse(linea.getPrecioUnitario());
    }
    public BigDecimal getTotalEstimado() {
        return lineas.stream().map(l -> precioActual(l)
                        .multiply(BigDecimal.valueOf(l.getCantidad() == null ? 0 : l.getCantidad())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    public boolean isEnEdicion() { return idPedido != null; }
    public boolean isErrorCarga() { return errorCarga != null; }
    public String getResumen() { return pedidos.size() + (pedidos.size() == 1 ? " pedido" : " pedidos"); }
    public List<SelectItem> getEstatusOpciones() {
        return Arrays.asList(new SelectItem(EstatusPedido.pendiente_anticipo, "Pendiente de anticipo"),
                new SelectItem(EstatusPedido.en_proceso, "En proceso"),
                new SelectItem(EstatusPedido.finalizado, "Finalizado"));
    }
    public List<SelectItem> getProductos() { return productos; }
    public List<LineaPedidoEdicion> getLineas() { return lineas; }
    public List<Pedido> getPedidos() { return pedidos; }
    public String getBusqueda() { return busqueda; }
    public void setBusqueda(String busqueda) { this.busqueda = busqueda; }
    public String getErrorCarga() { return errorCarga; }
    public String getTipoTrabajo() { return tipoTrabajo; }
    public void setTipoTrabajo(String tipoTrabajo) { this.tipoTrabajo = tipoTrabajo; }
    public EstatusPedido getEstatus() { return estatus; }
    public void setEstatus(EstatusPedido estatus) { this.estatus = estatus; }
    public Integer getIdPedido() { return idPedido; }
    public String getClientePedido() { return clientePedido; }
    public String getAviso() { return aviso; }

    private void mensaje(FacesMessage.Severity severity, String texto) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(severity, texto, null));
    }
}
