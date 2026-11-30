package mx.lilapp.persistence.dao;

import mx.lilapp.entity.Cotizacion;
import mx.lilapp.persistence.persistence.AbstractDAO;

public class CotizacionDAO extends AbstractDAO<Cotizacion> {

    /** Indica que este DAO trabaja con la entidad Cotizacion. */
    public CotizacionDAO() {
        super(Cotizacion.class);
    }

    /** Guarda la cotizacion junto con sus detalles. */
    public void guardar(Cotizacion cotizacion) {
        save(cotizacion);
    }
    public mx.lilapp.entity.Pedido crearPedido(Cotizacion cotizacion) {
        return executeInTransaction(em -> {
            cotizacion.setCliente(em.getReference(mx.lilapp.entity.Cliente.class, cotizacion.getCliente().getIdCliente()));
            cotizacion.setEstatus(mx.lilapp.entity.EstatusCotizacion.enviada);
            em.persist(cotizacion);
            mx.lilapp.entity.Pedido pedido = new mx.lilapp.entity.Pedido();
            pedido.setCliente(cotizacion.getCliente());
            pedido.setCotizacion(cotizacion);
            pedido.setTipoTrabajo("Cotización");
            pedido.setTotal(cotizacion.getTotal());
            for (mx.lilapp.entity.DetalleCotizacion linea : cotizacion.getDetalles()) {
                mx.lilapp.entity.DetallePedido detalle = new mx.lilapp.entity.DetallePedido();
                detalle.setPedido(pedido);
                detalle.setProducto(em.getReference(mx.lilapp.entity.Producto.class, linea.getProducto().getIdProducto()));
                detalle.setCantidad(linea.getCantidad());
                detalle.setPrecioUnitario(linea.getPrecioUnitario());
                pedido.getDetalles().add(detalle);
            }
            em.persist(pedido);
            em.flush();
            return pedido;
        });
    }
}
