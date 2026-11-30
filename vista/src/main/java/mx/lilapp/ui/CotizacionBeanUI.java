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
import mx.lilapp.helper.LineaPrecioCotizacion;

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
    private final List<LineaPrecioCotizacion> detallesSeleccionados = new ArrayList<>();
    private Cotizacion resumenPrecio;
    private Map<String, String> errores = new HashMap<>();
    private String mensajeError;
    private String mensajeErrorPrecio;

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
            cotizacion = helper.cotizar(productoSeleccionado.getIdProducto(), cantidad, talla, color, especificaciones);
            cotizacion.getDetalles().forEach(detalle -> detallesSeleccionados.add(new LineaPrecioCotizacion(
                    detalle.getProducto().getIdProducto(), detalle.getProducto().getNombre(), detalle.getCantidad())));
            resumenPrecio = null;
            mensajeErrorPrecio = null;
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

    /** Abre el resumen y consulta el precio actual de cada producto del carrito. */
    public void verPrecioTotal() {
        paso = PASO_PRECIO_TOTAL;
        resumenPrecio = null;
        mensajeErrorPrecio = null;
        if (detallesSeleccionados.isEmpty()) {
            return;
        }
        try {
            List<Integer> idsProducto = detallesSeleccionados.stream()
                    .map(LineaPrecioCotizacion::getIdProducto).toList();
            List<Integer> cantidades = detallesSeleccionados.stream()
                    .map(LineaPrecioCotizacion::getCantidad).toList();
            resumenPrecio = helper.calcularPrecioTotal(idsProducto, cantidades);
        } catch (NegocioException e) {
            mensajeErrorPrecio = e.getMessage();
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudo calcular el precio total de la cotización", e);
            mensajeErrorPrecio = "No se pudo calcular el precio total. Inténtalo de nuevo.";
        }
    }

    /** Regresa al catálogo para agregar otro producto sin perder las líneas cotizadas. */
    public void agregarOtroProducto() {
        limpiarFormulario();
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
    public List<LineaPrecioCotizacion> getDetallesSeleccionados() { return detallesSeleccionados; }
    public Cotizacion getResumenPrecio() { return resumenPrecio; }
    public List<mx.lilapp.entity.DetalleCotizacion> getDetallesPrecioTotal() {
        return resumenPrecio == null ? List.of() : resumenPrecio.getDetalles();
    }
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
