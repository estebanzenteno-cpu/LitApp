package mx.lilapp.delegate;

import mx.lilapp.entity.Pedido;
import mx.lilapp.persistence.integration.ServiceLocator;

import java.util.List;

public class DelegatePedido {

    public List<Pedido> listarVigentes() {
        return ServiceLocator.getInstancePedidoDAO().listarVigentes();
    }

    public Pedido buscarConDetalles(Integer idPedido) {
        return ServiceLocator.getInstancePedidoDAO().buscarConDetalles(idPedido);
    }
}
