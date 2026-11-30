package mx.lilapp.persistence.dao;

import jakarta.persistence.EntityManager;
import mx.lilapp.entity.Usuario;
import mx.lilapp.persistence.persistence.AbstractDAO;
import mx.lilapp.persistence.persistence.HibernateUtil;

import java.util.List;
import java.util.Locale;

public class UsuarioDAO extends AbstractDAO<Usuario> {

    private static final String CONSULTA_PERSONAL = "SELECT u FROM Usuario u JOIN FETCH u.rol r "
            + "WHERE LOWER(r.nombreRol) IN ('gerente', 'empleado') ";

    public UsuarioDAO() {
        super(Usuario.class);
    }

    public Usuario findByCorreo(String correo) {
        List<Usuario> resultado = getEntityManager()
                .createQuery("SELECT u FROM Usuario u WHERE LOWER(u.correo) = LOWER(:correo)", Usuario.class)
                .setParameter("correo", correo)
                .setMaxResults(1)
                .getResultList();
        return resultado.isEmpty() ? null : resultado.get(0);
    }

    public Usuario findParaLogin(String usuarioOCorreo) {
        EntityManager em = HibernateUtil.nuevoEntityManager();
        try {
            List<Usuario> resultado = em.createQuery("SELECT u FROM Usuario u JOIN FETCH u.rol "
                            + "WHERE LOWER(u.nombreUsuario) = LOWER(:valor)", Usuario.class)
                    .setParameter("valor", usuarioOCorreo)
                    .setMaxResults(1)
                    .getResultList();
            if (resultado.isEmpty()) {
                resultado = em.createQuery("SELECT u FROM Usuario u JOIN FETCH u.rol "
                                + "WHERE LOWER(u.correo) = LOWER(:valor)", Usuario.class)
                        .setParameter("valor", usuarioOCorreo)
                        .setMaxResults(1)
                        .getResultList();
            }
            return resultado.isEmpty() ? null : resultado.get(0);
        } finally {
            em.close();
        }
    }

    public Usuario findByNombreUsuario(String nombreUsuario) {
        List<Usuario> resultado = getEntityManager()
                .createQuery("SELECT u FROM Usuario u WHERE LOWER(u.nombreUsuario) = LOWER(:nombreUsuario)", Usuario.class)
                .setParameter("nombreUsuario", nombreUsuario)
                .setMaxResults(1)
                .getResultList();
        return resultado.isEmpty() ? null : resultado.get(0);
    }

    public List<Usuario> findPersonal() {
        EntityManager em = HibernateUtil.nuevoEntityManager();
        try {
            return em.createQuery(CONSULTA_PERSONAL + "ORDER BY u.nombreUsuario", Usuario.class)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public List<Usuario> findPersonalByTexto(String texto) {
        EntityManager em = HibernateUtil.nuevoEntityManager();
        try {
            return em.createQuery(CONSULTA_PERSONAL
                            + "AND (LOWER(u.nombreUsuario) LIKE :texto OR LOWER(u.correo) LIKE :texto) "
                            + "ORDER BY u.nombreUsuario", Usuario.class)
                    .setParameter("texto", "%" + texto.strip().toLowerCase(Locale.ROOT) + "%")
                    .getResultList();
        } finally {
            em.close();
        }
    }
}
