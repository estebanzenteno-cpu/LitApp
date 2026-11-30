package mx.lilapp.delegate;

import mx.lilapp.entity.Cliente;
import mx.lilapp.entity.Cotizacion;
import mx.lilapp.entity.DetalleCotizacion;
import mx.lilapp.entity.Producto;
import mx.lilapp.entity.Usuario;
import mx.lilapp.exception.NegocioException;
import mx.lilapp.persistence.integration.ServiceLocator;

public class DelegateCotizacion {

    /** Arma una cotizacion con una linea del producto y su precio vigente; sin guardarla. */
    public Cotizacion armar(Producto producto, Integer cantidad, String especificaciones) {
        Cotizacion cotizacion = new Cotizacion();
        DetalleCotizacion detalle = new DetalleCotizacion();
        detalle.setCotizacion(cotizacion);
        detalle.setProducto(producto);
        detalle.setCantidad(cantidad);
        detalle.setPrecioUnitario(producto.getPrecio());
        detalle.setEspecificaciones(especificaciones);
        cotizacion.getDetalles().add(detalle);
        return cotizacion;
    }

    /** Guarda la cotizacion ligada al cliente del usuario en sesion (se enlazan por correo). */
    public void guardar(Cotizacion cotizacion, String nombreUsuario) {
        Usuario usuario = nombreUsuario == null ? null
                : ServiceLocator.getInstanceUsuarioDAO().findByNombreUsuario(nombreUsuario);
        Cliente cliente = usuario == null || usuario.getCorreo() == null ? null
                : ServiceLocator.getInstanceClienteDAO().findByCorreo(usuario.getCorreo());
        if (cliente == null) {
            throw new NegocioException("No se pudo identificar al cliente que cotiza");
        }
        cotizacion.setCliente(cliente);
        ServiceLocator.getInstanceCotizacionDAO().guardar(cotizacion);
    }
    public mx.lilapp.entity.Pedido solicitarPedido(Cotizacion cotizacion, String nombreUsuario) {
        Usuario usuario = nombreUsuario == null ? null : ServiceLocator.getInstanceUsuarioDAO().findByNombreUsuario(nombreUsuario);
        Cliente cliente = usuario == null || usuario.getCorreo() == null ? null : ServiceLocator.getInstanceClienteDAO().findByCorreo(usuario.getCorreo());
        if (cliente == null) throw new NegocioException("No se pudo identificar al cliente que cotiza");
        cotizacion.setCliente(cliente);
        return ServiceLocator.getInstanceCotizacionDAO().crearPedido(cotizacion);
    }
}
