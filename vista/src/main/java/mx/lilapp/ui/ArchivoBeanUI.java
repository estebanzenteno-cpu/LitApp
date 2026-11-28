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
import java.util.stream.Collectors;

@Named("archivoUI")
@ViewScoped
public class ArchivoBeanUI implements Serializable {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private ArchivoHelper helper;

    private String nombre;
    private String descripcion;
    private Integer idCliente;
    private byte[] contenido;
    private String nombreArchivo;
    private List<SelectItem> opcionesCliente;

    private boolean subidaExitosa;
    private Archivo archivoSubido;
    private String clienteSubido;
    private String tamanoSubido;

    @PostConstruct
    /** Inicializa el helper y el formulario. */
    public void init() {
        helper = new ArchivoHelper();
        limpiar();
    }

    /** Recibe el CDR elegido en el formulario y lo valida de inmediato. */
    public void seleccionarArchivo(FileUploadEvent event) {
        UploadedFile archivo = event.getFile();
        List<String> errores = helper.validar("-", null, 0, archivo.getFileName(), archivo.getSize());
        // Solo importan los errores de extension y tamano; los datos faltantes se validan al subir.
        errores.removeIf(e -> e.startsWith(FacadeArchivo.MSG_CAMPOS_OBLIGATORIOS));
        if (!errores.isEmpty()) {
            errores.forEach(this::error);
            return;
        }
        contenido = archivo.getContent();
        nombreArchivo = archivo.getFileName();
    }

    /** Valida y sube el archivo capturado. */
    public void subirArchivo() {
        long tamano = contenido == null ? 0 : contenido.length;
        List<String> errores = helper.validar(nombre, descripcion, idCliente, nombreArchivo, tamano);
        if (!errores.isEmpty()) {
            errores.forEach(this::error);
            return;
        }
        try {
            archivoSubido = helper.subir(nombre, descripcion, idCliente, nombreArchivo, contenido);
            clienteSubido = helper.nombreCompleto(archivoSubido.getCliente());
            tamanoSubido = helper.formatearTamano(tamano);
            subidaExitosa = true;
            info(ArchivoHelper.MSG_SUBIDA_EXITOSA);
        } catch (NegocioException e) {
            error(e.getMessage());
        } catch (IOException e) {
            error("No se pudo subir el archivo: no se pudo guardar en el servidor");
        } catch (RuntimeException e) {
            error("No se pudo subir el archivo: " + e.getMessage());
        }
    }

    /** Limpia el formulario y regresa a la captura. */
    public void limpiar() {
        nombre = null;
        descripcion = null;
        idCliente = null;
        contenido = null;
        nombreArchivo = null;
        subidaExitosa = false;
        archivoSubido = null;
        clienteSubido = null;
        tamanoSubido = null;
    }

    /** Recarga la lista de clientes (al volver a entrar a la seccion). */
    public void recargarClientes() {
        opcionesCliente = null;
    }

    public List<SelectItem> getOpcionesCliente() {
        if (opcionesCliente == null) {
            opcionesCliente = helper.listarClientes().stream()
                    .map(c -> new SelectItem(c.getIdCliente(), helper.nombreCompleto(c)))
                    .collect(Collectors.toList());
        }
        return opcionesCliente;
    }

    public String getFechaSubida() {
        return archivoSubido == null ? "" : archivoSubido.getFecha().format(FORMATO_FECHA);
    }

    public String getTamanoMaximo() {
        return helper.formatearTamano(FacadeArchivo.TAMANO_MAXIMO_BYTES);
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Integer getIdCliente() {
        return idCliente;
    }

    public void setIdCliente(Integer idCliente) {
        this.idCliente = idCliente;
    }

    public String getNombreArchivo() {
        return nombreArchivo;
    }

    public boolean isSubidaExitosa() {
        return subidaExitosa;
    }

    public Archivo getArchivoSubido() {
        return archivoSubido;
    }

    public String getClienteSubido() {
        return clienteSubido;
    }

    public String getTamanoSubido() {
        return tamanoSubido;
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
