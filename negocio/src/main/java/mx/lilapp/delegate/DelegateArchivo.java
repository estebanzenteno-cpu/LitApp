package mx.lilapp.delegate;

import mx.lilapp.entity.Archivo;
import mx.lilapp.entity.Usuario;
import mx.lilapp.exception.NegocioException;
import mx.lilapp.persistence.integration.ServiceLocator;
import java.time.LocalDateTime;

import java.util.List;

public class DelegateArchivo {

    /** Guarda un archivo y le asigna el usuario que lo sube. */
    public void guardar(Archivo archivo, String nombreUsuario) {
        Usuario usuario = nombreUsuario == null ? null
                : ServiceLocator.getInstanceUsuarioDAO().findByNombreUsuario(nombreUsuario);
        if (usuario == null) {
            throw new NegocioException("No se pudo identificar al usuario que sube el archivo");
        }
        archivo.setUsuario(usuario);
        ServiceLocator.getInstanceArchivoDAO().guardar(archivo);
    }

    /** Busca un archivo (con su cliente) por su id; null si no existe. */
    public Archivo buscarPorId(Integer idArchivo) {
        return ServiceLocator.getInstanceArchivoDAO().buscarPorId(idArchivo);
    }

    /** Actualiza los datos de un archivo existente. */
    public void modificar(Archivo datos) {
        if (ServiceLocator.getInstanceArchivoDAO().buscarPorId(datos.getIdArchivo()) == null) {
            throw new NegocioException("El archivo que intenta modificar ya no existe");
        }
        ServiceLocator.getInstanceArchivoDAO().modificarExistente(datos);
    }

    /** Elimina un archivo y devuelve la ruta de su CDR para que la vista lo borre del servidor. */
    public String eliminar(Integer idArchivo) {
        Archivo existente = ServiceLocator.getInstanceArchivoDAO().buscarPorId(idArchivo);
        if (existente == null) {
            throw new NegocioException("El archivo seleccionado ya no existe");
        }
        ServiceLocator.getInstanceArchivoDAO().eliminar(idArchivo);
        return existente.getArchivoCdr();
    }

    /** Devuelve los archivos registrados, del mas reciente al mas antiguo. */
    public List<Archivo> listar() {
        return ServiceLocator.getInstanceArchivoDAO().listarArchivos();
    }

    public List<Archivo> buscar(String nombre, Integer idCliente, LocalDateTime desde, LocalDateTime hasta) {
        return ServiceLocator.getInstanceArchivoDAO().buscarConFiltros(nombre, idCliente, desde, hasta);
    }
}
