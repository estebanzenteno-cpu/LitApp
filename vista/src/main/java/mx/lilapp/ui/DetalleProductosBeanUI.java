package mx.lilapp.ui;

import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import mx.lilapp.entity.*;
import mx.lilapp.exception.NegocioException;
import mx.lilapp.integration.ServiceFacadeLocator;
import mx.lilapp.seguridad.RolAcceso;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

@Named("detalleProductosUI")
@ViewScoped
public class DetalleProductosBeanUI implements Serializable {
    private static final Logger LOG = Logger.getLogger(DetalleProductosBeanUI.class.getName());
    private Pedido pedido;
    private String tipoTrabajo;
    private List<Producto> catalogo = new ArrayList<>();
    private List<DetallePedido> lineas = new ArrayList<>();
    private List<DetallePedido> originales = new ArrayList<>();
    private Integer productoId;
    private String cantidad;
    private Integer indiceEdicion;
    private boolean formulario;
    private String aviso;
    private boolean exito;

    public void abrir(Pedido seleccionado) {
        pedido = null;
        try {
            Pedido cargado = ServiceFacadeLocator.getInstanceFacadePedido().obtenerDetalle(seleccionado.getIdPedido());
            if (cargado.getEstatus() == EstatusPedido.cancelado || cargado.getEstatus() == EstatusPedido.entregado)
                throw new NegocioException("No se pueden editar productos de un pedido cancelado o entregado.");
            List<Producto> productos = ServiceFacadeLocator.getInstanceFacadePedido().listarProductosActivos();
            pedido = cargado;
            tipoTrabajo = cargado.getTipoTrabajo();
            catalogo = productos;
            originales = new ArrayList<>();
            lineas = new ArrayList<>();
            for (DetallePedido d : cargado.getDetalles()) { originales.add(copiar(d)); lineas.add(copiar(d)); }
            formulario = false; aviso = null; exito = false;
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "No se pudo abrir el detalle", e);
            FacesContext.getCurrentInstance().addMessage(null, new jakarta.faces.application.FacesMessage(
                    jakarta.faces.application.FacesMessage.SEVERITY_ERROR,
                    e instanceof NegocioException ? e.getMessage() : "No se pudo abrir el detalle del pedido.", null));
        }
    }
    private DetallePedido copiar(DetallePedido d) {
        DetallePedido c = new DetallePedido(); c.setIdDetallePedido(d.getIdDetallePedido());
        c.setProducto(d.getProducto()); c.setCantidad(d.getCantidad()); c.setPrecioUnitario(d.getPrecioUnitario()); return c;
    }
    public void agregar() { productoId = null; cantidad = null; indiceEdicion = null; formulario = true; aviso = null; }
    public void editar(DetallePedido linea) {
        indiceEdicion = lineas.indexOf(linea); productoId = linea.getProducto().getIdProducto();
        cantidad = String.valueOf(linea.getCantidad()); formulario = true; aviso = null;
    }
    public void cancelarFormulario() { formulario = false; aviso = null; }
    public void quitar(DetallePedido linea) { lineas.remove(linea); aviso = null; exito = false; }
    public void confirmarLinea() {
        Producto producto = catalogo.stream().filter(p -> p.getIdProducto().equals(productoId)).findFirst().orElse(null);
        if (producto == null) { aviso = "Selecciona un producto disponible."; return; }
        int n;
        try { n = Integer.parseInt(cantidad == null ? "" : cantidad.strip()); }
        catch (NumberFormatException e) { aviso = "Ingresa una cantidad entera mayor que cero."; return; }
        if (n < 1 || n > 100000) { aviso = "Ingresa una cantidad entera entre 1 y 100000."; return; }
        for (int i = 0; i < lineas.size(); i++) {
            if ((indiceEdicion == null || i != indiceEdicion) && lineas.get(i).getProducto().getIdProducto().equals(productoId)) {
                aviso = "El producto ya está en el pedido. Edita su cantidad."; return;
            }
        }
        DetallePedido d = indiceEdicion == null ? new DetallePedido() : lineas.get(indiceEdicion);
        if (d.getProducto() == null || !d.getProducto().getIdProducto().equals(productoId)) d.setPrecioUnitario(producto.getPrecio());
        d.setProducto(producto); d.setCantidad(n);
        if (indiceEdicion == null) lineas.add(d);
        formulario = false; aviso = null; exito = false;
    }
    public void guardar() {
        if (tipoTrabajo == null || tipoTrabajo.isBlank() || lineas.isEmpty()) {
            aviso = "Selecciona el tipo de trabajo y agrega al menos un producto."; exito = false; return;
        }
        try {
            Object rol = FacesContext.getCurrentInstance().getExternalContext().getSessionMap().get(LoginBeanUI.ROL_SESION);
            ServiceFacadeLocator.getInstanceFacadePedido().guardarDetalle(pedido.getIdPedido(), tipoTrabajo, lineas, originales,
                    rol instanceof RolAcceso && ((RolAcceso) rol).esInterno());
            Pedido cargado = ServiceFacadeLocator.getInstanceFacadePedido().obtenerDetalle(pedido.getIdPedido());
            pedido = cargado; originales = new ArrayList<>(); lineas = new ArrayList<>();
            for (DetallePedido d : cargado.getDetalles()) { originales.add(copiar(d)); lineas.add(copiar(d)); }
            aviso = "El detalle del pedido se guardó correctamente."; exito = true;
        } catch (NegocioException e) { aviso = e.getMessage(); exito = false; }
        catch (RuntimeException e) { LOG.log(Level.SEVERE, "Error al guardar detalle", e); aviso = "No se pudo guardar el detalle. Inténtalo de nuevo."; exito = false; }
    }
    public BigDecimal subtotal(DetallePedido d) { return d.getPrecioUnitario().multiply(BigDecimal.valueOf(d.getCantidad())); }
    public BigDecimal getTotal() { return lineas.stream().map(this::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add); }
    public BigDecimal getPrecioSeleccionado() {
        if (indiceEdicion != null && indiceEdicion >= 0 && indiceEdicion < lineas.size()) {
            DetallePedido linea = lineas.get(indiceEdicion);
            if (linea.getProducto() != null && linea.getProducto().getIdProducto().equals(productoId))
                return linea.getPrecioUnitario();
        }
        return catalogo.stream().filter(p -> p.getIdProducto().equals(productoId)).map(Producto::getPrecio).findFirst().orElse(null);
    }
    public BigDecimal getSubtotalSeleccionado() {
        try { int n = Integer.parseInt(cantidad); return n > 0 && getPrecioSeleccionado() != null ? getPrecioSeleccionado().multiply(BigDecimal.valueOf(n)) : null; }
        catch (RuntimeException e) { return null; }
    }
    public boolean isCantidadInvalida() {
        return formulario && aviso != null && aviso.startsWith("Ingresa una cantidad");
    }
    public boolean isAbierto() { return pedido != null; }
    public boolean isFormulario() { return formulario; }
    public boolean isEditando() { return indiceEdicion != null; }
    public boolean isExito() { return exito; }
    public Pedido getPedido() { return pedido; }
    public List<Producto> getCatalogo() { return catalogo; }
    public List<DetallePedido> getLineas() { return lineas; }
    public String getTipoTrabajo() { return tipoTrabajo; }
    public void setTipoTrabajo(String valor) { tipoTrabajo = valor; }
    public Integer getProductoId() { return productoId; }
    public void setProductoId(Integer valor) { productoId = valor; }
    public String getCantidad() { return cantidad; }
    public void setCantidad(String valor) { cantidad = valor; }
    public String getAviso() { return aviso; }
    public void cerrar() { pedido = null; formulario = false; aviso = null; }
}
