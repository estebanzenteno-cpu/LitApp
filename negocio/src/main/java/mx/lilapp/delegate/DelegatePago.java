package mx.lilapp.delegate;

import mx.lilapp.entity.Pago;
import mx.lilapp.entity.Usuario;
import mx.lilapp.exception.NegocioException;
import mx.lilapp.persistence.integration.ServiceLocator;

import java.util.List;

public class DelegatePago {

    public List<Pago> listarParaCancelar() {
        return ServiceLocator.getInstancePagoDAO().listarParaCancelar();
    }

    public boolean cancelarSiActivo(Integer idPago) {
        return ServiceLocator.getInstancePagoDAO().cancelarSiActivo(idPago);
    }

    /** Devuelve los pagos del pedido, vigentes y cancelados. */
    public List<Pago> listarPorPedido(Integer idPedido) {
        return ServiceLocator.getInstancePagoDAO().buscarPorPedido(idPedido);
    }

    /** Guarda el pago a nombre del usuario que lo registra. */
    public void guardar(Pago pago, String nombreUsuario) {
        Usuario usuario = nombreUsuario == null ? null
                : ServiceLocator.getInstanceUsuarioDAO().findByNombreUsuario(nombreUsuario);
        if (usuario == null) {
            throw new NegocioException("No se pudo identificar al usuario que registra el pago");
        }
        pago.setUsuario(usuario);
        ServiceLocator.getInstancePagoDAO().guardar(pago);
    }
    public List<mx.lilapp.entity.Pedido> pedidosDelCliente(String nombre) { return ServiceLocator.getInstancePagoDAO().pedidosPorUsuario(nombre); }
    public List<Pago> pagosDelCliente(String nombre) { return ServiceLocator.getInstancePagoDAO().pagosPorUsuario(nombre); }
}
