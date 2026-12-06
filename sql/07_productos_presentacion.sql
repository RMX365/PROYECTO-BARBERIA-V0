USE BarberiaDB;
GO
SET XACT_ABORT ON;
BEGIN TRY
    IF DB_NAME() <> N'BarberiaDB'
        THROW 51001, 'Seleccione BarberiaDB antes de ejecutar la migracion.', 1;
    BEGIN TRANSACTION;
    IF OBJECT_ID(N'dbo.producto',N'U') IS NULL
        THROW 51000, 'Falta la tabla producto. Instale primero los scripts 01 a 04 y 06.', 1;
    IF COL_LENGTH('dbo.producto','marca') IS NULL
        ALTER TABLE dbo.producto ADD marca nvarchar(100) NOT NULL CONSTRAINT DF_producto_marca DEFAULT (N'') WITH VALUES;
    IF COL_LENGTH('dbo.producto','contenido') IS NULL
        ALTER TABLE dbo.producto ADD contenido decimal(12,3) NULL;
    IF COL_LENGTH('dbo.producto','unidad_medida') IS NULL
        ALTER TABLE dbo.producto ADD unidad_medida varchar(12) NULL;

    -- SQL dinámico para compilar después de añadir las columnas en esta transacción.
    IF OBJECT_ID(N'dbo.CK_producto_presentacion',N'C') IS NULL
        EXEC sys.sp_executesql N'ALTER TABLE dbo.producto WITH CHECK ADD CONSTRAINT CK_producto_presentacion CHECK ((contenido IS NULL AND unidad_medida IS NULL) OR (contenido IS NOT NULL AND contenido > 0 AND unidad_medida IS NOT NULL AND unidad_medida IN (''GRAMO'',''KILOGRAMO'',''MILILITRO'',''LITRO'',''UNIDAD'')))';
    IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.producto') AND name=N'UX_producto_identidad')
        EXEC sys.sp_executesql N'CREATE UNIQUE INDEX UX_producto_identidad ON dbo.producto(marca,nombre,contenido,unidad_medida)';

    -- Quitar únicamente la restricción UNIQUE antigua de una sola columna: nombre.
    DECLARE @ck sysname, @sql nvarchar(max);
    SELECT @ck=k.name FROM sys.key_constraints k
    WHERE k.parent_object_id=OBJECT_ID(N'dbo.producto') AND k.type='UQ'
      AND (SELECT COUNT(*) FROM sys.index_columns ic WHERE ic.object_id=k.parent_object_id AND ic.index_id=k.unique_index_id AND ic.key_ordinal>0)=1
      AND EXISTS (SELECT 1 FROM sys.index_columns ic JOIN sys.columns col ON col.object_id=ic.object_id AND col.column_id=ic.column_id WHERE ic.object_id=k.parent_object_id AND ic.index_id=k.unique_index_id AND ic.key_ordinal=1 AND col.name=N'nombre');
    IF @ck IS NOT NULL
    BEGIN
        SET @sql=N'ALTER TABLE dbo.producto DROP CONSTRAINT '+QUOTENAME(@ck);
        EXEC sys.sp_executesql @sql;
    END;
    COMMIT TRANSACTION;
    PRINT N'V2.0: inventario actualizado. Marcas y presentaciones anteriores sin especificar; complete desde la aplicación.';
END TRY
BEGIN CATCH
    IF XACT_STATE()<>0 ROLLBACK TRANSACTION;
    THROW;
END CATCH;
GO
