USE BarberiaDB;
GO
SET XACT_ABORT ON;
BEGIN TRANSACTION;
IF OBJECT_ID('dbo.usuario','U') IS NULL
CREATE TABLE dbo.usuario(codigo varchar(36) PRIMARY KEY,nombre nvarchar(80) NOT NULL UNIQUE,clave_hash varchar(200) NOT NULL,rol varchar(15) NOT NULL CHECK(rol IN ('ADMINISTRADOR','BARBERO')),barbero varchar(36) NULL REFERENCES barbero(codigo),activo bit NOT NULL DEFAULT 1,CHECK((rol='ADMINISTRADOR' AND barbero IS NULL) OR (rol='BARBERO' AND barbero IS NOT NULL)));
IF OBJECT_ID('dbo.producto','U') IS NULL
CREATE TABLE dbo.producto(codigo varchar(36) PRIMARY KEY,nombre nvarchar(100) NOT NULL UNIQUE,tipo varchar(10) NOT NULL CHECK(tipo IN ('VENTA','INSUMO')),precio decimal(12,2) NOT NULL CHECK(precio>=0),stock int NOT NULL CHECK(stock>=0),stock_minimo int NOT NULL CHECK(stock_minimo>=0),activo bit NOT NULL DEFAULT 1,CHECK(tipo='INSUMO' OR precio>0));
IF OBJECT_ID('dbo.movimiento_stock','U') IS NULL
CREATE TABLE dbo.movimiento_stock(id bigint IDENTITY PRIMARY KEY,producto varchar(36) NOT NULL REFERENCES producto(codigo),fecha datetime2 NOT NULL DEFAULT SYSDATETIME(),cantidad int NOT NULL CHECK(cantidad<>0),motivo varchar(15) NOT NULL CHECK(motivo IN ('INICIAL','ENTRADA','CONSUMO','VENTA')));
IF OBJECT_ID('dbo.venta','U') IS NULL
CREATE TABLE dbo.venta(codigo varchar(36) PRIMARY KEY,cliente varchar(36) NULL REFERENCES cliente(codigo),fecha datetime2 NOT NULL DEFAULT SYSDATETIME(),metodo_pago varchar(10) NOT NULL CHECK(metodo_pago IN ('EFECTIVO','YAPE','TARJETA')),total decimal(12,2) NOT NULL CHECK(total>0));
IF OBJECT_ID('dbo.detalle_venta','U') IS NULL
CREATE TABLE dbo.detalle_venta(venta varchar(36) NOT NULL REFERENCES venta(codigo),producto varchar(36) NOT NULL REFERENCES producto(codigo),cantidad int NOT NULL CHECK(cantidad>0),precio_unitario decimal(12,2) NOT NULL CHECK(precio_unitario>0),PRIMARY KEY(venta,producto));
IF OBJECT_ID('dbo.liquidacion','U') IS NULL
CREATE TABLE dbo.liquidacion(codigo varchar(36) PRIMARY KEY,barbero varchar(36) NOT NULL REFERENCES barbero(codigo),fecha date NOT NULL,porcentaje decimal(5,2) NOT NULL CHECK(porcentaje BETWEEN 1 AND 99),total decimal(12,2) NOT NULL,cantidad int NOT NULL CHECK(cantidad>0),monto_barbero decimal(12,2) NOT NULL, UNIQUE(barbero,fecha));
IF COL_LENGTH('dbo.atencion','liquidacion_id') IS NULL ALTER TABLE dbo.atencion ADD liquidacion_id varchar(36) NULL REFERENCES dbo.liquidacion(codigo);
COMMIT;
GO
