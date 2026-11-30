package mx.lilapp.ui;

import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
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
}
