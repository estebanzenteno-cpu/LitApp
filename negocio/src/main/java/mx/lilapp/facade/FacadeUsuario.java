package mx.lilapp.facade;

import mx.lilapp.delegate.DelegateRol;
import mx.lilapp.delegate.DelegateUsuario;
import mx.lilapp.entity.Estatus;
import mx.lilapp.entity.Rol;
import mx.lilapp.entity.Usuario;
import mx.lilapp.exception.NegocioException;
import mx.lilapp.seguridad.Contrasenas;
import mx.lilapp.seguridad.RolAcceso;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

public class FacadeUsuario {

    public static final String CAMPO_NOMBRE = "nombreUsuario";
    public static final String CAMPO_CORREO = "correo";
    public static final String CAMPO_TELEFONO = "telefono";
    public static final String CAMPO_ROL = "rol";
    public static final String CAMPO_CONTRASENA = "contrasena";

    public static final int MIN_CONTRASENA = 12;

    public static final String MSG_REGISTRO_EXITOSO = "Usuario registrado con éxito.";
    public static final String MSG_NOMBRE_OBLIGATORIO = "El nombre de usuario es obligatorio.";
    public static final String MSG_NOMBRE_ESPACIOS = "El nombre de usuario no puede tener espacios.";
    public static final String MSG_NOMBRE_LARGO = "El nombre de usuario no puede tener más de 50 caracteres.";
    public static final String MSG_NOMBRE_REPETIDO = "Ya existe un usuario registrado con ese nombre.";
    public static final String MSG_CORREO_OBLIGATORIO = "El correo es obligatorio.";
    public static final String MSG_CORREO_INVALIDO = "El correo no tiene un formato válido.";
    public static final String MSG_CORREO_REPETIDO = "Ya existe un usuario registrado con ese correo.";
    public static final String MSG_TELEFONO_INVALIDO = "El teléfono debe tener 10 dígitos.";
    public static final String MSG_ROL_OBLIGATORIO = "Selecciona un rol para el usuario.";
    public static final String MSG_CONTRASENA_CORTA = "La contraseña debe tener al menos 12 caracteres.";
    public static final String MSG_SOLO_GERENTE = "Solo el gerente puede registrar usuarios.";
    public static final String MSG_ERROR_REGISTRO = "No se pudo registrar el usuario. Inténtalo de nuevo.";
    public static final String MSG_SIN_USUARIOS = "No hay usuarios registrados.";
    public static final String MSG_SIN_RESULTADOS = "No se encontraron usuarios con ese nombre o correo.";
    public static final String MSG_ERROR_CONSULTA = "No se pudieron consultar los usuarios. Inténtalo de nuevo.";
    public static final String MSG_MODIFICACION_EXITOSA = "Cambios guardados con éxito.";
    public static final String MSG_ROL_PROPIO = "No puedes quitarte el rol de gerente.";
    public static final String MSG_USUARIO_NO_EXISTE = "El usuario ya no existe.";
    public static final String MSG_ERROR_MODIFICAR = "No se pudieron guardar los cambios. Inténtalo de nuevo.";
    public static final String MSG_DESACTIVADO = "Usuario desactivado con éxito.";
    public static final String MSG_REACTIVADO = "Usuario reactivado con éxito.";
    public static final String MSG_NO_PROPIO = "No puedes desactivar tu propia cuenta.";
    public static final String MSG_ERROR_ESTATUS = "No se pudo cambiar el estatus. Inténtalo de nuevo.";

    private static final Pattern CORREO = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern TELEFONO = Pattern.compile("^\\d{10}$");

    private final DelegateUsuario delegateUsuario = new DelegateUsuario();
    private final DelegateRol delegateRol = new DelegateRol();

    public void registrar(Usuario usuario) {
        delegateUsuario.registrar(usuario);
    }

    public void registrarCuentaCliente(String nombres, String apellidoPaterno, String apellidoMaterno,
                                       String correo, String telefono, char[] clave) {
        delegateUsuario.registrarCuentaCliente(nombres, apellidoPaterno, apellidoMaterno, correo, telefono, clave);
    }

    public RolAcceso autenticar(String nombre, char[] clave) {
        return delegateUsuario.autenticar(nombre, clave);
    }

    /** Devuelve el nombre de usuario real aunque se haya iniciado sesión con el correo. */
    public String obtenerNombreUsuario(String usuarioOCorreo) {
        return delegateUsuario.obtenerNombreUsuario(usuarioOCorreo);
    }

    /** Registra un usuario interno (gerente o empleado) con la contraseña encriptada. */
    public Usuario registrarUsuario(Usuario usuario) {
        Map<String, String> errores = validarDatos(usuario);
        if (!errores.isEmpty()) {
            throw new NegocioException(errores.values().iterator().next());
        }
        validarDuplicados(usuario);

        Rol rol = delegateRol.buscarPorId(usuario.getRol().getIdRol());
        if (rol == null || !esRolInterno(rol)) {
            throw new NegocioException(MSG_ROL_OBLIGATORIO);
        }
        usuario.setRol(rol);
        usuario.setCliente(null);
        usuario.setEstatus(Estatus.activo);
        usuario.setContrasena(encriptarContrasena(usuario.getContrasena()));
        delegateUsuario.guardar(usuario);
        return usuario;
    }

    /** Revisa los campos del formulario y devuelve los errores por campo (vacío si todo está bien). */
    public Map<String, String> validarDatos(Usuario usuario) {
        Map<String, String> errores = new LinkedHashMap<>();
        boolean esNuevo = usuario.getIdUsuario() == null;

        String nombre = usuario.getNombreUsuario() == null ? "" : usuario.getNombreUsuario().strip();
        usuario.setNombreUsuario(nombre);
        // El nombre de usuario solo se valida al registrar; al modificar no se puede cambiar.
        if (esNuevo) {
            if (nombre.isEmpty()) {
                errores.put(CAMPO_NOMBRE, MSG_NOMBRE_OBLIGATORIO);
            } else if (nombre.chars().anyMatch(Character::isWhitespace)) {
                errores.put(CAMPO_NOMBRE, MSG_NOMBRE_ESPACIOS);
            } else if (nombre.length() > 50) {
                errores.put(CAMPO_NOMBRE, MSG_NOMBRE_LARGO);
            }
        }

        String correo = usuario.getCorreo() == null ? "" : usuario.getCorreo().strip().toLowerCase(Locale.ROOT);
        usuario.setCorreo(correo);
        if (correo.isEmpty()) {
            errores.put(CAMPO_CORREO, MSG_CORREO_OBLIGATORIO);
        } else if (correo.length() > 150 || !CORREO.matcher(correo).matches()) {
            errores.put(CAMPO_CORREO, MSG_CORREO_INVALIDO);
        }

        String telefono = usuario.getTelefono() == null ? "" : usuario.getTelefono().strip();
        usuario.setTelefono(telefono);
        if (!TELEFONO.matcher(telefono).matches()) {
            errores.put(CAMPO_TELEFONO, MSG_TELEFONO_INVALIDO);
        }

        if (usuario.getRol() == null || usuario.getRol().getIdRol() == null || !esRolInterno(usuario.getRol())) {
            errores.put(CAMPO_ROL, MSG_ROL_OBLIGATORIO);
        }

        String clave = usuario.getContrasena();
        boolean claveVacia = clave == null || clave.isEmpty();
        // Al registrar la contraseña es obligatoria; al modificar solo se valida si se escribe una nueva.
        if ((esNuevo || !claveVacia) && (claveVacia || clave.length() < MIN_CONTRASENA)) {
            errores.put(CAMPO_CONTRASENA, MSG_CONTRASENA_CORTA);
        }
        return errores;
    }

    /** Lanza un error si el nombre de usuario o el correo ya están registrados (sin contar al propio usuario). */
    public void validarDuplicados(Usuario usuario) {
        if (usuario.getIdUsuario() == null && delegateUsuario.existeNombreUsuario(usuario.getNombreUsuario())) {
            throw new NegocioException(MSG_NOMBRE_REPETIDO);
        }
        if (delegateUsuario.existeCorreo(usuario.getCorreo(), usuario.getIdUsuario())) {
            throw new NegocioException(MSG_CORREO_REPETIDO);
        }
    }

    /** Devuelve una copia actualizada del usuario (gerente o empleado), o null si ya no existe. */
    public Usuario obtenerUsuario(Integer idUsuario) {
        if (idUsuario == null) {
            return null;
        }
        return listarPersonal().stream()
                .filter(u -> idUsuario.equals(u.getIdUsuario()))
                .findFirst()
                .orElse(null);
    }

    /** Guarda correo, teléfono, rol y, si se escribió, la nueva contraseña encriptada. */
    public Usuario modificarUsuario(Usuario usuario, String nuevaContrasena) {
        usuario.setContrasena(nuevaContrasena);
        Map<String, String> errores = validarDatos(usuario);
        if (!errores.isEmpty()) {
            throw new NegocioException(errores.values().iterator().next());
        }
        validarDuplicados(usuario);

        Usuario actual = obtenerUsuario(usuario.getIdUsuario());
        if (actual == null) {
            throw new NegocioException(MSG_USUARIO_NO_EXISTE);
        }
        Rol rol = delegateRol.buscarPorId(usuario.getRol().getIdRol());
        if (rol == null || !esRolInterno(rol)) {
            throw new NegocioException(MSG_ROL_OBLIGATORIO);
        }
        actual.setCorreo(usuario.getCorreo());
        actual.setTelefono(usuario.getTelefono());
        actual.setRol(rol);
        if (nuevaContrasena != null && !nuevaContrasena.isEmpty()) {
            actual.setContrasena(encriptarContrasena(nuevaContrasena));
        }
        return delegateUsuario.actualizar(actual);
    }

    /** Impide que el gerente en sesión se quite a sí mismo el rol de gerente. */
    public void validarRolPropio(Usuario usuario, String usuarioSesion) {
        boolean esPropio = usuarioSesion != null && usuarioSesion.equalsIgnoreCase(usuario.getNombreUsuario());
        boolean sigueGerente = usuario.getRol() != null && usuario.getRol().getNombreRol() != null
                && "gerente".equalsIgnoreCase(usuario.getRol().getNombreRol().strip());
        if (esPropio && !sigueGerente) {
            throw new NegocioException(MSG_ROL_PROPIO);
        }
    }

    public Usuario cambiarEstatus(Integer idUsuario, String usuarioSesion) {
        Usuario usuario = obtenerUsuario(idUsuario);
        if (usuario == null) {
            throw new NegocioException(MSG_USUARIO_NO_EXISTE);
        }
        if (usuario.getEstatus() == Estatus.inactivo) {
            usuario.setEstatus(Estatus.activo);
        } else {
            validarNoEsPropio(usuario, usuarioSesion);
            usuario.setEstatus(Estatus.inactivo);
        }
        return delegateUsuario.actualizar(usuario);
    }

    /** Impide que el gerente en sesión desactive su propia cuenta. */
    public void validarNoEsPropio(Usuario usuario, String usuarioSesion) {
        if (usuarioSesion != null && usuarioSesion.equalsIgnoreCase(usuario.getNombreUsuario())) {
            throw new NegocioException(MSG_NO_PROPIO);
        }
    }

    /** Convierte la contraseña en un hash PBKDF2 y limpia la copia en memoria. */
    public String encriptarContrasena(String contrasena) {
        char[] clave = contrasena.toCharArray();
        try {
            return Contrasenas.generarHash(clave);
        } finally {
            Arrays.fill(clave, '\0');
        }
    }

    /** Devuelve los gerentes y empleados registrados. */
    public List<Usuario> listarPersonal() {
        return delegateUsuario.listarPersonal();
    }

    /** Busca por nombre de usuario o correo; si el texto viene vacío devuelve todo el personal. */
    public List<Usuario> buscarUsuarios(String texto) {
        if (texto == null || texto.isBlank()) {
            return listarPersonal();
        }
        return delegateUsuario.buscarPersonal(texto);
    }

    /** Roles que el gerente puede asignar desde el registro de usuarios. */
    public List<Rol> listarRolesInternos() {
        return delegateRol.listar().stream().filter(this::esRolInterno).toList();
    }

    private boolean esRolInterno(Rol rol) {
        String nombre = rol.getNombreRol() == null ? "" : rol.getNombreRol().strip().toLowerCase(Locale.ROOT);
        return "gerente".equals(nombre) || "empleado".equals(nombre);
    }

    /** Registra un usuario nuevo. */
    public void guardar(Usuario usuario) {
        delegateUsuario.guardar(usuario);
    }

    /** Actualiza la informacion de un usuario. */
    public Usuario actualizar(Usuario usuario) {
        return delegateUsuario.actualizar(usuario);
    }

    /** Elimina un usuario. */
    public void eliminar(Usuario usuario) {
        delegateUsuario.eliminar(usuario);
    }

    /** Busca un usuario por su id. */
    public Usuario buscarPorId(Integer id) {
        return delegateUsuario.buscarPorId(id);
    }

    /** Devuelve todos los usuarios. */
    public List<Usuario> listar() {
        return delegateUsuario.listar();
    }
}