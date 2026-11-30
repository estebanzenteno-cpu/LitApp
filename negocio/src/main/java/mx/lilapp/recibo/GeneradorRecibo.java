package mx.lilapp.recibo;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import mx.lilapp.entity.DetallePedido;
import mx.lilapp.entity.Pedido;

import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class GeneradorRecibo {
    public byte[] generar(Pedido pedido) {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        Document documento = new Document(PageSize.A4, 36, 36, 36, 36);
        try {
            PdfWriter.getInstance(documento, salida);
            documento.open();
            documento.add(new Paragraph("LitApp - Recibo del pedido", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18)));
            documento.add(new Paragraph(String.format("Pedido: PED-%04d", pedido.getIdPedido())));
            documento.add(new Paragraph("Cliente: " + pedido.getCliente().getNombres() + " "
                    + pedido.getCliente().getApellidoPaterno() + (pedido.getCliente().getApellidoMaterno() == null ? "" : " " + pedido.getCliente().getApellidoMaterno())));
            documento.add(new Paragraph("Fecha: " + pedido.getFechaRegistro().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))));
            documento.add(new Paragraph("Tipo de trabajo: " + pedido.getTipoTrabajo()));
            documento.add(new Paragraph(" "));
            PdfPTable tabla = new PdfPTable(new float[]{4, 2, 2, 2});
            tabla.setWidthPercentage(100);
            for (String titulo : new String[]{"Producto", "Cantidad", "Precio unit.", "Subtotal"}) tabla.addCell(titulo);
            for (DetallePedido detalle : pedido.getDetalles()) {
                tabla.addCell(detalle.getProducto().getNombre());
                tabla.addCell(detalle.getCantidad().toString());
                tabla.addCell(String.format(Locale.US, "$%,.2f", detalle.getPrecioUnitario()));
                tabla.addCell(String.format(Locale.US, "$%,.2f", detalle.getSubtotal()));
            }
            documento.add(tabla);
            documento.add(new Paragraph(String.format(Locale.US, "Total del pedido: $%,.2f", pedido.getTotal()),
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12)));
        } finally {
            documento.close();
        }
        return salida.toByteArray();
    }
}
