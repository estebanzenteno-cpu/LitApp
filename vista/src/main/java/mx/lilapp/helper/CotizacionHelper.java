package mx.lilapp.helper;

import mx.lilapp.entity.Cotizacion;
import mx.lilapp.entity.Producto;
import mx.lilapp.facade.FacadeCotizacion;
import mx.lilapp.integration.ServiceFacadeLocator;
import mx.lilapp.ui.LoginBeanUI;
import jakarta.faces.context.FacesContext;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

public class CotizacionHelper implements Serializable {

    public Cotizacion calcularPrecioTotal(List<Integer> ids, List<Integer> cantidades) {
        return ServiceFacadeLocator.getInstanceFacadeCotizacion().calcularPrecioTotal(ids, cantidades);
    }

    /** Devuelve el catalogo de productos activos con su tipo. */
    public List<Producto> listarCatalogo() {
        return ServiceFacadeLocator.getInstanceFacadeProducto().listarCatalogo();
    }

    /** Verifica que se haya elegido un producto; lanza NegocioException si no. */
    public void validarSeleccion(Producto producto) {
        ServiceFacadeLocator.getInstanceFacadeProducto().validarSeleccion(producto);
    }

    /** Indica si el producto se cotiza por talla. */
    public boolean requiereTalla(Producto producto) {
        return ServiceFacadeLocator.getInstanceFacadeCotizacion().requiereTalla(producto);
    }

    /** Valida los datos del formulario y devuelve los errores por campo (vacio si todo es correcto). */
    public Map<String, String> validarCampos(boolean requiereTalla, String cantidad, String talla, String color,
                                             String especificaciones) {
        return ServiceFacadeLocator.getInstanceFacadeCotizacion()
                .validarCampos(requiereTalla, cantidad, talla, color, especificaciones);
    }

    public mx.lilapp.entity.DetalleCotizacion prepararDetalle(Integer id, String cantidad, String talla, String color, String especificaciones) {
        return ServiceFacadeLocator.getInstanceFacadeCotizacion().prepararDetalle(id, cantidad, talla, color, especificaciones);
    }

    public Cotizacion prepararResumen(List<mx.lilapp.entity.DetalleCotizacion> detalles) {
        return ServiceFacadeLocator.getInstanceFacadeCotizacion().prepararResumen(detalles);
    }

    public void guardarCotizacion(Cotizacion cotizacion) {
        String usuario = (String) FacesContext.getCurrentInstance().getExternalContext()
                .getSessionMap().get(LoginBeanUI.USUARIO_SESION);
        ServiceFacadeLocator.getInstanceFacadeCotizacion().guardarCotizacion(cotizacion, usuario);
    }

    public mx.lilapp.entity.Pedido solicitarPedido(Cotizacion cotizacion) {
        String usuario = (String) FacesContext.getCurrentInstance().getExternalContext().getSessionMap().get(LoginBeanUI.USUARIO_SESION);
        return ServiceFacadeLocator.getInstanceFacadeCotizacion().solicitarPedido(cotizacion, usuario);
    }

    /** Calcula y guarda la cotizacion del producto para el usuario en sesion. */
    public Cotizacion cotizar(Integer idProducto, String cantidad, String talla, String color, String especificaciones) {
        String usuario = (String) FacesContext.getCurrentInstance().getExternalContext()
                .getSessionMap().get(LoginBeanUI.USUARIO_SESION);
        return ServiceFacadeLocator.getInstanceFacadeCotizacion()
                .cotizar(idProducto, cantidad, talla, color, especificaciones, usuario);
    }
}
