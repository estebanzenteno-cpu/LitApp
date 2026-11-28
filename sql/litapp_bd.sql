-- =====================================================================
-- LitApp - Script de base de datos (MySQL 8 / MySQL Workbench)
-- Basado en el MER "MER LilApp (corregido)".
--
-- Cómo usarlo en Workbench:
--   1. Abre el archivo (File > Open SQL Script).
--   2. Si ya existe una base "lit_app" con tablas viejas y no necesitas
--      sus datos, quita el comentario de la línea DROP DATABASE.
--      OJO: borra la base completa con todos sus datos.
--   3. Ejecuta todo con el rayo (Execute) o Ctrl + Shift + Enter.
--
-- Si su proyecto usa otro nombre de base, cambia "lit_app" en las dos
-- líneas de CREATE DATABASE y USE.
-- =====================================================================

DROP DATABASE IF EXISTS lit_app;
CREATE DATABASE IF NOT EXISTS lit_app
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
USE lit_app;

-- ---------------------------------------------------------------------
-- Catálogos
-- ---------------------------------------------------------------------

-- Rol: gerente, empleado o cliente (relación Tiene con Usuario)
CREATE TABLE rol (
  idRol   INT          NOT NULL AUTO_INCREMENT,
  nombre  VARCHAR(30)  NOT NULL,
  PRIMARY KEY (idRol),
  UNIQUE KEY uq_rol_nombre (nombre)
) ENGINE = InnoDB;

-- TipoProducto: camisas, notas, lonas... (relación Pertenece con Producto)
CREATE TABLE tipoproducto (
  idTipoProducto  INT          NOT NULL AUTO_INCREMENT,
  nombre          VARCHAR(50)  NOT NULL,
  PRIMARY KEY (idTipoProducto),
  UNIQUE KEY uq_tipoproducto_nombre (nombre)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Cliente
-- ---------------------------------------------------------------------
CREATE TABLE cliente (
  idCliente         INT           NOT NULL AUTO_INCREMENT,
  nombres           VARCHAR(50)   NOT NULL,
  apellidoPaterno   VARCHAR(50)   NOT NULL,
  apellidoMaterno   VARCHAR(50)   NULL,
  correo            VARCHAR(100)  NOT NULL,
  telefono          VARCHAR(10)   NOT NULL,
  constanciaFiscal  VARCHAR(255)  NULL COMMENT 'Ruta del PDF guardado en el servidor',
  estatus           ENUM('activo','inactivo') NOT NULL DEFAULT 'activo',
  PRIMARY KEY (idCliente),
  UNIQUE KEY uq_cliente_correo (correo),
  CONSTRAINT ck_cliente_telefono CHECK (telefono REGEXP '^[0-9]{10}$'),
  CONSTRAINT ck_cliente_correo   CHECK (correo LIKE '%_@_%._%')
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Usuario (personal y clientes)
--   Tiene:  N usuarios - 1 rol           -> FK idRol
--   Accede: 0..1 usuario - 0..1 cliente  -> FK idCliente opcional y única
-- ---------------------------------------------------------------------
CREATE TABLE usuario (
  idUsuario      INT           NOT NULL AUTO_INCREMENT,
  nombreUsuario  VARCHAR(50)   NOT NULL,
  contrasena     VARCHAR(255)  NOT NULL COMMENT 'Guardar cifrada (hash), nunca en texto plano',
  estatus        ENUM('activo','inactivo') NOT NULL DEFAULT 'activo',
  idRol          INT           NOT NULL,
  idCliente      INT           NULL COMMENT 'Solo para usuarios con rol cliente',
  PRIMARY KEY (idUsuario),
  UNIQUE KEY uq_usuario_nombre (nombreUsuario),
  UNIQUE KEY uq_usuario_cliente (idCliente),
  CONSTRAINT fk_usuario_rol
    FOREIGN KEY (idRol) REFERENCES rol (idRol)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_usuario_cliente
    FOREIGN KEY (idCliente) REFERENCES cliente (idCliente)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Proveedor y la relación Ofrece (N:M con TipoProducto)
-- ---------------------------------------------------------------------
CREATE TABLE proveedor (
  idProveedor  INT           NOT NULL AUTO_INCREMENT,
  nombre       VARCHAR(50)   NOT NULL,
  telefono     VARCHAR(10)   NOT NULL,
  direccion    VARCHAR(100)  NOT NULL,
  estatus      ENUM('activo','inactivo') NOT NULL DEFAULT 'activo',
  PRIMARY KEY (idProveedor),
  CONSTRAINT ck_proveedor_telefono CHECK (telefono REGEXP '^[0-9]{10}$')
) ENGINE = InnoDB;

CREATE TABLE proveedor_tipoproducto (
  idProveedor     INT NOT NULL,
  idTipoProducto  INT NOT NULL,
  PRIMARY KEY (idProveedor, idTipoProducto),
  CONSTRAINT fk_ofrece_proveedor
    FOREIGN KEY (idProveedor) REFERENCES proveedor (idProveedor)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_ofrece_tipoproducto
    FOREIGN KEY (idTipoProducto) REFERENCES tipoproducto (idTipoProducto)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Producto (catálogo) - Pertenece: N productos - 1 tipo
-- ---------------------------------------------------------------------
CREATE TABLE producto (
  idProducto      INT            NOT NULL AUTO_INCREMENT,
  nombre          VARCHAR(80)    NOT NULL,
  descripcion     VARCHAR(255)   NULL,
  precio          DECIMAL(10,2)  NOT NULL,
  imagen          VARCHAR(255)   NULL COMMENT 'Ruta de la imagen',
  estatus         ENUM('activo','inactivo') NOT NULL DEFAULT 'activo',
  idTipoProducto  INT            NOT NULL,
  PRIMARY KEY (idProducto),
  CONSTRAINT ck_producto_precio CHECK (precio >= 0),
  CONSTRAINT fk_producto_tipo
    FOREIGN KEY (idTipoProducto) REFERENCES tipoproducto (idTipoProducto)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Archivo (CDR)
--   Posee: 1 cliente - N archivos   -> FK idCliente
--   Sube:  1 usuario - N archivos   -> FK idUsuario
-- ---------------------------------------------------------------------
CREATE TABLE archivo (
  idArchivo    INT           NOT NULL AUTO_INCREMENT,
  nombre       VARCHAR(100)  NOT NULL,
  fecha        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  descripcion  VARCHAR(255)  NULL,
  archivoCdr   VARCHAR(255)  NOT NULL COMMENT 'Ruta del .cdr guardado en el servidor',
  estatus      ENUM('activo','inactivo') NOT NULL DEFAULT 'activo',
  idCliente    INT           NOT NULL,
  idUsuario    INT           NOT NULL,
  PRIMARY KEY (idArchivo),
  CONSTRAINT ck_archivo_cdr CHECK (LOWER(archivoCdr) LIKE '%.cdr'),
  CONSTRAINT fk_archivo_cliente
    FOREIGN KEY (idCliente) REFERENCES cliente (idCliente)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_archivo_usuario
    FOREIGN KEY (idUsuario) REFERENCES usuario (idUsuario)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Cotización - Solicita: 1 cliente - N cotizaciones
-- ---------------------------------------------------------------------
CREATE TABLE cotizacion (
  idCotizacion  INT            NOT NULL AUTO_INCREMENT,
  fecha         DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
  total         DECIMAL(10,2)  NOT NULL DEFAULT 0,
  estatus       ENUM('guardada','enviada') NOT NULL DEFAULT 'guardada',
  idCliente     INT            NOT NULL,
  PRIMARY KEY (idCotizacion),
  -- Necesaria para que pedido pueda exigir el mismo cliente que la cotización
  UNIQUE KEY uq_cotizacion_cliente (idCotizacion, idCliente),
  CONSTRAINT ck_cotizacion_total CHECK (total >= 0),
  CONSTRAINT fk_cotizacion_cliente
    FOREIGN KEY (idCliente) REFERENCES cliente (idCliente)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE = InnoDB;

-- Contiene (N:M Cotización - Producto) con sus atributos
CREATE TABLE detalle_cotizacion (
  idDetalleCotizacion  INT            NOT NULL AUTO_INCREMENT,
  idCotizacion         INT            NOT NULL,
  idProducto           INT            NOT NULL,
  cantidad             INT            NOT NULL,
  especificaciones     TEXT           NULL COMMENT 'Talla, color, medidas, etc.',
  precioUnitario       DECIMAL(10,2)  NOT NULL COMMENT 'Precio aplicado al cotizar (histórico)',
  subtotal             DECIMAL(10,2)  GENERATED ALWAYS AS (cantidad * precioUnitario) STORED,
  PRIMARY KEY (idDetalleCotizacion),
  CONSTRAINT ck_detcot_cantidad CHECK (cantidad > 0),
  CONSTRAINT ck_detcot_precio   CHECK (precioUnitario >= 0),
  CONSTRAINT fk_detcot_cotizacion
    FOREIGN KEY (idCotizacion) REFERENCES cotizacion (idCotizacion)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_detcot_producto
    FOREIGN KEY (idProducto) REFERENCES producto (idProducto)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Pedido
--   Realiza: 1 cliente - N pedidos            -> FK idCliente
--   Genera:  0..1 cotización - 0..1 pedido    -> FK idCotizacion opcional y única
-- ---------------------------------------------------------------------
CREATE TABLE pedido (
  idPedido       INT            NOT NULL AUTO_INCREMENT COMMENT 'Folio del pedido',
  fechaRegistro  DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
  tipoTrabajo    VARCHAR(50)    NOT NULL,
  total          DECIMAL(10,2)  NOT NULL DEFAULT 0,
  recibo         VARCHAR(255)   NULL COMMENT 'Ruta del PDF del recibo, si se guarda',
  estatus        ENUM('pendiente_anticipo','en_proceso','finalizado','entregado','cancelado')
                 NOT NULL DEFAULT 'pendiente_anticipo',
  idCliente      INT            NOT NULL,
  idCotizacion   INT            NULL,
  PRIMARY KEY (idPedido),
  UNIQUE KEY uq_pedido_cotizacion (idCotizacion),
  CONSTRAINT ck_pedido_total CHECK (total >= 0),
  CONSTRAINT fk_pedido_cliente
    FOREIGN KEY (idCliente) REFERENCES cliente (idCliente)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  -- Si el pedido viene de una cotización, debe ser del mismo cliente.
  -- Si idCotizacion es NULL (pedido directo), MySQL no revisa esta FK.
  CONSTRAINT fk_pedido_cotizacion_cliente
    FOREIGN KEY (idCotizacion, idCliente) REFERENCES cotizacion (idCotizacion, idCliente)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE = InnoDB;

-- Incluye (N:M Pedido - Producto) con sus atributos
CREATE TABLE detalle_pedido (
  idDetallePedido  INT            NOT NULL AUTO_INCREMENT,
  idPedido         INT            NOT NULL,
  idProducto       INT            NOT NULL,
  cantidad         INT            NOT NULL,
  precioUnitario   DECIMAL(10,2)  NOT NULL COMMENT 'Precio aplicado en el pedido (histórico)',
  subtotal         DECIMAL(10,2)  GENERATED ALWAYS AS (cantidad * precioUnitario) STORED,
  PRIMARY KEY (idDetallePedido),
  CONSTRAINT ck_detped_cantidad CHECK (cantidad > 0),
  CONSTRAINT ck_detped_precio   CHECK (precioUnitario >= 0),
  CONSTRAINT fk_detped_pedido
    FOREIGN KEY (idPedido) REFERENCES pedido (idPedido)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_detped_producto
    FOREIGN KEY (idProducto) REFERENCES producto (idProducto)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Pago
--   Recibe: 1 pedido - N pagos      -> FK idPedido
--   Quién lo registró               -> FK idUsuario
-- ---------------------------------------------------------------------
CREATE TABLE pago (
  idPago      INT            NOT NULL AUTO_INCREMENT,
  monto       DECIMAL(10,2)  NOT NULL,
  metodoPago  ENUM('efectivo','tarjeta','transferencia') NOT NULL,
  tipo        ENUM('anticipo','parcial') NOT NULL,
  fecha       DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
  estatus     ENUM('activo','cancelado') NOT NULL DEFAULT 'activo',
  idPedido    INT            NOT NULL,
  idUsuario   INT            NOT NULL,
  PRIMARY KEY (idPago),
  CONSTRAINT ck_pago_monto CHECK (monto > 0),
  CONSTRAINT fk_pago_pedido
    FOREIGN KEY (idPedido) REFERENCES pedido (idPedido)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_pago_usuario
    FOREIGN KEY (idUsuario) REFERENCES usuario (idUsuario)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Regla del rol cliente (Accede)
--   - Una cuenta con rol "cliente" debe estar vinculada a un cliente.
--   - Una cuenta de personal (gerente/empleado) no puede tener idCliente.
-- ---------------------------------------------------------------------
DELIMITER $$

CREATE TRIGGER trg_usuario_rol_cliente_ins
BEFORE INSERT ON usuario
FOR EACH ROW
BEGIN
  DECLARE vRol VARCHAR(30);
  SELECT nombre INTO vRol FROM rol WHERE idRol = NEW.idRol;
  IF vRol = 'cliente' AND NEW.idCliente IS NULL THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'Una cuenta con rol cliente debe estar vinculada a un cliente';
  END IF;
  IF vRol <> 'cliente' AND NEW.idCliente IS NOT NULL THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'Solo las cuentas con rol cliente pueden vincularse a un cliente';
  END IF;
END$$

CREATE TRIGGER trg_usuario_rol_cliente_upd
BEFORE UPDATE ON usuario
FOR EACH ROW
BEGIN
  DECLARE vRol VARCHAR(30);
  SELECT nombre INTO vRol FROM rol WHERE idRol = NEW.idRol;
  IF vRol = 'cliente' AND NEW.idCliente IS NULL THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'Una cuenta con rol cliente debe estar vinculada a un cliente';
  END IF;
  IF vRol <> 'cliente' AND NEW.idCliente IS NOT NULL THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'Solo las cuentas con rol cliente pueden vincularse a un cliente';
  END IF;
END$$

DELIMITER ;

-- ---------------------------------------------------------------------
-- Reglas que se validan en la aplicación (no en la base):
--   - Recalcular cotizacion.total y pedido.total como la suma de los
--     subtotales de su detalle.
--   - Al registrar un pago, comprobar en la misma transacción que la suma
--     de pagos activos no supere pedido.total.
--   - "Eliminar" = cambiar estatus; no hacer DELETE en clientes,
--     proveedores, productos, archivos ni usuarios.
--   - Validar que el archivo subido sea un CDR real, no solo la extensión.
-- ---------------------------------------------------------------------

-- ---------------------------------------------------------------------
-- Datos iniciales de catálogos
-- (los usuarios se crean desde la aplicación para que la contraseña
--  quede cifrada con el mismo método que usa el código)
-- ---------------------------------------------------------------------
INSERT INTO rol (nombre) VALUES ('gerente'), ('empleado'), ('cliente');

INSERT INTO tipoproducto (nombre) VALUES ('camisas'), ('notas'), ('lonas');usuarioidUsuarionombreUsuario