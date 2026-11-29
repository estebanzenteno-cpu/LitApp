package mx.lilapp.facade;

import mx.lilapp.delegate.DelegatePedido;
import mx.lilapp.entity.Pedido;
import mx.lilapp.exception.NegocioException;
import mx.lilapp.entity.EstatusPedido;

import java.util.List;

public class FacadePedido {

    public static final String MSG_SIN_PEDIDOS = "No hay pedidos registrados.";
    public static final String MSG_ERROR_CONSULTA = "No se pudo cargar la lista de pedidos. Inténtalo de nuevo.";
    public static final String MSG_PEDIDO_NO_EXISTE = "El pedido ya no existe.";
    public static final String MSG_SOLO_GERENTE = "Solo el gerente puede eliminar pedidos.";
    public static final String MSG_ELIMINACION_EXITOSA = "Pedido eliminado con éxito. La lista se actualizó.";
    public static final String MSG_ERROR_ELIMINAR = "No se pudo eliminar el pedido. Inténtalo de nuevo.";

    private final DelegatePedido delegatePedido = new DelegatePedido();

    public List<Pedido> listarPedidos() {
        return delegatePedido.listarVigentes();
    }

    public Pedido obtenerDetalle(Integer idPedido) {
        Pedido pedido = idPedido == null ? null : delegatePedido.buscarConDetalles(idPedido);
        if (pedido == null) {
            throw new NegocioException(MSG_PEDIDO_NO_EXISTE);
        }
        return pedido;
    }

    public Pedido eliminarPedido(Integer idPedido, boolean esGerente) {
        if (!esGerente) {
            throw new NegocioException(MSG_SOLO_GERENTE);
        }
        Pedido pedido = idPedido == null ? null : delegatePedido.buscarConDetalles(idPedido);
        if (pedido == null || pedido.getEstatus() == EstatusPedido.cancelado) {
            throw new NegocioException(MSG_PEDIDO_NO_EXISTE);
        }
        validarNoEntregado(pedido);
        delegatePedido.cambiarEstatus(idPedido, EstatusPedido.cancelado);
        return pedido;
    }

    private void validarNoEntregado(Pedido pedido) {
        if (pedido.getEstatus() == EstatusPedido.entregado) {
            throw new NegocioException(String.format(
                    "No se puede eliminar el pedido PED-%04d: ya fue entregado.", pedido.getIdPedido()));
        }
    }
}
