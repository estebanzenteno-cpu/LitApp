package mx.lilapp.integration;

import mx.lilapp.facade.*;
import mx.lilapp.persistence.persistence.HibernateUtil;

public final class ServiceFacadeLocator {

    private static FacadeCliente facadeCliente;
    private static FacadeProveedor facadeProveedor;
    private static FacadeTipoProducto facadeTipoProducto;
    private static FacadeRol facadeRol;
    private static FacadeUsuario facadeUsuario;
    private static FacadeArchivo facadeArchivo;
    private static FacadeProducto facadeProducto;
    private static FacadeCotizacion facadeCotizacion;
    private static FacadePedido facadePedido;
    private static FacadePago facadePago;

    /** Evita que se creen instancias de esta clase. */
    private ServiceFacadeLocator() {
    }

    /** Devuelve la instancia unica de FacadeCliente. */
    public static synchronized FacadeCliente getInstanceFacadeCliente() {
        if (facadeCliente == null) {
            facadeCliente = new FacadeCliente();
        }
        return facadeCliente;
    }

    /** Devuelve la instancia unica de FacadeProveedor. */
    public static synchronized FacadeProveedor getInstanceFacadeProveedor() {
        if (facadeProveedor == null) {
            facadeProveedor = new FacadeProveedor();
        }
        return facadeProveedor;
    }

    /** Devuelve la instancia unica de FacadeTipoProducto. */
    public static synchronized FacadeTipoProducto getInstanceFacadeTipoProducto() {
        if (facadeTipoProducto == null) {
            facadeTipoProducto = new FacadeTipoProducto();
        }
        return facadeTipoProducto;
    }

    /** Devuelve la instancia unica de FacadeRol. */
    public static synchronized FacadeRol getInstanceFacadeRol() {
        if (facadeRol == null) {
            facadeRol = new FacadeRol();
        }
        return facadeRol;
    }

    /** Devuelve la instancia unica de FacadeUsuario. */
    public static synchronized FacadeUsuario getInstanceFacadeUsuario() {
        if (facadeUsuario == null) {
            facadeUsuario = new FacadeUsuario();
        }
        return facadeUsuario;
    }

    /** Devuelve la instancia unica de FacadeArchivo. */
    public static synchronized FacadeArchivo getInstanceFacadeArchivo() {
        if (facadeArchivo == null) {
            facadeArchivo = new FacadeArchivo();
        }
        return facadeArchivo;
    }

    /** Devuelve la instancia unica de FacadeProducto. */
    public static synchronized FacadeProducto getInstanceFacadeProducto() {
        if (facadeProducto == null) {
            facadeProducto = new FacadeProducto();
        }
        return facadeProducto;
    }

    /** Devuelve la instancia unica de FacadeCotizacion. */
    public static synchronized FacadeCotizacion getInstanceFacadeCotizacion() {
        if (facadeCotizacion == null) {
            facadeCotizacion = new FacadeCotizacion();
        }
        return facadeCotizacion;
    }

    /** Devuelve la instancia unica de FacadePedido. */
    public static synchronized FacadePedido getInstanceFacadePedido() {
        if (facadePedido == null) {
            facadePedido = new FacadePedido();
        }
        return facadePedido;
    }

    /** Devuelve la instancia unica de FacadePago. */
    public static synchronized FacadePago getInstanceFacadePago() {
        if (facadePago == null) {
            facadePago = new FacadePago();
        }
        return facadePago;
    }

    /** Libera la conexion a la base de datos usada en la peticion actual. */
    public static void liberarRecursos() {
        HibernateUtil.closeEntityManager();
    }
}
