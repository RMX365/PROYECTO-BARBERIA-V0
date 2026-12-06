# V1.1 — primera etapa del upgrade

Base: V1.0 validada por el usuario. No se eliminan tablas ni registros.

1. Respaldar la V1.0 y la base de datos. Cerrar instancias anteriores.
2. Copiar config.properties de la V1.0, abrir proyecto en NetBeans, Clean and Build, F6.
3. En Usuarios, identificar el barbero asociado y desactivar la cuenta duplicada que no se conservará. Restablecer la clave de la cuenta elegida, si corresponde. No se borran cuentas.
4. Ejecutar sql/06_usuarios_activos.sql con SSMS como administrador. Si quedan duplicados, el script muestra las cuentas y no crea el índice. Repetir tras resolverlos.
5. Comprobar inicio de sesión con la clave nueva, rechazo de la antigua, rechazo de cuentas inactivas, reactivación cuando no exista otra cuenta activa, bloqueo de duplicados, edición de nombre y bloqueo de desactivación propia. Revisar navegación y módulos anteriores.

Cambios: navegación lateral, FXML independiente de Usuarios, búsqueda, identificación del barbero asociado, cambio de nombre (excepto cuenta propia), reset de clave con confirmación, estado lógico y filtro de clientes inactivos. Se mantiene PBKDF2 y la autorización por roles.

Pendiente de etapas posteriores: conversión de otros módulos a FXML, consultas asíncronas, historial directo desde Clientes, cambio de barbero de una atención, confirmación de combos afectados, pruebas gráficas automáticas. No se alteraron reglas financieras. La desactivación impide nuevos accesos, no revoca sesiones abiertas en otros procesos.

Pruebas locales: dominio y permisos con JDK 21; no se dispone de JavaFX 25 ni SQL Server para integración. XML bien formado no equivale a carga FXML comprobada.
