package mx.lilapp.recibo;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import mx.lilapp.entity.Cliente;
import mx.lilapp.entity.DetallePedido;
import mx.lilapp.entity.Pedido;
import mx.lilapp.entity.Producto;
import mx.lilapp.exception.NegocioException;
import mx.lilapp.facade.FacadePedido;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.List;
import static org.junit.Assert.*;

public class GeneradorReciboTest {
    @Test public void generaPdfConDatosDelPedido() throws Exception {
        Cliente cliente = new Cliente();
        cliente.setNombres("Ana"); cliente.setApellidoPaterno("Lopez");
        Producto producto = new Producto(); producto.setNombre("Camisas");
        DetallePedido detalle = new DetallePedido();
        detalle.setProducto(producto); detalle.setCantidad(2);
        detalle.setPrecioUnitario(new BigDecimal("150.00")); detalle.setSubtotal(new BigDecimal("300.00"));
        Pedido pedido = new Pedido(); pedido.setIdPedido(7); pedido.setCliente(cliente);
        pedido.setTipoTrabajo("Impresion"); pedido.setDetalles(List.of(detalle)); pedido.setTotal(new BigDecimal("300.00"));
        byte[] pdf = new GeneradorRecibo().generar(pedido);
        PdfReader reader = new PdfReader(pdf);
        try {
            String texto = new PdfTextExtractor(reader).getTextFromPage(1);
            assertTrue(texto.contains("PED-0007"));
            assertTrue(texto.contains("Ana Lopez"));
            assertTrue(texto.contains("Camisas"));
            assertTrue(texto.contains("300.00"));
        } finally { reader.close(); }
    }

    @Test(expected = NegocioException.class) public void rechazaUsuarioNoAutorizado() {
        new FacadePedido().generarRecibo(7, false);
    }

    @Test public void rechazaPedidoSinProductos() {
        FacadePedido facade = new FacadePedido() {
            @Override public Pedido obtenerDetalle(Integer id) { return new Pedido(); }
        };
        try {
            facade.generarRecibo(7, true);
            fail("Debe rechazar pedidos sin productos");
        } catch (NegocioException e) {
            assertEquals("El pedido no tiene productos registrados.", e.getMessage());
        }
    }

    @Test public void rechazaPedidoInexistente() {
        try {
            new FacadePedido().generarRecibo(null, true);
            fail("Debe rechazar pedidos inexistentes");
        } catch (NegocioException e) {
            assertEquals(FacadePedido.MSG_PEDIDO_NO_EXISTE, e.getMessage());
        }
    }
}
