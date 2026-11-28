package mx.lilapp.ui;

import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.model.SelectItem;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import mx.lilapp.entity.Archivo;
import mx.lilapp.exception.NegocioException;
import mx.lilapp.facade.FacadeArchivo;
import mx.lilapp.helper.ArchivoHelper;
import org.primefaces.event.FileUploadEvent;
import org.primefaces.model.file.UploadedFile;

import java.io.IOException;
import java.io.Serializable;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

@Named("modificarArchivoUI")
@ViewScoped
public class ModificarArchivoBeanUI implements Serializable {

    private static final Logger LOGGER = Logger.getLogger(ModificarArchivoBeanUI.class.getName());
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private ArchivoHelper helper;

    private List<Archivo> archivos = List.of();
    private boolean consultaFallida;
    private List<SelectItem> opcionesCliente;

    private Integer idArchivo;
    private String archivoActual;
    private String nombre;
    private Integer idCliente;
    private String descripcion;
    private byte[] contenidoNuevo;
    private String nombreArchivoNuevo;

    private boolean guardado;
    private Archivo archivoModificado;
    private String clienteModificado;
    private String archivoMostrado;

    @PostConstruct
    /** Inicializa el helper y carga la lista de archivos. */
    public void init() {
        helper = new ArchivoHelper();
        cargarArchivos();
    }

    /** Consulta los archivos y regresa a la lista (descarta cualquier edicion en curso). */
    public void cargarArchivos() {
        cancelar();
        opcionesCliente = null;
        try {
            List<Archivo> resultado = helper.listarArchivos();
            archivos = resultado == null ? List.of() : resultado;
            consultaFallida = false;
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudieron consultar los archivos", e);
            archivos = List.of();
            consultaFallida = true;
        }
    }

    /** Carga el archivo elegido en el formulario de modificacion. */
    public void seleccionar(Archivo elegido) {
        Archivo archivo = elegido == null ? null : helper.buscarArchivo(elegido.getIdArchivo());
        if (archivo == null) {
            error("El archivo seleccionado ya no existe");
            cargarArchivos();
            return;
        }
        idArchivo = archivo.getIdArchivo();
        nombre = archivo.getNombre();
        idCliente = archivo.getCliente().getIdCliente();
        descripcion = archivo.getDescripcion();
        // Solo se guarda la ruta del servidor; se muestra el nombre del archivo con extension CDR.
        archivoActual = archivo.getNombre() + ".cdr";
        contenidoNuevo = null;
        nombreArchivoNuevo = null;
        guardado = false;
    }

    /** Recibe el CDR de reemplazo y valida su tamano de inmediato. */
    public void seleccionarArchivoNuevo(FileUploadEvent event) {
        UploadedFile archivo = event.getFile();
        List<String> errores = helper.validarModificacion("-", "-", 0, archivo.getFileName(), archivo.getSize());
        if (!errores.isEmpty()) {
            errores.forEach(this::error);
            return;
        }
        contenidoNuevo = archivo.getContent();
        nombreArchivoNuevo = archivo.getFileName();
    }

    /** Valida y guarda los cambios. */
    public void guardarCambios() {
        long tamano = contenidoNuevo == null ? 0 : contenidoNuevo.length;
        List<String> errores = helper.validarModificacion(nombre, descripcion, idCliente,
                contenidoNuevo == null ? null : nombreArchivoNuevo, tamano);
        if (!errores.isEmpty()) {
            errores.forEach(this::error);
            return;
        }
        try {
            archivoModificado = helper.modificar(idArchivo, nombre, descripcion, idCliente,
                    nombreArchivoNuevo, contenidoNuevo);
            clienteModificado = helper.nombreCompleto(archivoModificado.getCliente());
            archivoMostrado = contenidoNuevo == null ? archivoActual : nombreArchivoNuevo;
            guardado = true;
            info(FacadeArchivo.MSG_MODIFICACION_EXITOSA);
        } catch (NegocioException e) {
            error(e.getMessage());
        } catch (IOException e) {
            error("No se pudieron guardar los cambios: no se pudo guardar el archivo en el servidor");
        } catch (RuntimeException e) {
            error("No se pudieron guardar los cambios: " + e.getMessage());
        }
    }

    /** Sale del formulario sin guardar y regresa a la lista. */
    public void cancelar() {
        idArchivo = null;
        archivoActual = null;
        nombre = null;
        idCliente = null;
        descripcion = null;
        contenidoNuevo = null;
        nombreArchivoNuevo = null;
        guardado = false;
        archivoModificado = null;
        clienteModificado = null;
        archivoMostrado = null;
    }

    /** Vuelve a la lista recargandola (tras guardar o cancelar). */
    public void volverALista() {
        cargarArchivos();
    }

    /** Indica si hay un archivo cargado en el formulario o se acaba de guardar. */
    public boolean isEnFormulario() {
        return idArchivo != null || guardado;
    }

    public List<SelectItem> getOpcionesCliente() {
        if (opcionesCliente == null) {
            opcionesCliente = helper.listarClientes().stream()
                    .map(c -> new SelectItem(c.getIdCliente(), helper.nombreCompleto(c)))
                    .collect(Collectors.toList());
        }
        return opcionesCliente;
    }

    public String nombreCliente(Archivo archivo) {
        return helper.nombreCompleto(archivo.getCliente());
    }

    public String fecha(Archivo archivo) {
        return archivo.getFecha() == null ? "" : archivo.getFecha().format(FORMATO_FECHA);
    }

    public String getMensajeVacio() {
        return consultaFallida ? ConsultaArchivoBeanUI.MSG_ERROR : ConsultaArchivoBeanUI.MSG_LISTA_VACIA;
    }

    public String getTamanoMaximo() {
        return helper.formatearTamano(FacadeArchivo.TAMANO_MAXIMO_BYTES);
    }

    public List<Archivo> getArchivos() {
        return archivos;
    }

    public String getArchivoActual() {
        return archivoActual;
    }

    public String getNombreArchivoNuevo() {
        return nombreArchivoNuevo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public Integer getIdCliente() {
        return idCliente;
    }

    public void setIdCliente(Integer idCliente) {
        this.idCliente = idCliente;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public boolean isGuardado() {
        return guardado;
    }

    public Archivo getArchivoModificado() {
        return archivoModificado;
    }

    public String getClienteModificado() {
        return clienteModificado;
    }

    public String getArchivoMostrado() {
        return archivoMostrado;
    }

    private void info(String mensaje) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_INFO, mensaje, null));
    }

    private void error(String mensaje) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_ERROR, mensaje, null));
    }
}
