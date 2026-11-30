package mx.lilapp.delegate;

import mx.lilapp.entity.Cliente;
import mx.lilapp.entity.Estatus;
import mx.lilapp.entity.Rol;
import mx.lilapp.entity.Usuario;
import mx.lilapp.exception.NegocioException;
import mx.lilapp.persistence.dao.UsuarioDAO;
import mx.lilapp.persistence.integration.ServiceLocator;
import mx.lilapp.seguridad.Contrasenas;
import mx.lilapp.seguridad.RolAcceso;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public class DelegateUsuario {

    public static final String MSG_CORREO_DUPLICADO = "El correo utilizado ya tiene una cuenta asignada";
    public static final String MSG_USUARIO_DUPLICADO = "El nombre de usuario ya está registrado";
    public static final String MSG_ROL_NO_DISPONIBLE = "No se pudo asignar el rol de cliente";
    public static final String MSG_CUENTA_INACTIVA = "Tu cuenta está inactiva. Contacta al gerente.";

    private static final Pattern CORREO = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern TELEFONO = Pattern.compile("^\\d{10}$");

    public void registrarCuentaCliente(String nombres, String apellidoPaterno, String apellidoMaterno,
                                       String correo, String telefono, char[] clave) {
        String correoLimpio = correo == null ? "" : correo.strip().toLowerCase(Locale.ROOT);
        if (nombres == null || nombres.isBlank() || apellidoPaterno == null || apellidoPaterno.isBlank()) {
            throw new NegocioException("Escribe tu nombre y tu apellido paterno.");
        }
        if (!CORREO.matcher(correoLimpio).matches()) {
            throw new NegocioException("Escribe un correo válido.");
        }
        if (telefono == null || !TELEFONO.matcher(telefono.strip()).matches()) {
            throw new NegocioException("Favor de introducir un telefono con 10 caracteres numéricos");
        }
        if (clave == null || clave.length < 10) {
            throw new NegocioException("La contraseña debe tener al menos 10 caracteres.");
        }

        Usuario usuario = new Usuario();
        usuario.setNombreUsuario(correoLimpio);
        usuario.setCorreo(correoLimpio);
        usuario.setTelefono(telefono.strip());
        usuario.setContrasena(new String(clave));

        validarDuplicados(usuario);

        Cliente cliente = ServiceLocator.getInstanceClienteDAO().findByCorreo(correoLimpio);
        if (cliente == null) {
            cliente = new Cliente();
            cliente.setNombres(nombres.strip());
            cliente.setApellidoPaterno(apellidoPaterno.strip());
            if (apellidoMaterno != null && !apellidoMaterno.isBlank()) {
                cliente.setApellidoMaterno(apellidoMaterno.strip());
            }
            cliente.setCorreo(correoLimpio);
            cliente.setTelefono(telefono.strip());
            ServiceLocator.getInstanceClienteDAO().save(cliente);
        }

        usuario.setCliente(cliente);
        registrar(usuario);
    }

    public void registrar(Usuario usuario) {
        validarDuplicados(usuario);

        Rol rolCliente = ServiceLocator.getInstanceRolDAO().findByNombre("cliente");
        if (rolCliente == null) {
            throw new NegocioException(MSG_ROL_NO_DISPONIBLE);
        }

        usuario.setRol(rolCliente);
        char[] clave = usuario.getContrasena().toCharArray();
        try {
            usuario.setContrasena(Contrasenas.generarHash(clave));
        } finally {
            Arrays.fill(clave, '\0');
        }
        ServiceLocator.getInstanceUsuarioDAO().save(usuario);
    }

    private void validarDuplicados(Usuario usuario) {
        UsuarioDAO dao = ServiceLocator.getInstanceUsuarioDAO();
        if (dao.findByNombreUsuario(usuario.getNombreUsuario()) != null) {
            throw new NegocioException(MSG_USUARIO_DUPLICADO);
        }
        if (dao.findByCorreo(usuario.getCorreo()) != null) {
            throw new NegocioException(MSG_CORREO_DUPLICADO);
        }
    }

    public boolean existeNombreUsuario(String nombreUsuario) {
        return ServiceLocator.getInstanceUsuarioDAO().findByNombreUsuario(nombreUsuario) != null;
    }

    public boolean existeCorreo(String correo) {
        return existeCorreo(correo, null);
    }

    public boolean existeCorreo(String correo, Integer idExcluir) {
        Usuario usuario = ServiceLocator.getInstanceUsuarioDAO().findByCorreo(correo);
        return usuario != null && (idExcluir == null || !idExcluir.equals(usuario.getIdUsuario()));
    }

    public String obtenerNombreUsuario(String usuarioOCorreo) {
        UsuarioDAO dao = ServiceLocator.getInstanceUsuarioDAO();
        Usuario usuario = dao.findByNombreUsuario(usuarioOCorreo);
        if (usuario == null) {
            usuario = dao.findByCorreo(usuarioOCorreo);
        }
        return usuario == null ? usuarioOCorreo : usuario.getNombreUsuario();
    }

    public void validarActivo(Usuario usuario) {
        if (usuario.getEstatus() == Estatus.inactivo) {
            throw new NegocioException(MSG_CUENTA_INACTIVA);
        }
    }

    public RolAcceso autenticar(String nombre, char[] clave) {
        if (nombre == null || nombre.isBlank() || clave == null || clave.length == 0) {
            return null;
        }

        Usuario usuario = ServiceLocator.getInstanceUsuarioDAO().findParaLogin(nombre.strip());
        if (usuario == null || !Contrasenas.verificar(clave, usuario.getContrasena())) {
            return null;
        }
        validarActivo(usuario);

        String rol = usuario.getRol().getNombreRol().strip().toLowerCase(Locale.ROOT);
        return switch (rol) {
            case "gerente" -> RolAcceso.GERENTE;
            case "empleado" -> RolAcceso.EMPLEADO;
            case "cliente" -> RolAcceso.CLIENTE;
            default -> null;
        };
    }

    public List<Usuario> listarPersonal() {
        return ServiceLocator.getInstanceUsuarioDAO().findPersonal();
    }

    public List<Usuario> buscarPersonal(String texto) {
        return ServiceLocator.getInstanceUsuarioDAO().findPersonalByTexto(texto);
    }

    private Cliente obtenerCliente(Usuario usuario) {
        return ServiceLocator.getInstanceClienteDAO().findByCorreo(usuario.getCorreo());
    }

    /** Registra un usuario nuevo. */
    public void guardar(Usuario usuario) {
        ServiceLocator.getInstanceUsuarioDAO().save(usuario);
    }

    /** Actualiza la informacion de un usuario. */
    public Usuario actualizar(Usuario usuario) {
        return ServiceLocator.getInstanceUsuarioDAO().update(usuario);
    }

    /** Elimina un usuario. */
    public void eliminar(Usuario usuario) {
        ServiceLocator.getInstanceUsuarioDAO().delete(usuario);
    }

    /** Busca un usuario por su id. */
    public Usuario buscarPorId(Integer id) {
        return ServiceLocator.getInstanceUsuarioDAO().find(id);
    }

    /** Devuelve todos los usuarios. */
    public List<Usuario> listar() {
        return ServiceLocator.getInstanceUsuarioDAO().findAll();
    }
}
