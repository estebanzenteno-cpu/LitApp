package mx.lilapp.facade;

import mx.lilapp.delegate.DelegatePedido;
import mx.lilapp.entity.Pedido;
import mx.lilapp.exception.NegocioException;
import mx.lilapp.entity.EstatusPedido;
import mx.lilapp.entity.Estatus;
import mx.lilapp.entity.Producto;

import java.util.List;
import java.util.HashSet;
import java.util.Set;

public class FacadePedido {

    public static final String MSG_SIN_PEDIDOS = "No hay pedidos registrados.";
    public static final String MSG_ERROR_CONSULTA = "No se pudo cargar la lista de pedidos. Inténtalo de nuevo.";
    public static final String MSG_PEDIDO_NO_EXISTE = "El pedido ya no existe.";
    public static final String MSG_SOLO_GERENTE = "Solo el gerente puede eliminar pedidos.";
    public static final String MSG_ELIMINACION_EXITOSA = "Pedido eliminado con éxito. La lista se actualizó.";
    public static final String MSG_ERROR_ELIMINAR = "No se pudo eliminar el pedido. Inténtalo de nuevo.";
    public static final String MSG_MODIFICACION_EXITOSA = "Pedido actualizado correctamente.";

    private final DelegatePedido delegatePedido = new DelegatePedido();

    public Pedido registrarPedido(Integer idCliente, String tipoTrabajo, boolean usuarioInterno) {
        if (!usuarioInterno) throw new NegocioException("No tienes permiso para registrar pedidos.");
        if (idCliente == null) throw new NegocioException("Selecciona un cliente.");
        String tipo = tipoTrabajo == null ? "" : tipoTrabajo.strip();
        if (tipo.isEmpty() || tipo.length() > 50) throw new NegocioException("Escribe un tipo de trabajo de hasta 50 caracteres.");
        mx.lilapp.entity.Cliente cliente = new mx.lilapp.delegate.DelegateCliente().buscarPorId(idCliente);
        if (cliente == null || cliente.getEstatus() != mx.lilapp.entity.EstatusCliente.activo)
            throw new NegocioException("Selecciona un cliente activo.");
        Pedido pedido = new Pedido();
        pedido.setCliente(cliente);
        pedido.setTipoTrabajo(tipo);
        delegatePedido.guardar(pedido);
        return pedido;
    }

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

    public Pedido obtenerParaRecibo(Integer idPedido, boolean usuarioInterno) {
        if (!usuarioInterno) throw new NegocioException("No tienes permiso para generar recibos.");
        Pedido pedido = obtenerDetalle(idPedido);
        if (pedido.getDetalles() == null || pedido.getDetalles().isEmpty()) {
            throw new NegocioException("El pedido no tiene productos registrados.");
        }
        return pedido;
    }

    public ReciboGenerado generarRecibo(Integer idPedido, boolean usuarioInterno) {
        Pedido pedido = obtenerParaRecibo(idPedido, usuarioInterno);
        return new ReciboGenerado(pedido, new mx.lilapp.recibo.GeneradorRecibo().generar(pedido));
    }

    public record ReciboGenerado(Pedido pedido, byte[] pdf) { }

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

    public void guardarDetalle(Integer id, String tipo, List<mx.lilapp.entity.DetallePedido> lineas,
                               List<mx.lilapp.entity.DetallePedido> originales, boolean usuarioInterno) {
        if (!usuarioInterno) throw new NegocioException("No tienes permiso para agregar productos.");
        if (id == null) throw new NegocioException(MSG_PEDIDO_NO_EXISTE);
        try {
            delegatePedido.guardarDetalle(id, tipo, lineas, originales);
        } catch (IllegalArgumentException e) {
            throw new NegocioException(e.getMessage());
        }
    }

    public List<Producto> listarProductosActivos() { return delegatePedido.listarProductosActivos(); }

    public void modificarPedido(Integer idPedido, String tipoTrabajo, EstatusPedido estatus,
                                List<Integer> idsDetalle, List<Integer> idsProducto,
                                List<Integer> cantidades, boolean usuarioInterno) {
        if (!usuarioInterno) throw new NegocioException("No tienes permiso para modificar pedidos.");
        Pedido pedidoActual = obtenerDetalle(idPedido);
        if (pedidoActual.getEstatus() == EstatusPedido.cancelado || pedidoActual.getEstatus() == EstatusPedido.entregado) {
            throw new NegocioException("Los pedidos cancelados o entregados no se pueden modificar.");
        }
        String tipo = tipoTrabajo == null ? "" : tipoTrabajo.strip();
        if (tipo.isEmpty() || tipo.length() > 50) {
            throw new NegocioException("Escribe un tipo de trabajo de hasta 50 caracteres.");
        }
        if (estatus == null || estatus == EstatusPedido.cancelado || estatus == EstatusPedido.entregado) {
            throw new NegocioException("Selecciona un estatus que se pueda modificar.");
        }
        if (idsDetalle == null || idsProducto == null || cantidades == null
                || idsDetalle.size() != idsProducto.size() || idsDetalle.size() != cantidades.size()) {
            throw new NegocioException("Revisa los productos del pedido.");
        }
        Set<Integer> unicos = new HashSet<>();
        for (int i = 0; i < idsDetalle.size(); i++) {
            Integer idDetalle = idsDetalle.get(i), idProducto = idsProducto.get(i), cantidad = cantidades.get(i);
            if (idDetalle == null || !unicos.add(idDetalle) || idProducto == null
                    || cantidad == null || cantidad < 1 || cantidad > 100000) {
                throw new NegocioException("Cada producto requiere una cantidad válida.");
            }
            Producto producto = delegatePedido.buscarProducto(idProducto);
            if (producto == null || producto.getEstatus() != Estatus.activo) {
                throw new NegocioException("Uno de los productos ya no está disponible.");
            }
        }
        try {
            delegatePedido.modificar(idPedido, tipo, estatus, idsDetalle, idsProducto, cantidades);
        } catch (IllegalArgumentException e) {
            throw new NegocioException(e.getMessage());
        }
    }

    private void validarNoEntregado(Pedido pedido) {
        if (pedido.getEstatus() == EstatusPedido.entregado) {
            throw new NegocioException(String.format(
                    "No se puede eliminar el pedido PED-%04d: ya fue entregado.", pedido.getIdPedido()));
        }
    }
}
