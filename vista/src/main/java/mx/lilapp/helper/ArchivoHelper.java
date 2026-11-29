package mx.lilapp.helper;

import mx.lilapp.entity.Archivo;
import mx.lilapp.entity.Cliente;
import mx.lilapp.facade.FacadeArchivo;
import mx.lilapp.integration.ServiceFacadeLocator;
import mx.lilapp.seguridad.RolAcceso;
import mx.lilapp.ui.LoginBeanUI;
import jakarta.faces.context.FacesContext;
import java.time.LocalDate;

import java.io.IOException;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class ArchivoHelper implements Serializable {

    public static final String MSG_SUBIDA_EXITOSA = "Archivo subido con éxito";

    private static final Path CARPETA_ARCHIVOS = Paths.get(System.getProperty(
            "lilapp.archivos.dir",
            Paths.get(System.getProperty("user.home"), "lilapp", "archivos").toString()));

    /** Rol del usuario en sesion; null si no hay sesion. */
    private RolAcceso rol() {
        return (RolAcceso) FacesContext.getCurrentInstance().getExternalContext()
                .getSessionMap().get(LoginBeanUI.ROL_SESION);
    }

    /** Nombre del usuario en sesion; null si no hay sesion. */
    private String usuario() {
        return (String) FacesContext.getCurrentInstance().getExternalContext()
                .getSessionMap().get(LoginBeanUI.USUARIO_SESION);
    }

    /** Devuelve los clientes que se pueden elegir en el formulario. */
    public List<Cliente> listarClientes() {
        return ServiceFacadeLocator.getInstanceFacadeArchivo().consultarClientes();
    }

    /** Devuelve los archivos registrados, del mas reciente al mas antiguo. */
    public List<Archivo> listarArchivos() {
        return ServiceFacadeLocator.getInstanceFacadeArchivo().consultarArchivos();
    }

    public List<Archivo> buscarArchivos(String nombre, Integer idCliente, LocalDate inicio, LocalDate fin) {
        return ServiceFacadeLocator.getInstanceFacadeArchivo().buscarArchivos(nombre, idCliente, inicio, fin);
    }

    /** Valida los datos capturados; devuelve la lista de errores (vacia si es correcto). */
    public List<String> validar(String nombre, String descripcion, Integer idCliente, String nombreArchivo, long tamano) {
        return ServiceFacadeLocator.getInstanceFacadeArchivo()
                .validarDatos(nombre, descripcion, idCliente, nombreArchivo, tamano);
    }

    /** Guarda el CDR en disco y registra el archivo; si el registro falla borra el CDR. */
    public Archivo subir(String nombre, String descripcion, Integer idCliente, String nombreArchivo, byte[] contenido) throws IOException {
        // Se valida antes de escribir en disco para no dejar archivos huerfanos.
        FacadeArchivo facade = ServiceFacadeLocator.getInstanceFacadeArchivo();
        long tamano = contenido == null ? 0 : contenido.length;
        List<String> errores = facade.validarDatos(nombre, descripcion, idCliente, nombreArchivo, tamano);
        if (!errores.isEmpty()) {
            throw new mx.lilapp.exception.NegocioException(String.join(". ", errores));
        }

        Files.createDirectories(CARPETA_ARCHIVOS);
        // La BD (ck_archivo_cdr) exige que la ruta termine en .cdr, sin importar el archivo original.
        Path destino = CARPETA_ARCHIVOS.resolve(UUID.randomUUID() + "." + FacadeArchivo.EXTENSION_PERMITIDA);
        Files.write(destino, contenido);
        try {
            return facade.subirArchivo(nombre, descripcion, idCliente, nombreArchivo, tamano, destino.toString(),
                    rol(), usuario());
        } catch (RuntimeException e) {
            Files.deleteIfExists(destino);
            throw e;
        }
    }

    /** Elimina el archivo de la base de datos y despues su CDR del servidor (si falla el borrado en disco no se interrumpe). */
    public void eliminar(Integer idArchivo) {
        String ruta = ServiceFacadeLocator.getInstanceFacadeArchivo().eliminarArchivo(idArchivo, rol());
        if (ruta != null) {
            try {
                Files.deleteIfExists(Paths.get(ruta));
            } catch (IOException | RuntimeException e) {
                System.err.println("No se pudo borrar el CDR del servidor: " + ruta);
            }
        }
    }

    /** Carga un archivo por su id; null si ya no existe. */
    public Archivo buscarArchivo(Integer idArchivo) {
        return ServiceFacadeLocator.getInstanceFacadeArchivo().consultarArchivo(idArchivo);
    }

    public Archivo obtenerParaDescarga(Integer idArchivo) {
        Archivo archivo = ServiceFacadeLocator.getInstanceFacadeArchivo().obtenerArchivoParaDescarga(idArchivo);
        if (!Files.isRegularFile(Paths.get(archivo.getArchivoCdr()))) {
            throw new mx.lilapp.exception.NegocioException(
                    "El archivo \"" + nombreDescarga(archivo) + "\" " + FacadeArchivo.MSG_NO_DISPONIBLE);
        }
        return archivo;
    }

    public String nombreDescarga(Archivo archivo) {
        String nombre = archivo.getNombre() == null ? "archivo" : archivo.getNombre().trim();
        nombre = nombre.replaceAll("[\\\\/:*?\"<>|]", "_");
        return nombre.toLowerCase(Locale.ROOT).endsWith(".cdr") ? nombre : nombre + ".cdr";
    }

    /** Valida los datos de una modificacion; devuelve la lista de errores. */
    public List<String> validarModificacion(String nombre, String descripcion, Integer idCliente,
                                            String nombreNuevo, long tamanoNuevo) {
        return ServiceFacadeLocator.getInstanceFacadeArchivo()
                .validarModificacion(nombre, descripcion, idCliente, nombreNuevo, tamanoNuevo, rol());
    }

    /**
     * Guarda los cambios de un archivo; si se envia un CDR nuevo lo guarda en disco y borra el anterior.
     * Si falla el guardado en base de datos borra el CDR nuevo.
     */
    public Archivo modificar(Integer idArchivo, String nombre, String descripcion, Integer idCliente,
                             String nombreNuevo, byte[] contenidoNuevo) throws IOException {
        FacadeArchivo facade = ServiceFacadeLocator.getInstanceFacadeArchivo();
        long tamano = contenidoNuevo == null ? 0 : contenidoNuevo.length;
        String nombreValidar = contenidoNuevo == null ? null : nombreNuevo;
        // Se valida antes de escribir en disco para no dejar archivos huerfanos.
        List<String> errores = facade.validarModificacion(nombre, descripcion, idCliente, nombreValidar, tamano, rol());
        if (!errores.isEmpty()) {
            throw new mx.lilapp.exception.NegocioException(String.join(" ", errores));
        }
        Archivo actual = facade.consultarArchivo(idArchivo);
        String rutaAnterior = actual == null ? null : actual.getArchivoCdr();

        Path nuevo = null;
        if (contenidoNuevo != null) {
            Files.createDirectories(CARPETA_ARCHIVOS);
            nuevo = CARPETA_ARCHIVOS.resolve(UUID.randomUUID() + "." + FacadeArchivo.EXTENSION_PERMITIDA);
            Files.write(nuevo, contenidoNuevo);
        }
        Archivo modificado;
        try {
            modificado = facade.modificarArchivo(idArchivo, nombre, descripcion, idCliente,
                    nombreValidar, tamano, nuevo == null ? null : nuevo.toString(), rol());
        } catch (RuntimeException e) {
            if (nuevo != null) {
                Files.deleteIfExists(nuevo);
            }
            throw e;
        }
        if (nuevo != null && rutaAnterior != null) {
            Files.deleteIfExists(Paths.get(rutaAnterior));
        }
        return modificado;
    }

    /** Une nombres y apellidos del cliente en un solo texto. */
    public String nombreCompleto(Cliente c) {
        StringBuilder sb = new StringBuilder();
        for (String parte : new String[]{c.getNombres(), c.getApellidoPaterno(), c.getApellidoMaterno()}) {
            if (parte != null && !parte.trim().isEmpty()) {
                if (sb.length() > 0) {
                    sb.append(' ');
                }
                sb.append(parte.trim());
            }
        }
        return sb.toString();
    }

    /** Da formato legible al tamano: "2.4 MB", "350 KB" o "120 B". */
    public String formatearTamano(long bytes) {
        if (bytes >= 1024 * 1024) {
            return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
        }
        if (bytes >= 1024) {
            return String.format(Locale.US, "%.0f KB", bytes / 1024.0);
        }
        return bytes + " B";
    }
}
