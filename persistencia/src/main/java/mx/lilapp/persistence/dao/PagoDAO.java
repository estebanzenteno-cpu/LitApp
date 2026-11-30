package mx.lilapp.persistence.dao;

import jakarta.persistence.EntityManager;
import mx.lilapp.entity.Pago;
import mx.lilapp.persistence.persistence.AbstractDAO;
import mx.lilapp.persistence.persistence.HibernateUtil;

import java.util.List;

public class PagoDAO extends AbstractDAO<Pago> {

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
}
