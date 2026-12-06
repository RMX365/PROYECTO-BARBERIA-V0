USE BarberiaDB;
GO
-- Opcional: índices para consultas de historial, cobros, liquidación y reportes.
-- No modifica datos. Ejecutar con una cuenta autorizada, previa copia de seguridad.
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID('dbo.atencion') AND name='IX_atencion_cliente_fecha')
 CREATE INDEX IX_atencion_cliente_fecha ON dbo.atencion(cliente,fecha) INCLUDE(pagada,visitas_canje);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID('dbo.atencion') AND name='IX_atencion_pago')
 CREATE INDEX IX_atencion_pago ON dbo.atencion(fecha_pago) INCLUDE(total,metodo_pago,barbero) WHERE pagada=1;
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID('dbo.venta') AND name='IX_venta_fecha')
 CREATE INDEX IX_venta_fecha ON dbo.venta(fecha) INCLUDE(total,metodo_pago);
GO
