package mx.lilapp.delegate;

import mx.lilapp.entity.Producto;
import mx.lilapp.persistence.integration.ServiceLocator;

import java.util.List;

public class DelegateProducto {

    /** Devuelve los productos activos con su tipo. */
    public List<Producto> listarActivos() {
        return ServiceLocator.getInstanceProductoDAO().buscarActivosConTipo();
    }

    /** Busca un producto por su id con el precio vigente; null si no existe. */
    public Producto buscarPorId(Integer id) {
        return ServiceLocator.getInstanceProductoDAO().find(id);
    }
}
