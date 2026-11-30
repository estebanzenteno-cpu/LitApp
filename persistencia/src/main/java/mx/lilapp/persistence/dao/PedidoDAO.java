package mx.lilapp.persistence.dao;

import jakarta.persistence.EntityManager;
import mx.lilapp.entity.EstatusPedido;
import mx.lilapp.entity.Estatus;
import mx.lilapp.entity.Pedido;
import mx.lilapp.entity.Producto;
import mx.lilapp.persistence.persistence.AbstractDAO;
import mx.lilapp.persistence.persistence.HibernateUtil;

import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.math.BigDecimal;

public class PedidoDAO extends AbstractDAO<Pedido> {

    public PedidoDAO() {
        super(Pedido.class);
    }

    public List<Pedido> listarVigentes() {
        EntityManager em = HibernateUtil.nuevoEntityManager();
        try {
            return em.createQuery(
                            "SELECT p FROM Pedido p JOIN FETCH p.cliente "
                                    + "WHERE p.estatus <> :cancelado "
                                    + "ORDER BY p.fechaRegistro DESC, p.idPedido DESC",
                            Pedido.class)
                    .setParameter("cancelado", EstatusPedido.cancelado)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public Pedido buscarConDetalles(Integer idPedido) {
        EntityManager em = HibernateUtil.nuevoEntityManager();
        try {
            List<Pedido> lista = em.createQuery(
                            "SELECT DISTINCT p FROM Pedido p JOIN FETCH p.cliente "
                                    + "LEFT JOIN FETCH p.detalles d LEFT JOIN FETCH d.producto "
                                    + "WHERE p.idPedido = :id",
                            Pedido.class)
                    .setParameter("id", idPedido)
                    .getResultList();
            return lista.isEmpty() ? null : lista.get(0);
        } finally {
            em.close();
        }
    }

    /** Guarda las líneas y el total juntos, comprobando el estado actual del pedido. */
    public void guardarDetalle(Integer idPedido, String tipoTrabajo, List<mx.lilapp.entity.DetallePedido> lineas,
                               List<mx.lilapp.entity.DetallePedido> originales) {
        EntityManager em = HibernateUtil.nuevoEntityManager();
        try {
            em.getTransaction().begin();
            Pedido pedido = em.find(Pedido.class, idPedido, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
            if (pedido == null) throw new IllegalArgumentException("El pedido ya no existe.");
            if (pedido.getEstatus() == EstatusPedido.cancelado || pedido.getEstatus() == EstatusPedido.entregado)
                throw new IllegalArgumentException("No se pueden modificar productos de un pedido cancelado o entregado.");
            if (tipoTrabajo == null || tipoTrabajo.isBlank() || tipoTrabajo.strip().length() > 50 || lineas == null || lineas.isEmpty())
                throw new IllegalArgumentException("Selecciona el tipo de trabajo y agrega al menos un producto.");
            Map<Integer, mx.lilapp.entity.DetallePedido> actuales = new HashMap<>();
            for (mx.lilapp.entity.DetallePedido d : pedido.getDetalles()) actuales.put(d.getIdDetallePedido(), d);
            if (originales == null || actuales.size() != originales.size())
                throw new IllegalArgumentException("El detalle cambió. Vuelve a abrir el pedido.");
            for (mx.lilapp.entity.DetallePedido original : originales) {
                mx.lilapp.entity.DetallePedido actual = actuales.get(original.getIdDetallePedido());
                if (actual == null || !actual.getProducto().getIdProducto().equals(original.getProducto().getIdProducto())
                        || !actual.getCantidad().equals(original.getCantidad())
                        || actual.getPrecioUnitario().compareTo(original.getPrecioUnitario()) != 0)
                    throw new IllegalArgumentException("El detalle cambió. Vuelve a abrir el pedido.");
            }
            java.util.Set<Integer> usados = new java.util.HashSet<>();
            java.util.Set<Integer> productosUsados = new java.util.HashSet<>();
            BigDecimal total = BigDecimal.ZERO;
            for (mx.lilapp.entity.DetallePedido entrada : lineas) {
                if (entrada.getProducto() == null || entrada.getProducto().getIdProducto() == null
                        || !productosUsados.add(entrada.getProducto().getIdProducto())
                        || entrada.getCantidad() == null || entrada.getCantidad() < 1 || entrada.getCantidad() > 100000)
                    throw new IllegalArgumentException("Selecciona productos diferentes y una cantidad entera mayor que cero.");
                Producto producto = em.find(Producto.class, entrada.getProducto().getIdProducto());
                if (producto == null || producto.getEstatus() != Estatus.activo)
                    throw new IllegalArgumentException("Uno de los productos ya no está disponible.");
                mx.lilapp.entity.DetallePedido detalle;
                if (entrada.getIdDetallePedido() == null) {
                    detalle = new mx.lilapp.entity.DetallePedido();
                    detalle.setPedido(pedido);
                    detalle.setProducto(producto);
                    detalle.setPrecioUnitario(producto.getPrecio());
                    pedido.getDetalles().add(detalle);
                } else {
                    detalle = actuales.get(entrada.getIdDetallePedido());
                    if (detalle == null || !usados.add(detalle.getIdDetallePedido()))
                        throw new IllegalArgumentException("Una línea del pedido ya no existe.");
                    if (!detalle.getProducto().getIdProducto().equals(producto.getIdProducto())) {
                        detalle.setProducto(producto);
                        detalle.setPrecioUnitario(producto.getPrecio());
                    }
                }
                detalle.setCantidad(entrada.getCantidad());
                total = total.add(detalle.getPrecioUnitario().multiply(BigDecimal.valueOf(detalle.getCantidad())));
            }
            pedido.getDetalles().removeIf(d -> d.getIdDetallePedido() != null && !usados.contains(d.getIdDetallePedido()));
            pedido.setTipoTrabajo(tipoTrabajo.strip());
            pedido.setTotal(total);
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally { em.close(); }
    }

    public void cambiarEstatus(Integer idPedido, EstatusPedido estatus) {
        EntityManager em = HibernateUtil.nuevoEntityManager();
        try {
            em.getTransaction().begin();
            Pedido pedido = em.find(Pedido.class, idPedido);
            if (pedido == null) {
                throw new IllegalArgumentException("El pedido ya no existe.");
            }
            pedido.setEstatus(estatus);
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    /** Actualiza los datos editables y las líneas del pedido dentro de una transacción. */
    public void modificar(Integer idPedido, String tipoTrabajo, EstatusPedido estatus,
                          List<Integer> idsDetalle, List<Integer> idsProducto, List<Integer> cantidades) {
        EntityManager em = HibernateUtil.nuevoEntityManager();
        try {
            em.getTransaction().begin();
            List<Pedido> encontrados = em.createQuery(
                            "SELECT DISTINCT p FROM Pedido p LEFT JOIN FETCH p.detalles WHERE p.idPedido = :id",
                            Pedido.class)
                    .setParameter("id", idPedido).getResultList();
            if (encontrados.isEmpty()) throw new IllegalArgumentException("El pedido ya no existe.");
            Pedido pedido = encontrados.get(0);
            Map<Integer, mx.lilapp.entity.DetallePedido> detalles = new HashMap<>();
            pedido.getDetalles().forEach(d -> detalles.put(d.getIdDetallePedido(), d));
            if (idsDetalle.size() != idsProducto.size() || idsDetalle.size() != cantidades.size()
                    || idsDetalle.size() != detalles.size()) {
                throw new IllegalArgumentException("Las líneas del pedido cambiaron. Vuelve a abrirlo.");
            }

            BigDecimal total = BigDecimal.ZERO;
            for (int i = 0; i < idsDetalle.size(); i++) {
                mx.lilapp.entity.DetallePedido detalle = detalles.remove(idsDetalle.get(i));
                if (detalle == null) throw new IllegalArgumentException("Una línea del pedido ya no existe.");
                Producto producto = em.find(Producto.class, idsProducto.get(i));
                if (producto == null || producto.getEstatus() != Estatus.activo) {
                    throw new IllegalArgumentException("Uno de los productos ya no está disponible.");
                }
                boolean cambioProducto = !detalle.getProducto().getIdProducto().equals(producto.getIdProducto());
                detalle.setProducto(producto);
                detalle.setCantidad(cantidades.get(i));
                if (cambioProducto) detalle.setPrecioUnitario(producto.getPrecio());
                total = total.add(detalle.getPrecioUnitario().multiply(BigDecimal.valueOf(cantidades.get(i))));
            }
            if (!detalles.isEmpty()) throw new IllegalArgumentException("Vuelve a abrir el pedido para editarlo.");
            pedido.setTipoTrabajo(tipoTrabajo);
            pedido.setEstatus(estatus);
            pedido.setTotal(total);
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally {
            em.close();
        }
    }
}
