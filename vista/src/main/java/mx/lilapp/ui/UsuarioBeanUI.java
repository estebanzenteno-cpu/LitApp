package mx.lilapp.ui;

import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import mx.lilapp.entity.Estatus;
import mx.lilapp.entity.Rol;
import mx.lilapp.entity.Usuario;
import mx.lilapp.exception.NegocioException;
import mx.lilapp.facade.FacadeUsuario;
import mx.lilapp.integration.ServiceFacadeLocator;
import mx.lilapp.seguridad.RolAcceso;


import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

@Named("usuarioUI")
@ViewScoped
public class UsuarioBeanUI implements Serializable {
    private static final Logger LOGGER = Logger.getLogger(UsuarioBeanUI.class.getName());

    private Usuario usuarioNuevo = new Usuario();
    private Integer idRol;
    private String contrasena;
    private List<Rol> roles;
    private String mensaje;
    private Map<String, String> errores = new HashMap<>();
    private boolean registroExitoso;
    private Usuario usuarioRegistrado;
    private List<Usuario> usuarios = new ArrayList<>();
    private String busqueda;
    private Usuario usuarioSeleccionado;
    private Integer idRolEdicion;
    private String nuevaContrasena;
    private boolean modificacionExitosa;
    private Usuario usuarioModificado;
    private String avisoError;
    private String avisoExito;


    /** Valida el formulario y registra la cuenta del empleado o gerente. */
    public void registrarUsuario() {
        errores = new HashMap<>();
        registroExitoso = false;
        if (!esGerente()) {
            mostrarMensaje(FacesMessage.SEVERITY_ERROR, FacadeUsuario.MSG_SOLO_GERENTE);
            return;
        }
        FacadeUsuario facade = ServiceFacadeLocator.getInstanceFacadeUsuario();
        Usuario usuario = armarUsuario();
        errores = facade.validarDatos(usuario);
        if (!errores.isEmpty()) {
            mostrarMensaje(FacesMessage.SEVERITY_ERROR, errores.values().iterator().next());
            return;
        }
        try {
            usuarioRegistrado = facade.registrarUsuario(usuario);
            registroExitoso = true;
            contrasena = null;
            mostrarMensaje(FacesMessage.SEVERITY_INFO, FacadeUsuario.MSG_REGISTRO_EXITOSO);
        } catch (NegocioException e) {
            if (FacadeUsuario.MSG_NOMBRE_REPETIDO.equals(e.getMessage())) {
                errores.put(FacadeUsuario.CAMPO_NOMBRE, e.getMessage());
            } else if (FacadeUsuario.MSG_CORREO_REPETIDO.equals(e.getMessage())) {
                errores.put(FacadeUsuario.CAMPO_CORREO, e.getMessage());
            }
            mostrarMensaje(FacesMessage.SEVERITY_ERROR, e.getMessage());
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudo registrar el usuario", e);
            mostrarMensaje(FacesMessage.SEVERITY_ERROR, FacadeUsuario.MSG_ERROR_REGISTRO);
        }
    }

    /** Deja el formulario vacío para registrar otro usuario. */
    public void limpiarFormulario() {
        usuarioNuevo = new Usuario();
        idRol = null;
        contrasena = null;
        mensaje = null;
        errores = new HashMap<>();
        registroExitoso = false;
        usuarioRegistrado = null;
        roles = null;
    }

    public void cargarUsuarios() {
        busqueda = null;
        usuarios = consultar(null);
    }

    public void buscarUsuarios() {
        usuarios = consultar(busqueda);
        if (usuarios.isEmpty() && isBusquedaActiva()) {
            mostrarMensaje(FacesMessage.SEVERITY_WARN, FacadeUsuario.MSG_SIN_RESULTADOS);
        }
    }

    public void limpiarBusqueda() {
        cargarUsuarios();
    }

    private List<Usuario> consultar(String texto) {
        if (!esGerente()) {
            mostrarMensaje(FacesMessage.SEVERITY_ERROR, FacadeUsuario.MSG_SOLO_GERENTE);
            return new ArrayList<>();
        }
        try {
            return ServiceFacadeLocator.getInstanceFacadeUsuario().buscarUsuarios(texto);
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudieron consultar los usuarios", e);
            mostrarMensaje(FacesMessage.SEVERITY_ERROR, FacadeUsuario.MSG_ERROR_CONSULTA);
            return new ArrayList<>();
        }
    }

    public boolean isBusquedaActiva() {
        return busqueda != null && !busqueda.isBlank();
    }

    public String getMensajeVacio() {
        return isBusquedaActiva() ? FacadeUsuario.MSG_SIN_RESULTADOS : FacadeUsuario.MSG_SIN_USUARIOS;
    }

    public String textoEstatus(Usuario usuario) {
        return usuario == null || usuario.getEstatus() == null ? "" : etiquetaEstatus(usuario.getEstatus().name());
    }

    public void seleccionarUsuario(Usuario usuario) {
        cancelarEdicion();
        Usuario actual = null;
        try {
            actual = ServiceFacadeLocator.getInstanceFacadeUsuario().obtenerUsuario(usuario.getIdUsuario());
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudo obtener el usuario", e);
        }
        if (actual == null) {
            mostrarMensaje(FacesMessage.SEVERITY_ERROR, FacadeUsuario.MSG_USUARIO_NO_EXISTE);
            cargarUsuarios();
            return;
        }
        usuarioSeleccionado = actual;
        idRolEdicion = actual.getRol() == null ? null : actual.getRol().getIdRol();
    }

    /** Valida y guarda los cambios del usuario seleccionado. */
    public void guardarCambios() {
        errores = new HashMap<>();
        modificacionExitosa = false;
        if (!esGerente()) {
            mostrarMensaje(FacesMessage.SEVERITY_ERROR, FacadeUsuario.MSG_SOLO_GERENTE);
            return;
        }
        FacadeUsuario facade = ServiceFacadeLocator.getInstanceFacadeUsuario();
        Usuario cambios = armarCambios();
        errores = facade.validarDatos(cambios);
        if (!errores.isEmpty()) {
            mostrarMensaje(FacesMessage.SEVERITY_ERROR, errores.values().iterator().next());
            return;
        }
        try {
            facade.validarRolPropio(cambios, usuarioSesion());
            usuarioModificado = facade.modificarUsuario(cambios, nuevaContrasena);
            modificacionExitosa = true;
            nuevaContrasena = null;
            mostrarMensaje(FacesMessage.SEVERITY_INFO, FacadeUsuario.MSG_MODIFICACION_EXITOSA);
        } catch (NegocioException e) {
            if (FacadeUsuario.MSG_CORREO_REPETIDO.equals(e.getMessage())) {
                errores.put(FacadeUsuario.CAMPO_CORREO, e.getMessage());
            } else if (FacadeUsuario.MSG_ROL_PROPIO.equals(e.getMessage())) {
                errores.put(FacadeUsuario.CAMPO_ROL, e.getMessage());
            }
            mostrarMensaje(FacesMessage.SEVERITY_ERROR, e.getMessage());
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudo modificar el usuario", e);
            mostrarMensaje(FacesMessage.SEVERITY_ERROR, FacadeUsuario.MSG_ERROR_MODIFICAR);
        }
    }

    /** Cierra el formulario de modificación y regresa a la lista actualizada. */
    public void cancelarEdicion() {
        boolean estabaEditando = usuarioSeleccionado != null;
        usuarioSeleccionado = null;
        idRolEdicion = null;
        nuevaContrasena = null;
        modificacionExitosa = false;
        usuarioModificado = null;
        errores = new HashMap<>();
        avisoError = null;
        avisoExito = null;
        if (estabaEditando) {
            cargarUsuarios();
        }
    }

    public boolean isEnEdicion() {
        return usuarioSeleccionado != null;
    }

    /** Copia lo editado en un usuario aparte para validar sin tocar el que se muestra en pantalla. */
    private Usuario armarCambios() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(usuarioSeleccionado.getIdUsuario());
        usuario.setNombreUsuario(usuarioSeleccionado.getNombreUsuario());
        usuario.setCorreo(usuarioSeleccionado.getCorreo());
        usuario.setTelefono(usuarioSeleccionado.getTelefono());
        usuario.setContrasena(nuevaContrasena);
        if (idRolEdicion != null) {
            getRoles().stream().filter(r -> idRolEdicion.equals(r.getIdRol())).findFirst().ifPresent(usuario::setRol);
        }
        return usuario;
    }

    private String usuarioSesion() {
        Object usuario = FacesContext.getCurrentInstance().getExternalContext().getSessionMap()
                .get(LoginBeanUI.USUARIO_SESION);
        return usuario == null ? null : usuario.toString();
    }

    public String getRolModificado() {
        return usuarioModificado == null ? "" : etiquetaRol(usuarioModificado.getRol());
    }

    /** Guarda el usuario al que se le cambiará el estatus (antes de confirmar). */
    public void confirmarCambioEstatus(Usuario usuario) {
        usuarioSeleccionado = usuario;
        avisoError = null;
        avisoExito = null;
    }

    /** Desactiva o reactiva al usuario seleccionado y recarga la lista. */
    public void cambiarEstatus() {
        avisoError = null;
        avisoExito = null;
        if (usuarioSeleccionado == null) {
            return;
        }
        if (!esGerente()) {
            avisoError = FacadeUsuario.MSG_SOLO_GERENTE;
            mostrarMensaje(FacesMessage.SEVERITY_ERROR, avisoError);
            return;
        }
        try {
            Usuario actualizado = ServiceFacadeLocator.getInstanceFacadeUsuario()
                    .cambiarEstatus(usuarioSeleccionado.getIdUsuario(), usuarioSesion());
            avisoExito = actualizado.getEstatus() == Estatus.inactivo
                    ? FacadeUsuario.MSG_DESACTIVADO : FacadeUsuario.MSG_REACTIVADO;
            mostrarMensaje(FacesMessage.SEVERITY_INFO, avisoExito);
        } catch (NegocioException e) {
            avisoError = e.getMessage();
            mostrarMensaje(FacesMessage.SEVERITY_ERROR, avisoError);
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudo cambiar el estatus del usuario", e);
            avisoError = FacadeUsuario.MSG_ERROR_ESTATUS;
            mostrarMensaje(FacesMessage.SEVERITY_ERROR, avisoError);
        }
        usuarioSeleccionado = null;
        cargarUsuarios();
    }

    /** Cierra el diálogo de confirmación sin cambiar nada. */
    public void cancelar() {
        usuarioSeleccionado = null;
    }

    public boolean esActivo(Usuario usuario) {
        return usuario != null && usuario.getEstatus() != Estatus.inactivo;
    }

    /** Copia los datos del formulario en un usuario nuevo para no alterar lo que se ve en pantalla. */
    private Usuario armarUsuario() {
        Usuario usuario = new Usuario();
        usuario.setNombreUsuario(usuarioNuevo.getNombreUsuario());
        usuario.setCorreo(usuarioNuevo.getCorreo());
        usuario.setTelefono(usuarioNuevo.getTelefono());
        usuario.setContrasena(contrasena);
        if (idRol != null) {
            getRoles().stream().filter(r -> idRol.equals(r.getIdRol())).findFirst().ifPresent(usuario::setRol);
        }
        return usuario;
    }

    private boolean esGerente() {
        return FacesContext.getCurrentInstance().getExternalContext().getSessionMap()
                .get(LoginBeanUI.ROL_SESION) == RolAcceso.GERENTE;
    }

    private void mostrarMensaje(FacesMessage.Severity tipo, String texto) {
        mensaje = texto;
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(tipo, texto, null));
    }

    public List<Rol> getRoles() {
        if (roles == null) {
            try {
                roles = ServiceFacadeLocator.getInstanceFacadeUsuario().listarRolesInternos();
            } catch (RuntimeException e) {
                LOGGER.log(Level.SEVERE, "No se pudieron cargar los roles", e);
                roles = new ArrayList<>();
            }
        }
        return roles;
    }

    /** Muestra el nombre del rol con la primera letra en mayúscula. */
    public String etiquetaRol(Rol rol) {
        if (rol == null || rol.getNombreRol() == null || rol.getNombreRol().isBlank()) {
            return "";
        }
        String nombre = rol.getNombreRol().strip();
        return nombre.substring(0, 1).toUpperCase() + nombre.substring(1).toLowerCase();
    }

    public String getRolRegistrado() {
        return usuarioRegistrado == null ? "" : etiquetaRol(usuarioRegistrado.getRol());
    }

    public String getEstatusRegistrado() {
        return usuarioRegistrado == null || usuarioRegistrado.getEstatus() == null ? ""
                : etiquetaEstatus(usuarioRegistrado.getEstatus().name());
    }

    private String etiquetaEstatus(String estatus) {
        return estatus.substring(0, 1).toUpperCase() + estatus.substring(1);
    }

    public Usuario getUsuarioNuevo() { return usuarioNuevo; }
    public Integer getIdRol() { return idRol; }
    public void setIdRol(Integer idRol) { this.idRol = idRol; }
    public String getContrasena() { return contrasena; }
    public void setContrasena(String contrasena) { this.contrasena = contrasena; }
    public String getMensaje() { return mensaje; }
    public Map<String, String> getErrores() { return errores; }
    public boolean isRegistroExitoso() { return registroExitoso; }
    public Usuario getUsuarioRegistrado() { return usuarioRegistrado; }
    public List<Usuario> getUsuarios() { return usuarios; }
    public String getBusqueda() { return busqueda; }
    public void setBusqueda(String busqueda) { this.busqueda = busqueda; }
    public Usuario getUsuarioSeleccionado() { return usuarioSeleccionado; }
    public Integer getIdRolEdicion() { return idRolEdicion; }
    public void setIdRolEdicion(Integer idRolEdicion) { this.idRolEdicion = idRolEdicion; }
    public String getNuevaContrasena() { return nuevaContrasena; }
    public void setNuevaContrasena(String nuevaContrasena) { this.nuevaContrasena = nuevaContrasena; }
    public boolean isModificacionExitosa() { return modificacionExitosa; }
    public Usuario getUsuarioModificado() { return usuarioModificado; }
    public String getAvisoError() { return avisoError; }
    public String getAvisoExito() { return avisoExito; }
}
