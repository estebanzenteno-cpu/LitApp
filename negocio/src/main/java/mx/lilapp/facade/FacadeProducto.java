package mx.lilapp.facade;

import mx.lilapp.delegate.DelegateProducto;
import mx.lilapp.entity.Producto;
import mx.lilapp.exception.NegocioException;

import java.util.List;

public class FacadeProducto {

    public static final String MSG_SELECCIONAR_PRODUCTO = "Selecciona un producto para continuar.";

    private final DelegateProducto delegateProducto = new DelegateProducto();

    /** Devuelve el catalogo de productos activos con su tipo. */
    public List<Producto> listarCatalogo() {
        return delegateProducto.listarActivos();
    }

    /** Verifica que se haya elegido un producto; lanza NegocioException si no. */
    public void validarSeleccion(Producto producto) {
        if (producto == null) {
            throw new NegocioException(MSG_SELECCIONAR_PRODUCTO);
        }
    }
}
