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
    public static final String CREAR_CUENTA = "crear-cuenta";

    @Inject
    private ClienteBeanUI clienteUI;

    @Inject
    private ProveedorBeanUI proveedorUI;

    @Inject
    private UsuarioBeanUI usuarioUI;

    private String pagina = MENU;

    /** Cambia a la pantalla indicada y deja sus formularios limpios. */
    public void ir(String destino) {
        clienteUI.limpiarRegistro();
        clienteUI.cancelarModificacion();
        proveedorUI.cancelarEdicion();
        usuarioUI.limpiarRegistro();
        if (CONSULTAR_PROVEEDOR.equals(destino) || MODIFICAR_PROVEEDOR.equals(destino)
                || ELIMINAR_PROVEEDOR.equals(destino)) {
            proveedorUI.limpiarBusqueda();
            proveedorUI.cancelarEliminar();
        }
        pagina = destino;
    }

    /** Abre la consulta de clientes sin modificar el estado de los otros formularios. */
    public void consultarCliente() {
        pagina = CONSULTAR_CLIENTE;
    }

    /** Abre la eliminación de clientes sin modificar el estado de los otros formularios. */
    public void eliminarCliente() {
        pagina = ELIMINAR_CLIENTE;
    }

    /** Regresa a la lista si se esta editando un cliente, o al menu principal en otro caso. */
    public void regresar() {
        if (MODIFICAR_PROVEEDOR.equals(pagina) && proveedorUI.getProveedorEdicion() != null) {
            proveedorUI.cancelarEdicion();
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
            case CREAR_CUENTA:
                return MODULO_USUARIOS;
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
            case CREAR_CUENTA:
                return "CREAR CUENTA";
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
                || MODULO_USUARIOS.equals(pagina);
    }

    public String getPagina() {
        return pagina;
    }
}
