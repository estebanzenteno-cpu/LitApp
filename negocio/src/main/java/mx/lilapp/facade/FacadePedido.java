package mx.lilapp.facade;

import mx.lilapp.delegate.DelegatePedido;
import mx.lilapp.entity.Pedido;
import mx.lilapp.exception.NegocioException;

import java.util.List;

public class FacadePedido {

    public static final String MSG_SIN_PEDIDOS = "No hay pedidos registrados.";
    public static final String MSG_ERROR_CONSULTA = "No se pudo cargar la lista de pedidos. Inténtalo de nuevo.";
    public static final String MSG_PEDIDO_NO_EXISTE = "El pedido ya no existe.";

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
}
