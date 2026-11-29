package mx.lilapp.persistence.dao;

import mx.lilapp.entity.Cotizacion;
import mx.lilapp.persistence.persistence.AbstractDAO;

public class CotizacionDAO extends AbstractDAO<Cotizacion> {

    /** Indica que este DAO trabaja con la entidad Cotizacion. */
    public CotizacionDAO() {
        super(Cotizacion.class);
    }

    /** Guarda la cotizacion junto con sus detalles. */
    public void guardar(Cotizacion cotizacion) {
        save(cotizacion);
    }
}
