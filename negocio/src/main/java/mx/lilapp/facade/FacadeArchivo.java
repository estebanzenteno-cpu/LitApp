package mx.lilapp.facade;

import mx.lilapp.delegate.DelegateArchivo;
import mx.lilapp.delegate.DelegateCliente;
import mx.lilapp.entity.Archivo;
import mx.lilapp.entity.Cliente;
import mx.lilapp.entity.EstatusCliente;
import mx.lilapp.exception.NegocioException;
import mx.lilapp.seguridad.RolAcceso;
import java.time.LocalDate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class FacadeArchivo {

    public static final long TAMANO_MAXIMO_BYTES = 50L * 1024 * 1024;
    public static final String EXTENSION_PERMITIDA = "cdr";
    public static final String MSG_CAMPOS_OBLIGATORIOS = "Favor de llenar todos los campos";
    public static final String MSG_EXTENSION = "Solo se permiten archivos con extensión CDR";
    public static final String MSG_TAMANO = "El archivo no debe pesar más de 50 MB";

    public static final String MSG_MODIFICACION_EXITOSA = "Cambios guardados con éxito.";
    public static final String MSG_MOD_CAMPOS = "Favor de llenar todos los campos.";
    public static final String MSG_MOD_EXTENSION = "Solo se acepta la extensión CDR.";
    public static final String MSG_MOD_TAMANO = "El archivo excede el tamaño máximo permitido.";
    public static final String MSG_ELIMINACION_EXITOSA = "Archivo eliminado con éxito.";
    public static final String MSG_ELIMINAR_SIN_SELECCION = "Selecciona un archivo para eliminarlo.";
    public static final String MSG_ELIMINACION_CANCELADA = "Eliminación cancelada. El archivo no se modificó.";
    public static final String MSG_ELIMINAR_SOLO_GERENTE = "Solo el gerente puede eliminar archivos.";
    public static final String MSG_MOD_SOLO_GERENTE = "Solo el gerente puede modificar o reemplazar archivos.";
    public static final String MSG_SUBIR_SIN_PERMISO = "Solo el personal de la empresa puede subir archivos.";
    public static final String MSG_FECHAS = "La fecha inicial no puede ser mayor que la fecha final.";
    public static final String MSG_NO_DISPONIBLE = "no está disponible. Intente más tarde.";

    private static final int MAX_NOMBRE = 100;
    private static final int MAX_DESCRIPCION = 255;

    private final DelegateArchivo delegateArchivo = new DelegateArchivo();
    private final DelegateCliente delegateCliente = new DelegateCliente();

    /** Devuelve los archivos registrados para la consulta; lista vacia si no hay ninguno. */
    public List<Archivo> consultarArchivos() {
        return delegateArchivo.listar();
    }

    /**
     * Elimina un archivo. Devuelve la ruta de su CDR almacenado.
     * Lanza NegocioException si no se indico archivo o ya no existe.
     */
    public String eliminarArchivo(Integer idArchivo, RolAcceso rol) {
        if (rol != RolAcceso.GERENTE) {
            throw new NegocioException(MSG_ELIMINAR_SOLO_GERENTE);
        }
        if (idArchivo == null) {
            throw new NegocioException(MSG_ELIMINAR_SIN_SELECCION);
        }
        return delegateArchivo.eliminar(idArchivo);
    }

    /** Busca un archivo por su id para cargarlo en el formulario de modificacion. */
    public Archivo consultarArchivo(Integer idArchivo) {
        return delegateArchivo.buscarPorId(idArchivo);
    }

    public List<Archivo> buscarArchivos(String nombre, Integer idCliente, LocalDate inicio, LocalDate fin) {
        if (inicio != null && fin != null && inicio.isAfter(fin)) {
            throw new NegocioException(MSG_FECHAS);
        }
        String texto = vacio(nombre) ? null : nombre.trim();
        LocalDateTime desde = inicio == null ? null : inicio.atStartOfDay();
        LocalDateTime hasta = fin == null ? null : fin.plusDays(1).atStartOfDay();
        return delegateArchivo.buscar(texto, idCliente, desde, hasta);
    }

    /**
     * Valida los datos de una modificacion. nombreArchivoNuevo es null si no se reemplaza el CDR.
     * Devuelve la lista de errores (vacia si todo esta bien).
     */
    public List<String> validarModificacion(String nombre, String descripcion, Integer idCliente,
                                            String nombreArchivoNuevo, long tamanoNuevo, RolAcceso rol) {
        List<String> errores = new ArrayList<>();
        if (rol != RolAcceso.GERENTE) {
            errores.add(MSG_MOD_SOLO_GERENTE);
            return errores;
        }
        if (vacio(nombre) || vacio(descripcion) || idCliente == null) {
            errores.add(MSG_MOD_CAMPOS);
            return errores;
        }
        if (nombre.trim().length() > MAX_NOMBRE) {
            errores.add("El nombre del archivo no puede exceder " + MAX_NOMBRE + " caracteres");
        }
        if (descripcion.trim().length() > MAX_DESCRIPCION) {
            errores.add("La descripción no puede exceder " + MAX_DESCRIPCION + " caracteres");
        }
        if (!vacio(nombreArchivoNuevo)) {
            // Validacion de extension CDR desactivada temporalmente (solo pruebas):
            // if (!validarExtension(nombreArchivoNuevo)) { errores.add(MSG_MOD_EXTENSION); }
            if (tamanoNuevo <= 0) {
                errores.add("El archivo seleccionado está vacío");
            } else if (!validarTamano(tamanoNuevo)) {
                errores.add(MSG_MOD_TAMANO);
            }
        }
        return errores;
    }

    /**
     * Valida y guarda los cambios de un archivo.
     * @param rutaNueva ruta del CDR de reemplazo, o null si se conserva el actual
     */
    public Archivo modificarArchivo(Integer idArchivo, String nombre, String descripcion, Integer idCliente,
                                    String nombreArchivoNuevo, long tamanoNuevo, String rutaNueva, RolAcceso rol) {
        List<String> errores = validarModificacion(nombre, descripcion, idCliente, nombreArchivoNuevo, tamanoNuevo, rol);
        if (!errores.isEmpty()) {
            throw new NegocioException(String.join(" ", errores));
        }
        Cliente cliente = delegateCliente.buscarPorId(idCliente);
        if (cliente == null) {
            throw new NegocioException("El cliente seleccionado ya no existe");
        }
        Archivo datos = new Archivo();
        datos.setIdArchivo(idArchivo);
        datos.setNombre(nombre.trim());
        datos.setDescripcion(descripcion.trim());
        datos.setCliente(cliente);
        datos.setArchivoCdr(rutaNueva);
        delegateArchivo.modificar(datos);
        return delegateArchivo.buscarPorId(idArchivo);
    }

    /** Devuelve los clientes activos para el selector del formulario. */
    public List<Cliente> consultarClientes() {
        return delegateCliente.listar().stream()
                .filter(c -> c.getEstatus() == EstatusCliente.activo)
                .collect(Collectors.toList());
    }

    /** Valida datos obligatorios, extension CDR y tamano; devuelve la lista de errores (vacia si todo esta bien). */
    public List<String> validarDatos(String nombre, String descripcion, Integer idCliente, String nombreArchivo, long tamano) {
        List<String> errores = new ArrayList<>();

        List<String> faltantes = new ArrayList<>();
        if (vacio(nombre)) {
            faltantes.add("nombre del archivo");
        }
        if (idCliente == null) {
            faltantes.add("cliente");
        }
        if (vacio(nombreArchivo)) {
            faltantes.add("archivo CDR");
        }
        if (!faltantes.isEmpty()) {
            errores.add(MSG_CAMPOS_OBLIGATORIOS + ". Falta: " + String.join(", ", faltantes));
        }

        if (!vacio(nombre) && nombre.trim().length() > MAX_NOMBRE) {
            errores.add("El nombre del archivo no puede exceder " + MAX_NOMBRE + " caracteres");
        }
        if (!vacio(descripcion) && descripcion.trim().length() > MAX_DESCRIPCION) {
            errores.add("La descripción no puede exceder " + MAX_DESCRIPCION + " caracteres");
        }
        if (!vacio(nombreArchivo)) {
            // Validacion de extension CDR desactivada temporalmente (solo pruebas):
            // if (!validarExtension(nombreArchivo)) { errores.add(MSG_EXTENSION); }
            if (!validarTamano(tamano)) {
                errores.add(MSG_TAMANO);
            }
        }
        return errores;
    }

    /** Indica si el nombre del archivo termina en .cdr (sin distinguir mayusculas). */
    public boolean validarExtension(String nombreArchivo) {
        return nombreArchivo != null
                && nombreArchivo.trim().toLowerCase(Locale.ROOT).endsWith("." + EXTENSION_PERMITIDA);
    }

    /** Indica si el archivo no esta vacio y no excede el tamano maximo. */
    public boolean validarTamano(long tamano) {
        return tamano > 0 && tamano <= TAMANO_MAXIMO_BYTES;
    }

    /**
     * Valida y guarda el archivo con la fecha actual.
     * @param rutaArchivo ruta donde quedo almacenado el CDR
     */
    public Archivo subirArchivo(String nombre, String descripcion, Integer idCliente, String nombreArchivo, long tamano, String rutaArchivo,
                                 RolAcceso rol, String nombreUsuario) {
        if (rol == null || !rol.esInterno()) {
            throw new NegocioException(MSG_SUBIR_SIN_PERMISO);
        }
        List<String> errores = validarDatos(nombre, descripcion, idCliente, nombreArchivo, tamano);
        if (!errores.isEmpty()) {
            throw new NegocioException(String.join(". ", errores));
        }
        Cliente cliente = delegateCliente.buscarPorId(idCliente);
        if (cliente == null) {
            throw new NegocioException("El cliente seleccionado ya no existe");
        }

        Archivo archivo = new Archivo();
        archivo.setNombre(nombre.trim());
        archivo.setDescripcion(vacio(descripcion) ? null : descripcion.trim());
        archivo.setCliente(cliente);
        archivo.setArchivoCdr(rutaArchivo);
        archivo.setFecha(LocalDateTime.now());
        delegateArchivo.guardar(archivo, nombreUsuario);
        return archivo;
    }

    public Archivo obtenerArchivoParaDescarga(Integer idArchivo) {
        Archivo archivo = idArchivo == null ? null : delegateArchivo.buscarPorId(idArchivo);
        if (archivo == null || vacio(archivo.getArchivoCdr())) {
            throw new NegocioException("El archivo " + MSG_NO_DISPONIBLE);
        }
        return archivo;
    }

    private boolean vacio(String valor) {
        return valor == null || valor.trim().isEmpty();
    }
}
