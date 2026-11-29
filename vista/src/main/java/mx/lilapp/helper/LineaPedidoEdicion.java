package mx.lilapp.helper;

import java.io.Serializable;
import java.math.BigDecimal;

/** Datos editables de una línea del pedido para el formulario PrimeFaces. */
public class LineaPedidoEdicion implements Serializable {
    private Integer idDetallePedido;
    private Integer idProducto;
    private Integer idProductoOriginal;
    private Integer cantidad;
    private String nombreProducto;
    private BigDecimal precioUnitario;

    public Integer getIdDetallePedido() { return idDetallePedido; }
    public void setIdDetallePedido(Integer idDetallePedido) { this.idDetallePedido = idDetallePedido; }
    public Integer getIdProducto() { return idProducto; }
    public void setIdProducto(Integer idProducto) { this.idProducto = idProducto; }
    public Integer getIdProductoOriginal() { return idProductoOriginal; }
    public void setIdProductoOriginal(Integer idProductoOriginal) { this.idProductoOriginal = idProductoOriginal; }
    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }
    public String getNombreProducto() { return nombreProducto; }
    public void setNombreProducto(String nombreProducto) { this.nombreProducto = nombreProducto; }
    public BigDecimal getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(BigDecimal precioUnitario) { this.precioUnitario = precioUnitario; }
}
