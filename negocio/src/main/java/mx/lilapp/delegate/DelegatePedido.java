package mx.lilapp.delegate;

import mx.lilapp.entity.Pedido;
import mx.lilapp.persistence.integration.ServiceLocator;
import mx.lilapp.entity.EstatusPedido;

import java.util.List;

public class DelegatePedido {

    public List<Pedido> listarVigentes() {
        return ServiceLocator.getInstancePedidoDAO().listarVigentes();
    }

    public Pedido buscarConDetalles(Integer idPedido) {
        return ServiceLocator.getInstancePedidoDAO().buscarConDetalles(idPedido);
    }

    public void cambiarEstatus(Integer idPedido, EstatusPedido estatus) {
        ServiceLocator.getInstancePedidoDAO().cambiarEstatus(idPedido, estatus);
    }
}
