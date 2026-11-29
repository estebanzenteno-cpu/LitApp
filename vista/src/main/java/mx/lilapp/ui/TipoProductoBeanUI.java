package mx.lilapp.ui;

import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import mx.lilapp.entity.TipoProducto;
import mx.lilapp.exception.NegocioException;
import mx.lilapp.facade.FacadeTipoProducto;
import mx.lilapp.integration.ServiceFacadeLocator;

import mx.lilapp.entity.Proveedor;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import java.io.Serializable;
import java.util.logging.Level;
import java.util.logging.Logger;

@Named("tipoProductoUI")
@ViewScoped
public class TipoProductoBeanUI implements Serializable{
    private static final Logger LOGGER = Logger.getLogger(TipoProductoBeanUI.class.getName());

    private String nombre;
    private String mensajeError;
    private boolean registroExitoso;
    private String nombreRegistrado;
    private String busqueda;
    private List<TipoProducto> tipos = new ArrayList<>();
    private TipoProducto tipoConsulta;
    private TipoProducto tipoEdicion;
    private String nombreEdicion;
    private int proveedoresEdicion;
    private String errorEdicion;
    private boolean modificacionExitosa;
    private TipoProducto tipoEliminar;
    private String avisoError;
    private String avisoExito;

    public void registrarTipoProducto() {
        mensajeError = null;
        registroExitoso = false;
        try {
            TipoProducto tipo = ServiceFacadeLocator.getInstanceFacadeTipoProducto().registrar(nombre);
            nombreRegistrado = tipo.getNombreProducto();
            registroExitoso = true;
            mostrarMensaje(FacesMessage.SEVERITY_INFO, FacadeTipoProducto.MSG_REGISTRO_EXITOSO);
        } catch (NegocioException e) {
            mensajeError = e.getMessage();
            mostrarMensaje(FacesMessage.SEVERITY_ERROR, e.getMessage());
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudo registrar el tipo de producto", e);
            mensajeError = "No se pudo registrar el tipo de producto. Inténtalo de nuevo.";
            mostrarMensaje(FacesMessage.SEVERITY_ERROR, mensajeError);
        }
    }

    public void limpiarFormulario() {
        nombre = null;
        mensajeError = null;
        registroExitoso = false;
        nombreRegistrado = null;
    }

    private void mostrarMensaje(FacesMessage.Severity tipo, String mensaje) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(tipo, mensaje, null));
    }

    public void cargarTipos() {
        busqueda = null;
        tipoConsulta = null;
        tipos = consultar(null);
    }

    /** Busca los tipos cuyo nombre contiene el texto escrito. */
    public void buscarTipos() {
        tipoConsulta = null;
        tipos = consultar(busqueda);
    }

    /** Quita el filtro y vuelve a mostrar todos los tipos. */
    public void limpiarBusqueda() {
        cargarTipos();
    }

    /** Selecciona un tipo para ver sus proveedores en el diálogo. */
    public void verTipo(TipoProducto tipo) {
        tipoConsulta = tipo;
    }

    private List<TipoProducto> consultar(String texto) {
        try {
            return ServiceFacadeLocator.getInstanceFacadeTipoProducto().buscar(texto);
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudieron consultar los tipos de producto", e);
            mostrarMensaje(FacesMessage.SEVERITY_ERROR, "No se pudieron consultar los tipos de producto.");
            return new ArrayList<>();
        }
    }

    public String getBusqueda() { return busqueda; }
    public void setBusqueda(String busqueda) { this.busqueda = busqueda; }
    public List<TipoProducto> getTipos() { return tipos; }
    public TipoProducto getTipoConsulta() { return tipoConsulta; }

    public boolean isBusquedaActiva() {
        return busqueda != null && !busqueda.isBlank();
    }

    public String getMensajeVacio() {
        return isBusquedaActiva() ? FacadeTipoProducto.MSG_SIN_RESULTADOS : FacadeTipoProducto.MSG_SIN_TIPOS;
    }

    public List<Proveedor> getProveedoresConsulta() {
        if (tipoConsulta == null) {
            return new ArrayList<>();
        }
        List<Proveedor> lista = new ArrayList<>(tipoConsulta.getProveedores());
        lista.sort(Comparator.comparing(Proveedor::getNombreProveedor, String.CASE_INSENSITIVE_ORDER));
        return lista;
    }

    public void seleccionarParaModificar(TipoProducto tipo) {
        tipoEdicion = tipo;
        nombreEdicion = tipo.getNombreProducto();
        proveedoresEdicion = tipo.getProveedores().size();
        errorEdicion = null;
        modificacionExitosa = false;
    }

    public void guardarModificacion() {
        errorEdicion = null;
        try {
            TipoProducto actualizado = ServiceFacadeLocator.getInstanceFacadeTipoProducto()
                    .modificar(tipoEdicion.getIdTipodeProducto(), nombreEdicion);
            nombreEdicion = actualizado.getNombreProducto();
            modificacionExitosa = true;
            mostrarMensaje(FacesMessage.SEVERITY_INFO, FacadeTipoProducto.MSG_MODIFICACION_EXITOSA);
        } catch (NegocioException e) {
            errorEdicion = e.getMessage();
            mostrarMensaje(FacesMessage.SEVERITY_ERROR, e.getMessage());
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudo modificar el tipo de producto", e);
            errorEdicion = "No se pudo modificar el tipo de producto. Inténtalo de nuevo.";
            mostrarMensaje(FacesMessage.SEVERITY_ERROR, errorEdicion);
        }
    }

    public void cancelarModificacion() {
        tipoEdicion = null;
        nombreEdicion = null;
        proveedoresEdicion = 0;
        errorEdicion = null;
        modificacionExitosa = false;
    }

    public void volverALista() {
        cancelarModificacion();
        cargarTipos();
    }

    public void seleccionarParaEliminar(TipoProducto tipo) {
        tipoEliminar = tipo;
        avisoError = null;
        avisoExito = null;
    }

    public void eliminarTipoProducto() {
        if (tipoEliminar == null) {
            return;
        }
        try {
            String nombre = ServiceFacadeLocator.getInstanceFacadeTipoProducto()
                    .eliminar(tipoEliminar.getIdTipodeProducto());
            avisoExito = FacadeTipoProducto.MSG_ELIMINACION_EXITOSA + " (" + nombre + ")";
            mostrarMensaje(FacesMessage.SEVERITY_INFO, FacadeTipoProducto.MSG_ELIMINACION_EXITOSA);
        } catch (NegocioException e) {
            avisoError = e.getMessage();
            mostrarMensaje(FacesMessage.SEVERITY_ERROR, e.getMessage());
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudo eliminar el tipo de producto", e);
            avisoError = "No se pudo eliminar el tipo de producto. Inténtalo de nuevo.";
            mostrarMensaje(FacesMessage.SEVERITY_ERROR, avisoError);
        }
        tipoEliminar = null;
        tipos = consultar(null);
    }

    public void cancelarEliminar() {
        tipoEliminar = null;
        avisoError = null;
        avisoExito = null;
    }

    public boolean isEnEdicion() { return tipoEdicion != null; }
    public String getNombreEdicion() { return nombreEdicion; }
    public void setNombreEdicion(String nombreEdicion) { this.nombreEdicion = nombreEdicion; }
    public String getErrorEdicion() { return errorEdicion; }
    public boolean isErrorEdicionNombre() { return errorEdicion != null; }
    public boolean isModificacionExitosa() { return modificacionExitosa; }

    public String getTextoProveedoresEdicion() {
        return proveedoresEdicion + (proveedoresEdicion == 1 ? " proveedor" : " proveedores");
    }

    public TipoProducto getTipoEliminar() { return tipoEliminar; }
    public String getAvisoError() { return avisoError; }
    public String getAvisoExito() { return avisoExito; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getMensajeError() { return mensajeError; }
    public boolean isErrorNombre() { return mensajeError != null; }
    public boolean isRegistroExitoso() { return registroExitoso; }
    public String getNombreRegistrado() { return nombreRegistrado; }
}
