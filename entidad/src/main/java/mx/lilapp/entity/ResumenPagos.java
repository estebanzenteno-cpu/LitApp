package mx.lilapp.entity;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/** Pedido con sus pagos y los totales calculados (no se guarda en la base de datos). */
public class ResumenPagos implements Serializable {

    private Pedido pedido;
    private List<Pago> pagos;
    private BigDecimal totalPagado;
    private BigDecimal saldoPendiente;
    private BigDecimal anticipoMinimo;

    public Pedido getPedido() {
        return pedido;
    }

    public void setPedido(Pedido pedido) {
        this.pedido = pedido;
    }

    public List<Pago> getPagos() {
        return pagos;
    }

    public void setPagos(List<Pago> pagos) {
        this.pagos = pagos;
    }

    public BigDecimal getTotalPagado() {
        return totalPagado;
    }

    public void setTotalPagado(BigDecimal totalPagado) {
        this.totalPagado = totalPagado;
    }

    public BigDecimal getSaldoPendiente() {
        return saldoPendiente;
    }

    public void setSaldoPendiente(BigDecimal saldoPendiente) {
        this.saldoPendiente = saldoPendiente;
    }

    public BigDecimal getAnticipoMinimo() {
        return anticipoMinimo;
    }

    public void setAnticipoMinimo(BigDecimal anticipoMinimo) {
        this.anticipoMinimo = anticipoMinimo;
    }
}
