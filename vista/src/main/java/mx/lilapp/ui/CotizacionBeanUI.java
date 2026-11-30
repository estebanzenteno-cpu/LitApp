package mx.lilapp.ui;

import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import mx.lilapp.entity.Cotizacion;
import mx.lilapp.entity.Producto;
import mx.lilapp.entity.TipoProducto;
import mx.lilapp.exception.NegocioException;
import mx.lilapp.facade.FacadeCotizacion;
import mx.lilapp.helper.CotizacionHelper;
import mx.lilapp.entity.DetalleCotizacion;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

@Named("cotizacionUI")
@ViewScoped
public class CotizacionBeanUI implements Serializable {

    private static final Logger LOGGER = Logger.getLogger(CotizacionBeanUI.class.getName());
    private static final int PASO_CATALOGO = 1;
    private static final int PASO_FORMULARIO = 2;
    private static final int PASO_PRECIO_TOTAL = 3;

    private CotizacionHelper helper;
    private int paso = PASO_CATALOGO;
    private List<TipoProducto> tiposProducto = new ArrayList<>();
    private List<Producto> productos = new ArrayList<>();
    private Integer tipoFiltro;
    private Producto productoSeleccionado;

    private String cantidad;
    private String talla;
    private String color;
    private String especificaciones;
    private Cotizacion cotizacion;
    private final List<DetalleCotizacion> detallesSeleccionados = new ArrayList<>();
    private Cotizacion resumenPrecio;
    private String mensajeErrorPrecio;
    private String mensajeExito;
    private boolean confirmarPedido;
    private Cotizacion pedidoConfirmado;
    private Map<String, String> errores = new HashMap<>();
    private String mensajeError;

    /** Inicializa el helper y carga el catalogo al abrir la pantalla. */
    @PostConstruct
    public void init() {
        helper = new CotizacionHelper();
        cargarCatalogo();
    }

    /** Consulta los productos activos y arma la lista de tipos para el filtro. */
    public void cargarCatalogo() {
        try {
            productos = helper.listarCatalogo();
            tiposProducto = new ArrayList<>(productos.stream()
                    .map(Producto::getTipoProducto)
                    .collect(Collectors.toMap(TipoProducto::getIdTipodeProducto, t -> t, (a, b) -> a, TreeMap::new))
                    .values());
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudo cargar el catalogo de productos", e);
            productos = new ArrayList<>();
            tiposProducto = new ArrayList<>();
            mensajeError = "No se pudo cargar el catálogo. Inténtalo más tarde.";
        }
    }

    /** Muestra solo los productos del tipo indicado; null muestra todos. */
    public void filtrarPorTipo(Integer idTipo) {
        tipoFiltro = idTipo;
    }

    /** Marca el producto elegido en el catalogo. */
    public void seleccionarProducto(Producto producto) {
        productoSeleccionado = producto;
        mensajeError = null;
    }

    /** Valida que haya un producto elegido y pasa al formulario de cotizacion. */
    public void continuar() {
        try {
            helper.validarSeleccion(productoSeleccionado);
            limpiarFormulario();
            paso = PASO_FORMULARIO;
        } catch (NegocioException e) {
            mensajeError = e.getMessage();
        }
    }

    /** Calcula la cotizacion con los datos capturados; si hay errores los deja marcados por campo. */
    public void cotizar() {
        cotizacion = null;
        mensajeError = null;
        errores = helper.validarCampos(isRequiereTalla(), cantidad, talla, color, especificaciones);
        if (!errores.isEmpty()) {
            mensajeError = FacadeCotizacion.MSG_REVISAR_CAMPOS;
            return;
        }
        try {
            DetalleCotizacion detalle = helper.prepararDetalle(productoSeleccionado.getIdProducto(), cantidad, talla, color, especificaciones);
            detallesSeleccionados.add(detalle);
            cotizacion = helper.prepararResumen(List.of(detalle));
            verPrecioTotal();
            mensajeExito = "Producto agregado a tu cotización.";
        } catch (NegocioException e) {
            mensajeError = e.getMessage();
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudo calcular la cotizacion", e);
            mensajeError = "No se pudo calcular la cotización. Inténtalo de nuevo.";
        }
    }

    /** Borra los datos del formulario, los errores y la cotizacion calculada. */
    public void limpiarFormulario() {
        cantidad = null;
        talla = null;
        color = null;
        especificaciones = null;
        cotizacion = null;
        errores = new HashMap<>();
        mensajeError = null;
    }

    /** Vuelve al catalogo conservando el producto elegido. */
    public void regresar() {
        limpiarFormulario();
        paso = PASO_CATALOGO;
    }

    public void verPrecioTotal() {
        paso = PASO_PRECIO_TOTAL;
        resumenPrecio = null;
        mensajeErrorPrecio = null;
        if (detallesSeleccionados.isEmpty()) return;
        resumenPrecio = helper.prepararResumen(detallesSeleccionados);
    }

    public void quitarProducto(DetalleCotizacion detalle) {
        detallesSeleccionados.remove(detalle);
        mensajeExito = "Producto eliminado. El total se actualizó.";
        verPrecioTotal();
    }

    public void mostrarConfirmacion() { confirmarPedido = true; }
    public void cancelarConfirmacion() { confirmarPedido = false; }
    public boolean isConfirmarPedido() { return confirmarPedido; }
    public Cotizacion getPedidoConfirmado() { return pedidoConfirmado; }

    public void enviarCotizacion() {
        mensajeErrorPrecio = null;
        mensajeExito = null;
        try {
            if (detallesSeleccionados.isEmpty()) {
                throw new NegocioException("Agrega al menos un producto antes de enviar.");
            }
            Cotizacion resumen = helper.prepararResumen(detallesSeleccionados);
            mx.lilapp.entity.Pedido pedido = helper.solicitarPedido(resumen);
            String folio = String.format("PED-%04d", pedido.getIdPedido());
            pedidoConfirmado = resumen;
            confirmarPedido = false;
            detallesSeleccionados.clear();
            resumenPrecio = null;
            mensajeExito = "Pedido solicitado correctamente. Folio: " + folio;
        } catch (NegocioException e) {
            mensajeErrorPrecio = e.getMessage();
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudo guardar la cotización", e);
            mensajeErrorPrecio = "No se pudo guardar la cotización. Inténtalo de nuevo.";
        }
    }

    public void agregarOtroProducto() {
        limpiarFormulario();
        productoSeleccionado = null;
        confirmarPedido = false;
        pedidoConfirmado = null;
        mensajeExito = null;
        paso = PASO_CATALOGO;
    }

    /** Productos del catalogo que coinciden con el filtro de tipo. */
    public List<Producto> getProductosVisibles() {
        return productos.stream()
                .filter(p -> tipoFiltro == null || tipoFiltro.equals(p.getTipoProducto().getIdTipodeProducto()))
                .collect(Collectors.toList());
    }

    /** Indica si el producto es el elegido en el catalogo. */
    public boolean esSeleccionado(Producto producto) {
        return productoSeleccionado != null && productoSeleccionado.getIdProducto().equals(producto.getIdProducto());
    }

    /** Indica si el producto elegido se cotiza por talla. */
    public boolean isRequiereTalla() {
        return helper.requiereTalla(productoSeleccionado);
    }

    public List<String> getTallas() { return FacadeCotizacion.TALLAS; }
    public int getPaso() { return paso; }
    public List<TipoProducto> getTiposProducto() { return tiposProducto; }
    public Integer getTipoFiltro() { return tipoFiltro; }
    public Producto getProductoSeleccionado() { return productoSeleccionado; }
    public Cotizacion getCotizacion() { return cotizacion; }
    public List<DetalleCotizacion> getDetallesSeleccionados() { return detallesSeleccionados; }
    public Cotizacion getResumenPrecio() { return resumenPrecio; }
    public List<DetalleCotizacion> getDetallesPrecioTotal() { return resumenPrecio == null ? List.of() : resumenPrecio.getDetalles(); }
    public String getMensajeExito() { return mensajeExito; }
    public String getMensajeErrorPrecio() { return mensajeErrorPrecio; }
    public Map<String, String> getErrores() { return errores; }
    public String getMensajeError() { return mensajeError; }
    public String getCantidad() { return cantidad; }
    public void setCantidad(String cantidad) { this.cantidad = cantidad; }
    public String getTalla() { return talla; }
    public void setTalla(String talla) { this.talla = talla; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public String getEspecificaciones() { return especificaciones; }
    public void setEspecificaciones(String especificaciones) { this.especificaciones = especificaciones; }
}
