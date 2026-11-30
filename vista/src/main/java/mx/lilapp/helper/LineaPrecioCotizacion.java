package mx.lilapp.helper;

import java.io.Serializable;

/** Datos mínimos de un producto cotizado para preparar el resumen de precio. */
public class LineaPrecioCotizacion implements Serializable {

    private final Integer idProducto;
    private final String nombreProducto;
    private final Integer cantidad;

    public LineaPrecioCotizacion(Integer idProducto, String nombreProducto, Integer cantidad) {
        this.idProducto = idProducto;
        this.nombreProducto = nombreProducto;
        this.cantidad = cantidad;
    }

    public Integer getIdProducto() { return idProducto; }
    public String getNombreProducto() { return nombreProducto; }
    public Integer getCantidad() { return cantidad; }
}
