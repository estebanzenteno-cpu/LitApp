package mx.lilapp.persistence.dao;

import mx.lilapp.entity.Archivo;
import mx.lilapp.entity.Cliente;
import mx.lilapp.entity.Estatus;
import mx.lilapp.persistence.persistence.AbstractDAO;
import mx.lilapp.persistence.persistence.HibernateUtil;
import jakarta.persistence.EntityManager;

import java.util.List;

public class ArchivoDAO extends AbstractDAO<Archivo> {

    /** Indica que este DAO trabaja con la entidad Archivo. */
    public ArchivoDAO() {
        super(Archivo.class);
    }

    /** Guarda el archivo (con la fecha actual ya asignada) en la base de datos. */
    public void guardar(Archivo archivo) {
        save(archivo);
    }

    /** Busca un archivo por su id junto con su cliente; devuelve null si no existe. */
    public Archivo buscarPorId(Integer idArchivo) {
        if (idArchivo == null) {
            return null;
        }
        EntityManager em = HibernateUtil.nuevoEntityManager();
        try {
            return em.createQuery(
                            "SELECT a FROM Archivo a JOIN FETCH a.cliente WHERE a.idArchivo = :id", Archivo.class)
                    .setParameter("id", idArchivo)
                    .getResultStream()
                    .findFirst()
                    .orElse(null);
        } finally {
            em.close();
        }
    }

    /** Actualiza nombre, descripcion, cliente y ruta del archivo (la ruta solo si viene una nueva). */
    public void modificarExistente(Archivo datos) {
        runInTransaction(em -> {
            Archivo existente = em.find(Archivo.class, datos.getIdArchivo());
            if (existente == null) {
                throw new IllegalArgumentException("El archivo ya no existe.");
            }
            existente.setNombre(datos.getNombre());
            existente.setDescripcion(datos.getDescripcion());
            existente.setCliente(em.find(Cliente.class, datos.getCliente().getIdCliente()));
            if (datos.getArchivoCdr() != null) {
                existente.setArchivoCdr(datos.getArchivoCdr());
            }
        });
    }

    /** Elimina el archivo con el id indicado. */
    public void eliminar(Integer idArchivo) {
        runInTransaction(em -> {
            Archivo existente = em.find(Archivo.class, idArchivo);
            if (existente == null) {
                throw new IllegalArgumentException("El archivo ya no existe.");
            }
            em.remove(existente);
        });
    }

    /** Devuelve los archivos activos con su cliente, del mas reciente al mas antiguo. */
    public List<Archivo> listarArchivos() {
        EntityManager em = HibernateUtil.nuevoEntityManager();
        try {
            return em.createQuery(
                            "SELECT a FROM Archivo a JOIN FETCH a.cliente "
                                    + "WHERE a.estatus = :estatus ORDER BY a.fecha DESC, a.idArchivo DESC",
                            Archivo.class)
                    .setParameter("estatus", Estatus.activo)
                    .getResultList();
        } finally {
            em.close();
        }
    }
}
