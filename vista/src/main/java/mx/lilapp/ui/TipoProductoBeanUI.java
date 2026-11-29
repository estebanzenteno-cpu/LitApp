package mx.lilapp.ui;

import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import mx.lilapp.entity.TipoProducto;
import mx.lilapp.exception.NegocioException;
import mx.lilapp.facade.FacadeTipoProducto;
import mx.lilapp.integration.ServiceFacadeLocator;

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

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getMensajeError() { return mensajeError; }
    public boolean isErrorNombre() { return mensajeError != null; }
    public boolean isRegistroExitoso() { return registroExitoso; }
    public String getNombreRegistrado() { return nombreRegistrado; }
}
