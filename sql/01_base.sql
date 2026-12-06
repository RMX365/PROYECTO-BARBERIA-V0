IF DB_ID(N'BarberiaDB') IS NULL EXEC(N'CREATE DATABASE BarberiaDB');
GO
USE BarberiaDB;
GO
SET XACT_ABORT ON;
BEGIN TRANSACTION;
CREATE TABLE persona (
 codigo varchar(36) PRIMARY KEY, tipo_documento varchar(3) NOT NULL CHECK(tipo_documento IN ('DNI','CE')),
 numero_documento varchar(12) NOT NULL UNIQUE,
 nombres nvarchar(100) NOT NULL, apellido_paterno nvarchar(100) NOT NULL, apellido_materno nvarchar(100) NOT NULL,
 celular varchar(9) NOT NULL CHECK(LEN(celular)=9 AND celular NOT LIKE '%[^0-9]%'), activo bit NOT NULL DEFAULT 1,
 CHECK(numero_documento NOT LIKE '%[^0-9]%' AND ((tipo_documento='DNI' AND LEN(numero_documento)=8) OR (tipo_documento='CE' AND LEN(numero_documento) BETWEEN 9 AND 12)))
);
CREATE TABLE cliente(codigo varchar(36) PRIMARY KEY REFERENCES persona(codigo), visitas int NOT NULL DEFAULT 0 CHECK(visitas>=0), fecha_registro date NOT NULL DEFAULT CAST(GETDATE() AS date));
CREATE TABLE barbero(codigo varchar(36) PRIMARY KEY REFERENCES persona(codigo), hora_inicio time(0) NOT NULL, hora_fin time(0) NOT NULL, CHECK(hora_fin>hora_inicio));
CREATE TABLE categoria_servicio(codigo varchar(36) PRIMARY KEY,nombre nvarchar(100) NOT NULL UNIQUE);
CREATE TABLE item_servicio(codigo varchar(36) PRIMARY KEY,nombre nvarchar(100) NOT NULL UNIQUE,tipo varchar(10) NOT NULL CHECK(tipo IN ('INDIVIDUAL','COMBO')),precio decimal(12,2) NOT NULL CHECK(precio>0),duracion_min int NOT NULL CHECK(duracion_min>0),activo bit NOT NULL DEFAULT 1);
CREATE TABLE servicio_individual(codigo varchar(36) PRIMARY KEY REFERENCES item_servicio(codigo),categoria varchar(36) NOT NULL REFERENCES categoria_servicio(codigo));
CREATE TABLE combo(codigo varchar(36) PRIMARY KEY REFERENCES item_servicio(codigo));
CREATE TABLE combo_servicio(combo varchar(36) NOT NULL REFERENCES combo(codigo),servicio varchar(36) NOT NULL REFERENCES servicio_individual(codigo),PRIMARY KEY(combo,servicio));
COMMIT;
GO
