package mx.lilapp.persistence.dao;

import jakarta.persistence.EntityManager;
import mx.lilapp.entity.EstatusPedido;
import mx.lilapp.entity.Pedido;
import mx.lilapp.persistence.persistence.AbstractDAO;
import mx.lilapp.persistence.persistence.HibernateUtil;

import java.util.List;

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
}
