package mx.lilapp.persistence.dao;

import jakarta.persistence.EntityManager;
import mx.lilapp.entity.Estatus;
import mx.lilapp.entity.Producto;
import mx.lilapp.persistence.persistence.AbstractDAO;
import mx.lilapp.persistence.persistence.HibernateUtil;

import java.util.List;

public class ProductoDAO extends AbstractDAO<Producto> {

    /** Indica que este DAO trabaja con la entidad Producto. */
    public ProductoDAO() {
        super(Producto.class);
    }

    /** Devuelve los productos activos con su tipo, ordenados por nombre. */
    public List<Producto> buscarActivosConTipo() {
        EntityManager em = HibernateUtil.nuevoEntityManager();
        try {
            return em.createQuery(
                            "SELECT p FROM Producto p JOIN FETCH p.tipoProducto "
                                    + "WHERE p.estatus = :estatus ORDER BY p.nombre", Producto.class)
                    .setParameter("estatus", Estatus.activo)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    /** Consulta en una sola operación los productos activos seleccionados para una cotización. */
    public List<Producto> buscarActivosPorIds(List<Integer> idsProducto) {
        if (idsProducto == null || idsProducto.isEmpty()) {
            return List.of();
        }
        EntityManager em = HibernateUtil.nuevoEntityManager();
        try {
            return em.createQuery(
                            "SELECT p FROM Producto p WHERE p.estatus = :estatus AND p.idProducto IN :ids",
                            Producto.class)
                    .setParameter("estatus", Estatus.activo)
                    .setParameter("ids", idsProducto)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    /** Busca un producto leyendo siempre de la base, para obtener su precio vigente; null si no existe. */
    @Override
    public Producto find(Object id) {
        EntityManager em = HibernateUtil.nuevoEntityManager();
        try {
            return em.find(Producto.class, id);
        } finally {
            em.close();
        }
    }
}
