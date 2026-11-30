package mx.lilapp.facade;

import mx.lilapp.delegate.DelegateCotizacion;
import mx.lilapp.delegate.DelegateProducto;
import mx.lilapp.entity.DetalleCotizacion;
import mx.lilapp.entity.Cotizacion;
import mx.lilapp.entity.Estatus;
import mx.lilapp.entity.Producto;
import mx.lilapp.exception.NegocioException;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class FacadeCotizacion {

    public static final List<String> TALLAS = List.of("XS", "S", "M", "L", "XL", "XXL");

    public static final String MSG_REVISAR_CAMPOS = "Revisa los campos marcados para continuar.";
    public static final String MSG_CANTIDAD = "La cantidad debe ser un número entero mayor a 0.";
    public static final String MSG_TALLA_OBLIGATORIA = "La talla es obligatoria.";
    public static final String MSG_TALLA_INVALIDA = "La talla seleccionada no es válida.";
    public static final String MSG_COLOR_OBLIGATORIO = "El color es obligatorio.";
    public static final String MSG_COLOR_LARGO = "El color no puede tener más de 50 caracteres.";
    public static final String MSG_ESPECIFICACIONES_LARGO = "Las especificaciones no pueden tener más de 255 caracteres.";
    public static final String MSG_PRODUCTO_NO_DISPONIBLE = "El producto seleccionado ya no está disponible.";

    private static final int MAX_COLOR = 50;
    private static final int MAX_ESPECIFICACIONES = 255;

    private final DelegateProducto delegateProducto = new DelegateProducto();
    private final DelegateCotizacion delegateCotizacion = new DelegateCotizacion();

    public Cotizacion calcularPrecioTotal(List<Integer> ids, List<Integer> cantidades) {
        if (ids == null || cantidades == null || ids.isEmpty() || ids.size() != cantidades.size())
            throw new NegocioException("Agrega productos para calcular el precio total.");
        Cotizacion resumen = new Cotizacion();
        for (int i = 0; i < ids.size(); i++) {
            Integer id = ids.get(i), cantidad = cantidades.get(i);
            if (id == null || cantidad == null || cantidad < 1)
                throw new NegocioException("Revisa los productos y cantidades de la cotización.");
            Producto producto = delegateProducto.buscarPorId(id);
            if (producto == null || producto.getEstatus() != Estatus.activo || producto.getPrecio() == null)
                throw new NegocioException(MSG_PRODUCTO_NO_DISPONIBLE);
            DetalleCotizacion detalle = new DetalleCotizacion();
            detalle.setCotizacion(resumen);
            detalle.setProducto(producto);
            detalle.setCantidad(cantidad);
            detalle.setPrecioUnitario(producto.getPrecio());
            resumen.getDetalles().add(detalle);
        }
        calcularTotales(resumen);
        return resumen;
    }

    /** Indica si el producto se cotiza por talla (solo las camisas). */
    public boolean requiereTalla(Producto producto) {
        return producto != null && producto.getTipoProducto().getNombreProducto().toLowerCase().startsWith("camisa");
    }

    /**
     * Valida los datos del formulario y devuelve los errores por campo (mapa vacio si todo es correcto).
     * La talla solo se valida si el producto la requiere.
     */
    public Map<String, String> validarCampos(boolean requiereTalla, String cantidad, String talla, String color,
                                             String especificaciones) {
        Map<String, String> errores = new LinkedHashMap<>();
        if (convertirCantidad(cantidad) == null) {
            errores.put("cantidad", MSG_CANTIDAD);
        }
        if (requiereTalla && vacio(talla)) {
            errores.put("talla", MSG_TALLA_OBLIGATORIA);
        } else if (requiereTalla && !TALLAS.contains(talla)) {
            errores.put("talla", MSG_TALLA_INVALIDA);
        }
        if (vacio(color)) {
            errores.put("color", MSG_COLOR_OBLIGATORIO);
        } else if (color.strip().length() > MAX_COLOR) {
            errores.put("color", MSG_COLOR_LARGO);
        }
        if (!vacio(especificaciones) && especificaciones.strip().length() > MAX_ESPECIFICACIONES) {
            errores.put("especificaciones", MSG_ESPECIFICACIONES_LARGO);
        }
        return errores;
    }

    /**
     * Calcula la cotizacion de un producto con su precio vigente y la guarda para el cliente del usuario.
     * Lanza NegocioException si los datos son invalidos, el producto ya no esta disponible o no se identifica al cliente.
     */
    public Cotizacion cotizar(Integer idProducto, String cantidad, String talla, String color, String especificaciones,
                              String nombreUsuario) {
        Producto producto = idProducto == null ? null : delegateProducto.buscarPorId(idProducto);
        if (producto == null || producto.getEstatus() != Estatus.activo) {
            throw new NegocioException(MSG_PRODUCTO_NO_DISPONIBLE);
        }
        boolean requiereTalla = requiereTalla(producto);
        if (!validarCampos(requiereTalla, cantidad, talla, color, especificaciones).isEmpty()) {
            throw new NegocioException(MSG_REVISAR_CAMPOS);
        }

        Cotizacion cotizacion = delegateCotizacion.armar(producto, convertirCantidad(cantidad),
                unirEspecificaciones(requiereTalla ? talla : null, color, especificaciones));
        calcularTotales(cotizacion);
        delegateCotizacion.guardar(cotizacion, nombreUsuario);
        return cotizacion;
    }

    /** Prepara una línea sin guardar la cotización. */
    public DetalleCotizacion prepararDetalle(Integer idProducto, String cantidad, String talla, String color, String especificaciones) {
        Producto producto = idProducto == null ? null : delegateProducto.buscarPorId(idProducto);
        if (producto == null || producto.getEstatus() != Estatus.activo || producto.getPrecio() == null) {
            throw new NegocioException(MSG_PRODUCTO_NO_DISPONIBLE);
        }
        boolean requiereTalla = requiereTalla(producto);
        if (!validarCampos(requiereTalla, cantidad, talla, color, especificaciones).isEmpty()) {
            throw new NegocioException(MSG_REVISAR_CAMPOS);
        }
        Cotizacion temporal = delegateCotizacion.armar(producto, convertirCantidad(cantidad),
                unirEspecificaciones(requiereTalla ? talla : null, color, especificaciones));
        calcularTotales(temporal);
        return temporal.getDetalles().get(0);
    }

    public Cotizacion prepararResumen(List<DetalleCotizacion> detalles) {
        Cotizacion resumen = new Cotizacion();
        for (DetalleCotizacion detalle : detalles) {
            detalle.setCotizacion(resumen);
            resumen.getDetalles().add(detalle);
        }
        calcularTotales(resumen);
        return resumen;
    }

    public void guardarCotizacion(Cotizacion cotizacion, String nombreUsuario) {
        if (cotizacion == null || cotizacion.getDetalles().isEmpty()) {
            throw new NegocioException("Agrega al menos un producto antes de enviar.");
        }
        // Vuelve a consultar productos y precios al guardar; no confía en datos del navegador.
        for (DetalleCotizacion detalle : cotizacion.getDetalles()) {
            Producto producto = delegateProducto.buscarPorId(detalle.getProducto().getIdProducto());
            if (producto == null || producto.getEstatus() != Estatus.activo || producto.getPrecio() == null
                    || detalle.getCantidad() == null || detalle.getCantidad() < 1) {
                throw new NegocioException(MSG_PRODUCTO_NO_DISPONIBLE);
            }
            if (producto.getPrecio().compareTo(detalle.getPrecioUnitario()) != 0) {
                throw new NegocioException("El precio de un producto cambió. Vuelve a agregarlo.");
            }
            detalle.setProducto(producto);
        }
        calcularTotales(cotizacion);
        delegateCotizacion.guardar(cotizacion, nombreUsuario);
    }

    public mx.lilapp.entity.Pedido solicitarPedido(Cotizacion cotizacion, String nombreUsuario) {
        validarParaSolicitud(cotizacion);
        return delegateCotizacion.solicitarPedido(cotizacion, nombreUsuario);
    }

    private void validarParaSolicitud(Cotizacion cotizacion) {
        if (cotizacion == null || cotizacion.getDetalles().isEmpty())
            throw new NegocioException("Agrega al menos un producto antes de enviar.");
        for (DetalleCotizacion detalle : cotizacion.getDetalles()) {
            Producto producto = delegateProducto.buscarPorId(detalle.getProducto().getIdProducto());
            if (producto == null || producto.getEstatus() != Estatus.activo || producto.getPrecio() == null || detalle.getCantidad() == null || detalle.getCantidad() < 1)
                throw new NegocioException(MSG_PRODUCTO_NO_DISPONIBLE);
            if (producto.getPrecio().compareTo(detalle.getPrecioUnitario()) != 0)
                throw new NegocioException("El precio de un producto cambió. Vuelve a agregarlo.");
            detalle.setProducto(producto);
        }
        calcularTotales(cotizacion);
    }

    /** Calcula el subtotal de cada linea (cantidad x precio unitario) y el total de la cotizacion. */
    private void calcularTotales(Cotizacion cotizacion) {
        BigDecimal total = BigDecimal.ZERO;
        for (DetalleCotizacion detalle : cotizacion.getDetalles()) {
            BigDecimal subtotal = detalle.getPrecioUnitario().multiply(BigDecimal.valueOf(detalle.getCantidad()));
            detalle.setSubtotal(subtotal);
            total = total.add(subtotal);
        }
        cotizacion.setTotal(total);
    }

    /** Junta talla (si aplica), color y especificaciones adicionales en el texto que guarda el detalle. */
    private String unirEspecificaciones(String talla, String color, String especificaciones) {
        String texto = (talla == null ? "" : "Talla: " + talla + ". ") + "Color: " + color.strip() + ".";
        return vacio(especificaciones) ? texto : texto + " " + especificaciones.strip();
    }

    /** Convierte el texto a un entero mayor a 0; devuelve null si no es valido. */
    private Integer convertirCantidad(String cantidad) {
        if (vacio(cantidad)) {
            return null;
        }
        try {
            int valor = Integer.parseInt(cantidad.strip());
            return valor > 0 ? valor : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private boolean vacio(String valor) {
        return valor == null || valor.isBlank();
    }
}
