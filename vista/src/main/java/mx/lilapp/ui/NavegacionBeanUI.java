package mx.lilapp.ui;

import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import java.io.Serializable;

@Named("navegacionUI")
@ViewScoped
public class NavegacionBeanUI implements Serializable {

    public static final String MENU = "menu";
    public static final String MODULO_CLIENTES = "modulo-clientes";
    public static final String MODULO_PROVEEDORES = "modulo-proveedores";
    public static final String MODULO_USUARIOS = "modulo-usuarios";
    public static final String REGISTRAR = "registrar";
    public static final String MODIFICAR = "modificar";
    public static final String CONSULTAR_CLIENTE = "consulta-cliente";
    public static final String ELIMINAR_CLIENTE = "eliminar-cliente";
    public static final String REGISTRAR_PROVEEDOR = "registrar-proveedor";
    public static final String CONSULTAR_PROVEEDOR = "consulta-proveedor";
    public static final String MODIFICAR_PROVEEDOR = "modificar-proveedor";
    public static final String ELIMINAR_PROVEEDOR = "eliminar-proveedor";
    public static final String REGISTRAR_USUARIO = "registrar-usuario";
    public static final String MODULO_ARCHIVOS = "modulo-archivos";
    public static final String SUBIR_ARCHIVO = "subir-archivo";
    public static final String CONSULTAR_ARCHIVO = "consulta-archivo";
    public static final String MODIFICAR_ARCHIVO = "modificar-archivo";
    public static final String ELIMINAR_ARCHIVO = "eliminar-archivo";
    public static final String MODULO_TIPOS = "modulo-tipos";
    public static final String REGISTRAR_TIPO = "registrar-tipo";
    public static final String CONSULTAR_TIPO = "consultar-tipo";
    public static final String MODIFICAR_TIPO = "modificar-tipo";
    public static final String ELIMINAR_TIPO = "eliminar-tipo";
    public static final String MODULO_PEDIDOS = "modulo-pedidos";
    public static final String REGISTRAR_PEDIDO = "registrar-pedido";
    public static final String PRODUCTOS_PEDIDO = "productos-pedido";
    public static final String CONSULTAR_PEDIDO = "consultar-pedido";
    public static final String ELIMINAR_PEDIDO = "eliminar-pedido";
    public static final String MODIFICAR_PEDIDO = "modificar-pedido";
    public static final String MODULO_PAGOS = "modulo-pagos";
    public static final String REGISTRAR_PAGO = "registrar-pago";
    public static final String CONSULTAR_PAGOS = "consultar-pagos";
    public static final String CANCELAR_PAGO = "cancelar-pago";
    public static final String CONSULTAR_USUARIO = "consultar-usuario";
    public static final String MODIFICAR_USUARIO = "modificar-usuario";
    public static final String DESACTIVAR_USUARIO = "desactivar-usuario";


    @Inject
    private ClienteBeanUI clienteUI;

    @Inject
    private ProveedorBeanUI proveedorUI;

    @Inject
    private ConsultaClienteBeanUI consultaClienteUI;

    @Inject
    private EliminarClienteBeanUI eliminarClienteUI;

    @Inject
    private ArchivoBeanUI archivoUI;

    @Inject
    private ConsultaArchivoBeanUI consultaArchivoUI;

    @Inject
    private ModificarArchivoBeanUI modificarArchivoUI;

    @Inject
    private EliminarArchivoBeanUI eliminarArchivoUI;

    @Inject
    private UsuarioBeanUI usuarioUI;

    @Inject
    private TipoProductoBeanUI tipoProductoUI;

    @Inject
    private PedidoBeanUI pedidoUI;

    @Inject
    private ReciboBeanUI reciboUI;

    @Inject
    private DetalleProductosBeanUI detalleProductosUI;

    @Inject
    private ModificarPedidoBeanUI modificarPedidoUI;

    @Inject
    private PagoBeanUI pagoUI;

    @Inject
    private ConsultaPagosBeanUI consultaPagosUI;

    @Inject
    private CancelarPagoBeanUI cancelarPagoUI;

    private String pagina = MENU;

    /** Cambia a la pantalla indicada y deja sus formularios limpios. */
    public void ir(String destino) {
        reciboUI.cerrar();
        clienteUI.limpiarRegistro();
        clienteUI.cancelarModificacion();
        proveedorUI.cancelarEdicion();
        if (REGISTRAR_PROVEEDOR.equals(destino) || MODIFICAR_PROVEEDOR.equals(destino)) {
            proveedorUI.recargarOpcionesProducto();
        }
        usuarioUI.limpiarFormulario();
        usuarioUI.cancelarEdicion();
        if (CONSULTAR_USUARIO.equals(destino) || MODIFICAR_USUARIO.equals(destino)
                || DESACTIVAR_USUARIO.equals(destino)) {
            usuarioUI.cargarUsuarios();
        }
        tipoProductoUI.limpiarFormulario();
        tipoProductoUI.cancelarModificacion();
        tipoProductoUI.cancelarEliminar();
        if (CONSULTAR_TIPO.equals(destino) || MODIFICAR_TIPO.equals(destino)
                || ELIMINAR_TIPO.equals(destino)) {
            tipoProductoUI.cargarTipos();
        }
        if (CONSULTAR_PROVEEDOR.equals(destino) || MODIFICAR_PROVEEDOR.equals(destino)
                || ELIMINAR_PROVEEDOR.equals(destino)) {
            proveedorUI.limpiarBusqueda();
            proveedorUI.cancelarEliminar();
        }
        if (esArchivo(destino)) {
            archivoUI.limpiar();
            archivoUI.recargarClientes();
            consultaArchivoUI.cargarArchivos();
            modificarArchivoUI.cargarArchivos();
            eliminarArchivoUI.cargarArchivos();
        }
        if (REGISTRAR_PEDIDO.equals(destino)) pedidoUI.prepararRegistro();
        pedidoUI.cancelarEliminar();
        modificarPedidoUI.cancelarEdicion();
        if (CONSULTAR_PEDIDO.equals(destino) || ELIMINAR_PEDIDO.equals(destino)) {
            pedidoUI.cargarPedidos();
        }
        if (MODIFICAR_PEDIDO.equals(destino)) modificarPedidoUI.cargarPedidos();
        if (REGISTRAR_PAGO.equals(destino)) pagoUI.cargarPedidos();
        if (CONSULTAR_PAGOS.equals(destino)) consultaPagosUI.cargarPedidos();
        if (CANCELAR_PAGO.equals(destino)) cancelarPagoUI.cargar();
        pagina = destino;
    }

    public void abrirProductos(mx.lilapp.entity.Pedido pedido) {
        detalleProductosUI.abrir(pedido);
        if (detalleProductosUI.isAbierto()) pagina = PRODUCTOS_PEDIDO;
    }

    private boolean esArchivo(String destino) {
        return SUBIR_ARCHIVO.equals(destino) || CONSULTAR_ARCHIVO.equals(destino)
                || MODIFICAR_ARCHIVO.equals(destino) || ELIMINAR_ARCHIVO.equals(destino);
    }

    /** Abre la consulta de clientes (con la lista actualizada) sin modificar el estado de los otros formularios. */
    public void consultarCliente() {
        consultaClienteUI.cargarClientes();
        pagina = CONSULTAR_CLIENTE;
    }

    /** Abre la eliminación de clientes (con la lista actualizada) sin modificar el estado de los otros formularios. */
    public void eliminarCliente() {
        eliminarClienteUI.cargarClientes();
        pagina = ELIMINAR_CLIENTE;
    }

    /** Regresa a la lista si se esta editando un cliente, o al menu principal en otro caso. */
    public void regresar() {
        if (CONSULTAR_PEDIDO.equals(pagina) && reciboUI.isAbierto()) {
            reciboUI.cerrar();
        } else if (PRODUCTOS_PEDIDO.equals(pagina)) {
            detalleProductosUI.cerrar();
            pedidoUI.cargarPedidos();
            pagina = CONSULTAR_PEDIDO;
        } else if (MODIFICAR_PROVEEDOR.equals(pagina) && proveedorUI.getProveedorEdicion() != null) {
            proveedorUI.cancelarEdicion();
        } else if (CONSULTAR_PEDIDO.equals(pagina) && pedidoUI.isEnDetalle()) {
            pedidoUI.volverALista();
        } else if (MODIFICAR_PEDIDO.equals(pagina) && modificarPedidoUI.isEnEdicion()) {
            modificarPedidoUI.cancelarEdicion();
        } else if (REGISTRAR_PAGO.equals(pagina) && pagoUI.isEnFormulario()) {
            pagoUI.regresar();
        } else if (CONSULTAR_PAGOS.equals(pagina) && consultaPagosUI.isEnConsulta()) {
            consultaPagosUI.regresar();
        } else if (MODIFICAR_USUARIO.equals(pagina) && usuarioUI.isEnEdicion()) {
            usuarioUI.cancelarEdicion();
        } else if (MODIFICAR_TIPO.equals(pagina) && tipoProductoUI.isEnEdicion()) {
            tipoProductoUI.volverALista();
        } else if (MODIFICAR_ARCHIVO.equals(pagina) && modificarArchivoUI.isEnFormulario()) {
            modificarArchivoUI.volverALista();
        } else if (MODIFICAR.equals(pagina) && clienteUI.getClienteSeleccionado() != null) {
            clienteUI.cancelarModificacion();
        } else if (isEnModulo()) {
            ir(MENU);
        } else {
            ir(moduloDe(pagina));
        }
    }

    private String moduloDe(String accion) {
        switch (accion) {
            case REGISTRAR:
            case MODIFICAR:
            case CONSULTAR_CLIENTE:
            case ELIMINAR_CLIENTE:
                return MODULO_CLIENTES;
            case REGISTRAR_PROVEEDOR:
            case CONSULTAR_PROVEEDOR:
            case MODIFICAR_PROVEEDOR:
            case ELIMINAR_PROVEEDOR:
                return MODULO_PROVEEDORES;
            case SUBIR_ARCHIVO:
            case CONSULTAR_ARCHIVO:
            case MODIFICAR_ARCHIVO:
            case ELIMINAR_ARCHIVO:
                return MODULO_ARCHIVOS;
            case REGISTRAR_USUARIO:
            case CONSULTAR_USUARIO:
            case MODIFICAR_USUARIO:
            case DESACTIVAR_USUARIO:
                return MODULO_USUARIOS;
            case REGISTRAR_TIPO:
            case CONSULTAR_TIPO:
            case MODIFICAR_TIPO:
            case ELIMINAR_TIPO:
                return MODULO_TIPOS;
            case PRODUCTOS_PEDIDO:
            case REGISTRAR_PEDIDO:
            case CONSULTAR_PEDIDO:
            case ELIMINAR_PEDIDO:
            case MODIFICAR_PEDIDO:
                return MODULO_PEDIDOS;
            case REGISTRAR_PAGO:
            case CONSULTAR_PAGOS:
            case CANCELAR_PAGO:
                return MODULO_PAGOS;
            default:
                return MENU;
        }
    }

    /** Devuelve el titulo que se muestra a la derecha del encabezado. */
    public String getTitulo() {
        switch (pagina) {
            case MENU:
                return "MENÚ PRINCIPAL";
            case MODULO_CLIENTES:
                return "CLIENTES";
            case MODULO_PROVEEDORES:
                return "PROVEEDORES";
            case MODULO_USUARIOS:
                return "USUARIOS";
            case MODULO_ARCHIVOS:
                return "ARCHIVOS";
            case SUBIR_ARCHIVO:
                return "SUBIR ARCHIVO CDR";
            case CONSULTAR_ARCHIVO:
                return "CONSULTAR ARCHIVO";
            case MODIFICAR_ARCHIVO:
                return "MODIFICAR ARCHIVO";
            case ELIMINAR_ARCHIVO:
                return "ELIMINAR ARCHIVOS";
            case REGISTRAR:
                return "REGISTRAR CLIENTE";
            case MODIFICAR:
                return "MODIFICAR CLIENTE";
            case CONSULTAR_CLIENTE:
                return "CONSULTAR CLIENTE";
            case ELIMINAR_CLIENTE:
                return "ELIMINAR CLIENTE";
            case REGISTRAR_PROVEEDOR:
                return "REGISTRAR PROVEEDOR";
            case CONSULTAR_PROVEEDOR:
                return "CONSULTAR PROVEEDOR";
            case MODIFICAR_PROVEEDOR:
                return "MODIFICAR PROVEEDOR";
            case ELIMINAR_PROVEEDOR:
                return "ELIMINAR PROVEEDOR";
            case REGISTRAR_USUARIO:
                return "REGISTRAR USUARIO";
            case CONSULTAR_USUARIO:
                return "CONSULTAR USUARIOS";
            case MODIFICAR_USUARIO:
                return "MODIFICAR USUARIO";
            case DESACTIVAR_USUARIO:
                return "DESACTIVAR USUARIO";
            case MODULO_TIPOS:
                return "TIPOS DE PRODUCTO";
            case REGISTRAR_TIPO:
                return "REGISTRAR TIPO DE PRODUCTO";
            case CONSULTAR_TIPO:
                return "CONSULTAR TIPOS DE PRODUCTO";
            case MODIFICAR_TIPO:
                return "MODIFICAR TIPO DE PRODUCTO";
            case ELIMINAR_TIPO:
                return "ELIMINAR TIPO DE PRODUCTO";
            case MODULO_PEDIDOS:
                return "PEDIDOS";
            case PRODUCTOS_PEDIDO:
                return "PRODUCTOS DEL PEDIDO";
            case REGISTRAR_PEDIDO:
                return "REGISTRAR PEDIDO";
            case CONSULTAR_PEDIDO:
                return "CONSULTAR PEDIDOS";
            case ELIMINAR_PEDIDO:
                return "ELIMINAR PEDIDOS";
            case MODIFICAR_PEDIDO:
                return "MODIFICAR PEDIDOS";
            case MODULO_PAGOS:
                return "PAGOS";
            case REGISTRAR_PAGO:
                return "REGISTRAR PAGO";
            case CONSULTAR_PAGOS:
                return "CONSULTAR PAGOS";
            case CANCELAR_PAGO:
                return "CANCELAR PAGO";
            default:
                return "";
        }
    }

    /** Indica si la pantalla actual es el menu principal. */
    public boolean isEnMenu() {
        return MENU.equals(pagina);
    }

    public boolean isEnModulo() {
        return MODULO_CLIENTES.equals(pagina) || MODULO_PROVEEDORES.equals(pagina)
                || MODULO_USUARIOS.equals(pagina) || MODULO_ARCHIVOS.equals(pagina) || MODULO_TIPOS.equals(pagina)
                || MODULO_PEDIDOS.equals(pagina) || MODULO_PAGOS.equals(pagina);
    }

    public String getPagina() {
        return pagina;
    }
}
