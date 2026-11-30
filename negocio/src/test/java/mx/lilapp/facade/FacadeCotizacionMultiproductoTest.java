package mx.lilapp.facade;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import mx.lilapp.entity.Cotizacion;
import mx.lilapp.entity.DetalleCotizacion;
import mx.lilapp.exception.NegocioException;
import org.junit.Test;
import static org.junit.Assert.*;

public class FacadeCotizacionMultiproductoTest {
    private DetalleCotizacion detalle(String precio, int cantidad) {
        DetalleCotizacion d = new DetalleCotizacion();
        d.setPrecioUnitario(new BigDecimal(precio));
        d.setCantidad(cantidad);
        return d;
    }

    @Test public void calculaSubtotalesYRecalculaAlQuitar() {
        FacadeCotizacion facade = new FacadeCotizacion();
        DetalleCotizacion primero = detalle("180.00", 25);
        DetalleCotizacion segundo = detalle("600.00", 2);
        List<DetalleCotizacion> detalles = new ArrayList<>(List.of(primero, segundo));
        Cotizacion resumen = facade.prepararResumen(detalles);
        assertEquals(new BigDecimal("4500.00"), primero.getSubtotal());
        assertEquals(new BigDecimal("1200.00"), segundo.getSubtotal());
        assertEquals(new BigDecimal("5700.00"), resumen.getTotal());
        assertSame(resumen, primero.getCotizacion());
        detalles.remove(primero);
        assertEquals(new BigDecimal("1200.00"), facade.prepararResumen(detalles).getTotal());
    }

    @Test(expected = NegocioException.class) public void noGuardaCotizacionVacia() {
        new FacadeCotizacion().guardarCotizacion(new Cotizacion(), "cliente");
    }
}
