USE BarberiaDB;
GO
-- Primero desactivar manualmente las cuentas duplicadas desde Usuarios.
IF EXISTS (SELECT barbero FROM dbo.usuario WHERE activo=1 AND barbero IS NOT NULL GROUP BY barbero HAVING COUNT(*)>1)
BEGIN
    SELECT codigo,nombre,barbero FROM dbo.usuario WHERE activo=1 AND barbero IN (SELECT barbero FROM dbo.usuario WHERE activo=1 AND barbero IS NOT NULL GROUP BY barbero HAVING COUNT(*)>1);
    THROW 50001, 'Resuelva las cuentas duplicadas desde la aplicacion antes de crear el indice.', 1;
END;
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID('dbo.usuario') AND name='UX_usuario_barbero_activo')
    CREATE UNIQUE INDEX UX_usuario_barbero_activo ON dbo.usuario(barbero) WHERE activo=1 AND barbero IS NOT NULL;
GO
