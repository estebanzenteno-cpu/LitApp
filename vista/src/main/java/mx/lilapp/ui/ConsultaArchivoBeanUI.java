package mx.lilapp.ui;

import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import mx.lilapp.entity.Archivo;
import mx.lilapp.helper.ArchivoHelper;

import java.io.Serializable;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

@Named("consultaArchivoUI")
@ViewScoped
public class ConsultaArchivoBeanUI implements Serializable {

    private static final Logger LOGGER = Logger.getLogger(ConsultaArchivoBeanUI.class.getName());
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    public static final String MSG_LISTA_VACIA = "No hay archivos registrados.";
    public static final String MSG_ERROR = "No se pudo consultar la lista de archivos.";

    private ArchivoHelper helper;
    private List<Archivo> archivos = List.of();
    private boolean consultaFallida;

    @PostConstruct
    /** Inicializa el helper y carga la lista. */
    public void init() {
        helper = new ArchivoHelper();
        cargarArchivos();
    }

    /** Consulta los archivos registrados; si falla, deja la lista vacia y marca el error. */
    public void cargarArchivos() {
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

    public List<Archivo> getArchivos() {
        return archivos;
    }

    /** Mensaje que se muestra cuando no hay filas que listar. */
    public String getMensajeVacio() {
        return consultaFallida ? MSG_ERROR : MSG_LISTA_VACIA;
    }

    /** Nombre completo del cliente del archivo. */
    public String nombreCliente(Archivo archivo) {
        return helper.nombreCompleto(archivo.getCliente());
    }

    /** Fecha del archivo con formato dd/MM/yyyy. */
    public String fecha(Archivo archivo) {
        return archivo.getFecha() == null ? "" : archivo.getFecha().format(FORMATO_FECHA);
    }
}
