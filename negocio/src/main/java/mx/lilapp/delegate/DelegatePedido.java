package mx.lilapp.delegate;

import mx.lilapp.entity.Pedido;
import mx.lilapp.persistence.integration.ServiceLocator;
import mx.lilapp.entity.EstatusPedido;
import mx.lilapp.entity.Producto;

import java.util.List;

public class DelegatePedido {

    public void guardar(Pedido pedido) {
        ServiceLocator.getInstancePedidoDAO().save(pedido);
    }

    public List<Pedido> listarVigentes() {
        return ServiceLocator.getInstancePedidoDAO().listarVigentes();
    }

    public Pedido buscarConDetalles(Integer idPedido) {
        return ServiceLocator.getInstancePedidoDAO().buscarConDetalles(idPedido);
    }

    public void cambiarEstatus(Integer idPedido, EstatusPedido estatus) {
        ServiceLocator.getInstancePedidoDAO().cambiarEstatus(idPedido, estatus);
    }

    public List<Producto> listarProductosActivos() {
        return ServiceLocator.getInstanceProductoDAO().buscarActivosConTipo();
    }

    public Producto buscarProducto(Integer idProducto) {
        return ServiceLocator.getInstanceProductoDAO().find(idProducto);
    }

    public void modificar(Integer idPedido, String tipoTrabajo, EstatusPedido estatus,
                          List<Integer> idsDetalle, List<Integer> idsProducto, List<Integer> cantidades) {
        ServiceLocator.getInstancePedidoDAO().modificar(idPedido, tipoTrabajo, estatus,
                idsDetalle, idsProducto, cantidades);
    }
}
