package mx.lilapp.persistence.dao;

import mx.lilapp.entity.TipoProducto;
import mx.lilapp.persistence.persistence.AbstractDAO;
import jakarta.persistence.EntityManager;
import mx.lilapp.persistence.persistence.HibernateUtil;

public class TipoProductoDAO extends AbstractDAO<TipoProducto> {

    /** Indica que este DAO trabaja con la entidad TipoProducto. */
    public TipoProductoDAO() {
        super(TipoProducto.class);
    }

    public boolean existeNombre(String nombre) {
        EntityManager em = HibernateUtil.nuevoEntityManager();
        try {
            Long total = em.createQuery(
                            "SELECT COUNT(t) FROM TipoProducto t WHERE LOWER(t.nombreProducto) = LOWER(:nombre)",
                            Long.class)
                    .setParameter("nombre", nombre)
                    .getSingleResult();
            return total > 0;
        } finally {
            em.close();
        }
    }
}
