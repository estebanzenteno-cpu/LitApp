package mx.lilapp.facade;

import mx.lilapp.delegate.DelegateTipoProducto;
import mx.lilapp.entity.TipoProducto;
import mx.lilapp.exception.NegocioException;
import java.util.List;
import mx.lilapp.entity.Proveedor;
import java.util.stream.Collectors;

public class FacadeTipoProducto {

    public static final String MSG_NOMBRE_OBLIGATORIO = "El nombre del tipo de producto es obligatorio.";
    public static final String MSG_NOMBRE_REPETIDO = "Ya existe un tipo de producto con ese nombre.";
    public static final String MSG_NOMBRE_LARGO = "El nombre no puede tener más de 50 caracteres.";
    public static final String MSG_REGISTRO_EXITOSO = "Tipo de producto registrado con éxito.";
    public static final String MSG_SIN_TIPOS = "No hay tipos de producto registrados.";
    public static final String MSG_SIN_RESULTADOS = "No se encontraron tipos de producto con ese nombre.";
    public static final String MSG_MODIFICACION_EXITOSA = "Cambios guardados con éxito.";
    public static final String MSG_TIPO_NO_EXISTE = "El tipo de producto ya no existe.";
    public static final String MSG_ELIMINACION_EXITOSA = "Tipo de producto eliminado con éxito.";

    private final DelegateTipoProducto delegateTipoProducto = new DelegateTipoProducto();

    /** Registra un tipo de producto nuevo. */
    public void guardar(TipoProducto tipoProducto) {
        delegateTipoProducto.guardar(tipoProducto);
    }

    /** Actualiza la informacion de un tipo de producto. */
    public TipoProducto actualizar(TipoProducto tipoProducto) {
        return delegateTipoProducto.actualizar(tipoProducto);
    }

    /** Elimina un tipo de producto. */
    public void eliminar(TipoProducto tipoProducto) {
        delegateTipoProducto.eliminar(tipoProducto);
    }

    /** Busca un tipo de producto por su id. */
    public TipoProducto buscarPorId(Integer id) {
        return delegateTipoProducto.buscarPorId(id);
    }

    /** Devuelve todos los tipos de producto. */
    public List<TipoProducto> listar() {
        return delegateTipoProducto.listar();
    }

    public TipoProducto registrar(String nombre) {
        String limpio = validarNombre(nombre, null);
        TipoProducto tipo = new TipoProducto();
        tipo.setNombreProducto(limpio);
        delegateTipoProducto.guardar(tipo);
        return tipo;
    }

    public TipoProducto modificar(Integer idTipoProducto, String nombre) {
        String limpio = validarNombre(nombre, idTipoProducto);
        TipoProducto tipo = delegateTipoProducto.buscarPorId(idTipoProducto);
        if (tipo == null) {
            throw new NegocioException(MSG_TIPO_NO_EXISTE);
        }
        tipo.setNombreProducto(limpio);
        return delegateTipoProducto.actualizar(tipo);
    }

    private String validarNombre(String nombre, Integer idExcluir) {
        String limpio = nombre == null ? "" : nombre.strip().replaceAll("\\s+", " ");
        if (limpio.isEmpty()) {
            throw new NegocioException(MSG_NOMBRE_OBLIGATORIO);
        }
        if (limpio.length() > 50) {
            throw new NegocioException(MSG_NOMBRE_LARGO);
        }
        if (delegateTipoProducto.existeNombre(limpio, idExcluir)) {
            throw new NegocioException(MSG_NOMBRE_REPETIDO);
        }
        return limpio;
    }

    public String eliminar(Integer idTipoProducto) {
        TipoProducto tipo = delegateTipoProducto.buscarConProveedores(idTipoProducto);
        if (tipo == null) {
            throw new NegocioException(MSG_TIPO_NO_EXISTE);
        }
        validarSinProveedores(tipo);
        delegateTipoProducto.eliminar(tipo);
        return tipo.getNombreProducto();
    }

    private void validarSinProveedores(TipoProducto tipo) {
        if (!tipo.getProveedores().isEmpty()) {
            String nombres = tipo.getProveedores().stream()
                    .map(Proveedor::getNombreProveedor)
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .collect(Collectors.joining(", "));
            throw new NegocioException("No se puede eliminar \"" + tipo.getNombreProducto()
                    + "\" porque lo ofrecen: " + nombres
                    + ". Quítalo primero desde Modificar proveedor.");
        }
    }

    public List<TipoProducto> buscar(String nombre) {
        return delegateTipoProducto.buscarPorNombre(nombre);
    }
}
