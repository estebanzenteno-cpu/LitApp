package mx.lilapp.ui;

import jakarta.annotation.PostConstruct;
import jakarta.faces.model.SelectItem;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import mx.lilapp.entity.Archivo;
import mx.lilapp.exception.NegocioException;
import mx.lilapp.helper.ArchivoHelper;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Named("consultaArchivoUI")
@ViewScoped
public class ConsultaArchivoBeanUI implements Serializable {

    private static final Logger LOGGER = Logger.getLogger(ConsultaArchivoBeanUI.class.getName());
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    public static final String MSG_LISTA_VACIA = "No hay archivos registrados.";
    public static final String MSG_SIN_COINCIDENCIAS = "No se encontraron archivos con esos filtros.";
    public static final String MSG_ERROR = "No se pudo consultar la lista de archivos.";

    private ArchivoHelper helper;
    private List<Archivo> archivos = List.of();
    private List<SelectItem> opcionesCliente;
    private boolean consultaFallida;
    private boolean busquedaActiva;

    private String filtroNombre;
    private Integer filtroCliente;
    private LocalDate fechaInicio;
    private LocalDate fechaFin;
    private String errorFechas;
    private String errorDescarga;
    private Integer idArchivoError;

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

    /** Aplica los filtros capturados. */
    public void buscar() {
        errorFechas = null;
        try {
            archivos = helper.buscarArchivos(filtroNombre, filtroCliente, fechaInicio, fechaFin);
            busquedaActiva = true;
            consultaFallida = false;
        } catch (NegocioException e) {
            errorFechas = e.getMessage();
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudo buscar archivos", e);
            archivos = List.of();
            consultaFallida = true;
        }
    }

    /** Quita los filtros y muestra todos los archivos. */
    public void limpiarFiltros() {
        filtroNombre = null;
        filtroCliente = null;
        fechaInicio = null;
        fechaFin = null;
        errorFechas = null;
        busquedaActiva = false;
        cargarArchivos();
    }

    public List<Archivo> getArchivos() {
        return archivos;
    }

    public List<SelectItem> getOpcionesCliente() {
        if (opcionesCliente == null) {
            opcionesCliente = helper.listarClientes().stream()
                    .map(c -> new SelectItem(c.getIdCliente(), helper.nombreCompleto(c)))
                    .collect(Collectors.toList());
        }
        return opcionesCliente;
    }

    /** Mensaje que se muestra cuando no hay filas que listar. */
    public String getMensajeVacio() {
        if (consultaFallida) return MSG_ERROR;
        return busquedaActiva ? MSG_SIN_COINCIDENCIAS : MSG_LISTA_VACIA;
    }

    /** Texto con el número de resultados de la búsqueda. */
    public String getResumenBusqueda() {
        return "Resultados: " + archivos.size() + (archivos.size() == 1 ? " archivo encontrado" : " archivos encontrados");
    }

    /** Nombre completo del cliente del archivo. */
    public String nombreCliente(Archivo archivo) {
        return helper.nombreCompleto(archivo.getCliente());
    }

    /** Fecha del archivo con formato dd/MM/yyyy. */
    public String fecha(Archivo archivo) {
        return archivo.getFecha() == null ? "" : archivo.getFecha().format(FORMATO_FECHA);
    }

    public void descargarArchivo(Integer idArchivo) {
        errorDescarga = null;
        idArchivoError = null;
        try {
            Archivo archivo = helper.obtenerParaDescarga(idArchivo);
            Path ruta = Paths.get(archivo.getArchivoCdr());
            String nombre = helper.nombreDescarga(archivo);
            String nombreUtf8 = URLEncoder.encode(nombre, StandardCharsets.UTF_8).replace("+", "%20");

            FacesContext fc = FacesContext.getCurrentInstance();
            ExternalContext ec = fc.getExternalContext();
            ec.responseReset();
            ec.setResponseContentType("application/octet-stream");
            ec.setResponseContentLength((int) Files.size(ruta));
            ec.setResponseHeader("Content-Disposition",
                    "attachment; filename=\"" + nombre.replaceAll("[^\\x20-\\x7E]", "_")
                            + "\"; filename*=UTF-8''" + nombreUtf8);
            try (OutputStream salida = ec.getResponseOutputStream()) {
                Files.copy(ruta, salida);
            }
            fc.responseComplete();
        } catch (NegocioException e) {
            errorDescarga = e.getMessage();
            idArchivoError = idArchivo;
        } catch (IOException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudo descargar el archivo " + idArchivo, e);
            errorDescarga = "El archivo " + mx.lilapp.facade.FacadeArchivo.MSG_NO_DISPONIBLE;
            idArchivoError = idArchivo;
        }
    }

    public boolean esArchivoConError(Archivo archivo) {
        return idArchivoError != null && idArchivoError.equals(archivo.getIdArchivo());
    }

    public String getErrorDescarga() { return errorDescarga; }
    public boolean isBusquedaActiva() { return busquedaActiva; }
    public String getErrorFechas() { return errorFechas; }
    public String getFiltroNombre() { return filtroNombre; }
    public void setFiltroNombre(String filtroNombre) { this.filtroNombre = filtroNombre; }
    public Integer getFiltroCliente() { return filtroCliente; }
    public void setFiltroCliente(Integer filtroCliente) { this.filtroCliente = filtroCliente; }
    public LocalDate getFechaInicio() { return fechaInicio; }
    public void setFechaInicio(LocalDate fechaInicio) { this.fechaInicio = fechaInicio; }
    public LocalDate getFechaFin() { return fechaFin; }
    public void setFechaFin(LocalDate fechaFin) { this.fechaFin = fechaFin; }
}
