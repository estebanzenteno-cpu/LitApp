package mx.lilapp.persistence.dao;

import mx.lilapp.entity.TipoProducto;
import mx.lilapp.persistence.persistence.AbstractDAO;
import jakarta.persistence.EntityManager;
import mx.lilapp.persistence.persistence.HibernateUtil;
import java.util.List;

public class TipoProductoDAO extends AbstractDAO<TipoProducto> {

    /** Indica que este DAO trabaja con la entidad TipoProducto. */
    public TipoProductoDAO() {
        super(TipoProducto.class);
    }

    public boolean existeNombre(String nombre) {
        return existeNombre(nombre, null);
    }

    public boolean existeNombre(String nombre, Integer idExcluir) {
        EntityManager em = HibernateUtil.nuevoEntityManager();
        try {
            Long total = em.createQuery(
                            "SELECT COUNT(t) FROM TipoProducto t WHERE LOWER(t.nombreProducto) = LOWER(:nombre) "
                                    + "AND (:id IS NULL OR t.idTipodeProducto <> :id)",
                            Long.class)
                    .setParameter("nombre", nombre)
                    .setParameter("id", idExcluir)
                    .getSingleResult();
            return total > 0;
        } finally {
            em.close();
        }
    }

    public List<TipoProducto> buscarPorNombre(String nombre) {
        EntityManager em = HibernateUtil.nuevoEntityManager();
        try {
            String patron = "%" + (nombre == null ? "" : nombre.strip().toLowerCase()) + "%";
            return em.createQuery(
                            "SELECT DISTINCT t FROM TipoProducto t LEFT JOIN FETCH t.proveedores "
                                    + "WHERE LOWER(t.nombreProducto) LIKE :patron "
                                    + "ORDER BY t.nombreProducto",
                            TipoProducto.class)
                    .setParameter("patron", patron)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public TipoProducto buscarConProveedores(Integer id) {
        EntityManager em = HibernateUtil.nuevoEntityManager();
        try {
            List<TipoProducto> lista = em.createQuery(
                            "SELECT t FROM TipoProducto t LEFT JOIN FETCH t.proveedores "
                                    + "WHERE t.idTipodeProducto = :id",
                            TipoProducto.class)
                    .setParameter("id", id)
                    .getResultList();
            return lista.isEmpty() ? null : lista.get(0);
        } finally {
            em.close();
        }
    }
}
