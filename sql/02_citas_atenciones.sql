USE BarberiaDB;
GO
SET XACT_ABORT ON;
BEGIN TRANSACTION;
IF OBJECT_ID('dbo.cita','U') IS NULL
CREATE TABLE dbo.cita(codigo varchar(36) PRIMARY KEY, cliente varchar(36) NOT NULL REFERENCES cliente(codigo), barbero varchar(36) NOT NULL REFERENCES barbero(codigo), fecha date NOT NULL, hora_inicio time(0) NOT NULL, hora_fin time(0) NOT NULL, estado varchar(15) NOT NULL CHECK(estado IN ('PENDIENTE','ATENDIDA','CANCELADA','INASISTENCIA')), motivo nvarchar(250) NULL, CHECK(hora_fin>hora_inicio));
IF OBJECT_ID('dbo.detalle_cita','U') IS NULL
CREATE TABLE dbo.detalle_cita(cita varchar(36) NOT NULL REFERENCES cita(codigo), servicio varchar(36) NOT NULL REFERENCES item_servicio(codigo), precio decimal(12,2) NOT NULL CHECK(precio>0), duracion_min int NOT NULL CHECK(duracion_min>0), PRIMARY KEY(cita,servicio));
IF OBJECT_ID('dbo.atencion','U') IS NULL
CREATE TABLE dbo.atencion(codigo varchar(36) PRIMARY KEY, cliente varchar(36) NOT NULL REFERENCES cliente(codigo), barbero varchar(36) NOT NULL REFERENCES barbero(codigo), cita varchar(36) NULL REFERENCES cita(codigo), fecha date NOT NULL, total decimal(12,2) NOT NULL CHECK(total>0), pagada bit NOT NULL DEFAULT 0, metodo_pago varchar(10) NULL CHECK(metodo_pago IN ('EFECTIVO','YAPE','TARJETA')), fecha_pago datetime2(0) NULL, liquidada bit NOT NULL DEFAULT 0, CHECK((pagada=0 AND metodo_pago IS NULL AND fecha_pago IS NULL) OR (pagada=1 AND metodo_pago IS NOT NULL AND fecha_pago IS NOT NULL)));
IF NOT EXISTS(SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID('dbo.atencion') AND name='UX_atencion_cita') CREATE UNIQUE INDEX UX_atencion_cita ON dbo.atencion(cita) WHERE cita IS NOT NULL;
IF OBJECT_ID('dbo.detalle_atencion','U') IS NULL
CREATE TABLE dbo.detalle_atencion(atencion varchar(36) NOT NULL REFERENCES atencion(codigo), servicio varchar(36) NOT NULL REFERENCES item_servicio(codigo), precio decimal(12,2) NOT NULL CHECK(precio>0), duracion_min int NOT NULL CHECK(duracion_min>0), PRIMARY KEY(atencion,servicio));
IF NOT EXISTS(SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID('dbo.cita') AND name='IX_cita_agenda') CREATE INDEX IX_cita_agenda ON dbo.cita(barbero,fecha,hora_inicio) INCLUDE(hora_fin,estado);
COMMIT;
GO
