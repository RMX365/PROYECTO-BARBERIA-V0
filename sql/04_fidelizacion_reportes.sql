USE BarberiaDB;
GO
SET XACT_ABORT ON;
BEGIN TRANSACTION;
IF OBJECT_ID('dbo.descuento_fidelidad','U') IS NULL
BEGIN
 CREATE TABLE dbo.descuento_fidelidad(codigo int PRIMARY KEY CHECK(codigo=1),visitas_requeridas int NOT NULL CHECK(visitas_requeridas>0),porcentaje decimal(5,2) NOT NULL CHECK(porcentaje BETWEEN 1 AND 100),activo bit NOT NULL);
 INSERT INTO dbo.descuento_fidelidad VALUES(1,5,10,1);
END;
IF COL_LENGTH('dbo.atencion','monto_descuento') IS NULL
BEGIN
 ALTER TABLE dbo.atencion ADD monto_descuento decimal(12,2) NOT NULL CONSTRAINT DF_atencion_descuento DEFAULT 0, visitas_canje int NULL, porcentaje_descuento decimal(5,2) NULL;
 DECLARE @ck sysname;
 SELECT @ck=name FROM sys.check_constraints WHERE parent_object_id=OBJECT_ID('dbo.atencion') AND parent_column_id=COLUMNPROPERTY(OBJECT_ID('dbo.atencion'),'total','ColumnId');
 IF @ck IS NOT NULL
 BEGIN
  DECLARE @sql nvarchar(max);
  SET @sql = N'ALTER TABLE dbo.atencion DROP CONSTRAINT ' + QUOTENAME(@ck);
  EXEC sys.sp_executesql @sql;
 END;
 ALTER TABLE dbo.atencion ADD CONSTRAINT CK_atencion_total_no_negativo CHECK(total>=0);
END;
IF OBJECT_ID('dbo.cierre_caja','U') IS NULL
BEGIN
 CREATE TABLE dbo.cierre_caja(fecha date PRIMARY KEY,fecha_cierre datetime2 NOT NULL DEFAULT SYSDATETIME());
 CREATE TABLE dbo.detalle_cierre_caja(fecha date NOT NULL REFERENCES dbo.cierre_caja(fecha),tipo varchar(10) NOT NULL CHECK(tipo IN ('SERVICIOS','PRODUCTOS')),metodo varchar(10) NOT NULL CHECK(metodo IN ('EFECTIVO','YAPE','TARJETA')),total decimal(19,2) NOT NULL CHECK(total>=0),PRIMARY KEY(fecha,tipo,metodo));
END;
COMMIT;
GO
