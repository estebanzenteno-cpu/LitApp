package mx.lilapp.persistence.dao;

import jakarta.persistence.EntityManager;
import mx.lilapp.entity.Pago;
import mx.lilapp.entity.EstatusPago;
import mx.lilapp.persistence.persistence.AbstractDAO;
import mx.lilapp.persistence.persistence.HibernateUtil;

import java.util.List;

public class PagoDAO extends AbstractDAO<Pago> {

    public List<Pago> listarParaCancelar() {
        EntityManager em = HibernateUtil.nuevoEntityManager();
        try {
            return em.createQuery("SELECT p FROM Pago p JOIN FETCH p.pedido WHERE p.estatus = :activo ORDER BY p.fecha DESC, p.idPago DESC", Pago.class)
                    .setParameter("activo", EstatusPago.activo).getResultList();
        } finally { em.close(); }
    }

    public boolean cancelarSiActivo(Integer idPago) {
        EntityManager em = HibernateUtil.nuevoEntityManager();
        try {
            em.getTransaction().begin();
            int filas = em.createQuery("UPDATE Pago p SET p.estatus = :cancelado WHERE p.idPago = :id AND p.estatus = :activo")
                    .setParameter("cancelado", EstatusPago.cancelado).setParameter("activo", EstatusPago.activo)
                    .setParameter("id", idPago).executeUpdate();
            em.getTransaction().commit();
            return filas == 1;
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally { em.close(); }
    }

    /** Indica que este DAO trabaja con la entidad Pago. */
    public PagoDAO() {
        super(Pago.class);
    }

    /** Guarda un pago nuevo. */
    public void guardar(Pago pago) {
        save(pago);
    }

    /** Devuelve todos los pagos del pedido (vigentes y cancelados) con quien los registro, del mas antiguo al mas reciente. */
    public List<Pago> buscarPorPedido(Integer idPedido) {
        EntityManager em = HibernateUtil.nuevoEntityManager();
        try {
            return em.createQuery(
                            "SELECT p FROM Pago p JOIN FETCH p.usuario "
                                    + "WHERE p.pedido.idPedido = :idPedido ORDER BY p.fecha, p.idPago", Pago.class)
                    .setParameter("idPedido", idPedido)
                    .getResultList();
        } finally {
            em.close();
        }
    }
    public List<mx.lilapp.entity.Pedido> pedidosPorUsuario(String nombre) {
        EntityManager em = HibernateUtil.nuevoEntityManager();
        try {
            return em.createQuery("SELECT p FROM Pedido p WHERE p.cliente.correo IN (SELECT u.correo FROM Usuario u WHERE u.nombreUsuario = :nombre) ORDER BY p.fechaRegistro DESC", mx.lilapp.entity.Pedido.class)
                    .setParameter("nombre", nombre).getResultList();
        } finally { em.close(); }
    }
    public List<Pago> pagosPorUsuario(String nombre) {
        EntityManager em = HibernateUtil.nuevoEntityManager();
        try {
            return em.createQuery("SELECT p FROM Pago p JOIN FETCH p.pedido WHERE p.pedido.cliente.correo IN (SELECT u.correo FROM Usuario u WHERE u.nombreUsuario = :nombre) ORDER BY p.fecha DESC", Pago.class)
                    .setParameter("nombre", nombre).getResultList();
        } finally { em.close(); }
    }
}
