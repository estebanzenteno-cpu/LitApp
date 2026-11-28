package mx.lilapp.ui;

import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import mx.lilapp.entity.Archivo;
import mx.lilapp.exception.NegocioException;
import mx.lilapp.facade.FacadeArchivo;
import mx.lilapp.helper.ArchivoHelper;
import org.primefaces.PrimeFaces;

import java.io.Serializable;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

@Named("eliminarArchivoUI")
@ViewScoped
public class EliminarArchivoBeanUI implements Serializable {

    private static final Logger LOGGER = Logger.getLogger(EliminarArchivoBeanUI.class.getName());
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private ArchivoHelper helper;
    private List<Archivo> archivos = List.of();
    private boolean consultaFallida;
    private Integer idSeleccionado;
    private String nombreSeleccionado;

    @PostConstruct
    /** Inicializa el helper y carga la lista. */
    public void init() {
        helper = new ArchivoHelper();
        cargarArchivos();
    }

    /** Consulta los archivos y limpia la seleccion y el aviso anterior. */
    public void cargarArchivos() {
        idSeleccionado = null;
        nombreSeleccionado = null;
        recargarLista();
    }

    private void recargarLista() {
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

    /** Marca (o desmarca) el archivo elegido en la lista. */
    public void seleccionar(Archivo archivo) {
        if (archivo != null && Objects.equals(idSeleccionado, archivo.getIdArchivo())) {
            idSeleccionado = null;
            nombreSeleccionado = null;
        } else if (archivo != null) {
            idSeleccionado = archivo.getIdArchivo();
            nombreSeleccionado = archivo.getNombre();
        }
    }

    /** Pide confirmacion; si no hay archivo elegido muestra el aviso y no abre el dialogo. */
    public void solicitarConfirmacion() {
        boolean hayArchivo = idSeleccionado != null;
        PrimeFaces.current().ajax().addCallbackParam("pedirConfirmacion", hayArchivo);
        if (!hayArchivo) {
            mensaje(FacesMessage.SEVERITY_ERROR, FacadeArchivo.MSG_ELIMINAR_SIN_SELECCION);
        }
    }

    /** Elimina el archivo seleccionado y actualiza la lista. */
    public void eliminarArchivo() {
        try {
            helper.eliminar(idSeleccionado);
            idSeleccionado = null;
            nombreSeleccionado = null;
            mensaje(FacesMessage.SEVERITY_INFO, FacadeArchivo.MSG_ELIMINACION_EXITOSA);
        } catch (NegocioException e) {
            mensaje(FacesMessage.SEVERITY_ERROR, e.getMessage());
            idSeleccionado = null;
            nombreSeleccionado = null;
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudo eliminar el archivo", e);
            mensaje(FacesMessage.SEVERITY_ERROR, "No se pudo eliminar el archivo: " + e.getMessage());
        }
        recargarLista();
    }

    /** El gerente cancela: no se modifica nada y se conserva la seleccion. */
    public void cancelarEliminacion() {
        mensaje(FacesMessage.SEVERITY_WARN, FacadeArchivo.MSG_ELIMINACION_CANCELADA);
    }

    public String nombreCliente(Archivo archivo) {
        return helper.nombreCompleto(archivo.getCliente());
    }

    public String fecha(Archivo archivo) {
        return archivo.getFecha() == null ? "" : archivo.getFecha().format(FORMATO_FECHA);
    }

    public boolean seleccionado(Archivo archivo) {
        return archivo != null && Objects.equals(idSeleccionado, archivo.getIdArchivo());
    }

    public String getMensajeVacio() {
        return consultaFallida ? ConsultaArchivoBeanUI.MSG_ERROR : ConsultaArchivoBeanUI.MSG_LISTA_VACIA;
    }

    public String getMensajeConfirmacion() {
        return nombreSeleccionado == null
                ? "¿Deseas eliminar el archivo seleccionado?"
                : "¿Deseas eliminar el archivo \"" + nombreSeleccionado + "\"? Esta acción no se puede deshacer.";
    }

    public List<Archivo> getArchivos() {
        return archivos;
    }

    public Integer getIdSeleccionado() {
        return idSeleccionado;
    }

    private void mensaje(FacesMessage.Severity severidad, String texto) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(severidad, texto, null));
    }
}
