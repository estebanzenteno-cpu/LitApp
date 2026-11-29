package mx.lilapp.persistence.dao;

import jakarta.persistence.EntityManager;
import mx.lilapp.entity.EstatusPedido;
import mx.lilapp.entity.Estatus;
import mx.lilapp.entity.Pedido;
import mx.lilapp.entity.Producto;
import mx.lilapp.persistence.persistence.AbstractDAO;
import mx.lilapp.persistence.persistence.HibernateUtil;

import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.math.BigDecimal;

public class PedidoDAO extends AbstractDAO<Pedido> {

    public PedidoDAO() {
        super(Pedido.class);
    }

    public List<Pedido> listarVigentes() {
        EntityManager em = HibernateUtil.nuevoEntityManager();
        try {
            return em.createQuery(
                            "SELECT p FROM Pedido p JOIN FETCH p.cliente "
                                    + "WHERE p.estatus <> :cancelado "
                                    + "ORDER BY p.fechaRegistro DESC, p.idPedido DESC",
                            Pedido.class)
                    .setParameter("cancelado", EstatusPedido.cancelado)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public Pedido buscarConDetalles(Integer idPedido) {
        EntityManager em = HibernateUtil.nuevoEntityManager();
        try {
            List<Pedido> lista = em.createQuery(
                            "SELECT DISTINCT p FROM Pedido p JOIN FETCH p.cliente "
                                    + "LEFT JOIN FETCH p.detalles d LEFT JOIN FETCH d.producto "
                                    + "WHERE p.idPedido = :id",
                            Pedido.class)
                    .setParameter("id", idPedido)
                    .getResultList();
            return lista.isEmpty() ? null : lista.get(0);
        } finally {
            em.close();
        }
    }

    public void cambiarEstatus(Integer idPedido, EstatusPedido estatus) {
        EntityManager em = HibernateUtil.nuevoEntityManager();
        try {
            em.getTransaction().begin();
            Pedido pedido = em.find(Pedido.class, idPedido);
            if (pedido == null) {
                throw new IllegalArgumentException("El pedido ya no existe.");
            }
            pedido.setEstatus(estatus);
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    /** Actualiza los datos editables y las líneas del pedido dentro de una transacción. */
    public void modificar(Integer idPedido, String tipoTrabajo, EstatusPedido estatus,
                          List<Integer> idsDetalle, List<Integer> idsProducto, List<Integer> cantidades) {
        EntityManager em = HibernateUtil.nuevoEntityManager();
        try {
            em.getTransaction().begin();
            List<Pedido> encontrados = em.createQuery(
                            "SELECT DISTINCT p FROM Pedido p LEFT JOIN FETCH p.detalles WHERE p.idPedido = :id",
                            Pedido.class)
                    .setParameter("id", idPedido).getResultList();
            if (encontrados.isEmpty()) throw new IllegalArgumentException("El pedido ya no existe.");
            Pedido pedido = encontrados.get(0);
            Map<Integer, mx.lilapp.entity.DetallePedido> detalles = new HashMap<>();
            pedido.getDetalles().forEach(d -> detalles.put(d.getIdDetallePedido(), d));
            if (idsDetalle.size() != idsProducto.size() || idsDetalle.size() != cantidades.size()
                    || idsDetalle.size() != detalles.size()) {
                throw new IllegalArgumentException("Las líneas del pedido cambiaron. Vuelve a abrirlo.");
            }

            BigDecimal total = BigDecimal.ZERO;
            for (int i = 0; i < idsDetalle.size(); i++) {
                mx.lilapp.entity.DetallePedido detalle = detalles.remove(idsDetalle.get(i));
                if (detalle == null) throw new IllegalArgumentException("Una línea del pedido ya no existe.");
                Producto producto = em.find(Producto.class, idsProducto.get(i));
                if (producto == null || producto.getEstatus() != Estatus.activo) {
                    throw new IllegalArgumentException("Uno de los productos ya no está disponible.");
                }
                boolean cambioProducto = !detalle.getProducto().getIdProducto().equals(producto.getIdProducto());
                detalle.setProducto(producto);
                detalle.setCantidad(cantidades.get(i));
                if (cambioProducto) detalle.setPrecioUnitario(producto.getPrecio());
                total = total.add(detalle.getPrecioUnitario().multiply(BigDecimal.valueOf(cantidades.get(i))));
            }
            if (!detalles.isEmpty()) throw new IllegalArgumentException("Vuelve a abrir el pedido para editarlo.");
            pedido.setTipoTrabajo(tipoTrabajo);
            pedido.setEstatus(estatus);
            pedido.setTotal(total);
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally {
            em.close();
        }
    }
}
