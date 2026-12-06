# SistemaBarberia — V2.0

Sistema académico de escritorio para Cave Barber, desarrollado con Java 25 LTS, JavaFX 25, Apache NetBeans 32 (Java Application / Ant), JDBC y SQL Server 2025. Conserva los 40 requerimientos funcionales y los ocho bloques A–H. Base de esta versión: V1.1.1, cuya validación manual el usuario confirmó como correcta.

V2.0 incorpora marcas, presentaciones, edición y estados del inventario, y búsqueda dinámica de productos para ventas. Conserva la búsqueda de clientes por DNI/CE. Queda **pendiente de regresión en Windows**. El ZIP contiene las fuentes, no un ejecutable precompilado ni una base de datos con información de clientes.

## 1. Actualizar desde V1.1.1

1. Cerrar la aplicación y respaldar la carpeta anterior y BarberiaDB.
2. Extraer el ZIP en una carpeta distinta. Copiar el `config.properties` local de la versión anterior a la raíz del proyecto. No publicar este archivo.
3. Confirmar la ruta `javafx.path` en `nbproject/project.properties` (carpeta `lib` de JavaFX SDK 25) y la plataforma JDK 25 en NetBeans.
4. **Con la aplicación cerrada, ejecutar únicamente `sql/07_productos_presentacion.sql` en SSMS con una cuenta autorizada.** Verificar Mensajes y no continuar si hay error. La migración es transaccional y conserva los registros existentes. No repetir los scripts anteriores. No ejecutar la V1.1.1 sobre el esquema migrado: sus INSERT de productos no incluyen columnas explícitas. Para volver atrás, restaurar el respaldo previo de código y base de datos.
5. Abrir el proyecto en NetBeans, Clean and Build y F6. Iniciar sesión con la cuenta existente.
6. Opcional: ejecutar `probar-vistas.bat` con el JDK 25 y SDK JavaFX 25 configurados. No utiliza la base de datos. Para repetir pruebas no gráficas, usar `probar-dominio.bat` y `probar-permisos.bat`.
7. Completar la lista de regresión `docs/08_validacion_final.md` antes de sustituir el respaldo estable.

## 2. Instalación desde cero (docente / demostración)

- Instalar JDK 25, NetBeans con soporte Java/Ant, JavaFX SDK 25 para el sistema operativo y SQL Server 2025 Developer para desarrollo académico. Se incluye el controlador JDBC de Microsoft; no se incluye el SDK JavaFX ni el servidor SQL.
- Ajustar `javafx.path` a la carpeta `lib` del SDK. En NetBeans seleccionar JDK 25 como plataforma y verificar Source/Binary Format 25.
- En una instancia de prueba SIN una base BarberiaDB existente, conectar a SSMS como administrador y ejecutar `sql/01_base.sql`, `02_citas_atenciones.sql`, `03_usuarios_inventario.sql` y `04_fidelizacion_reportes.sql` en ese orden. Ejecutar también `06_usuarios_activos.sql` (único usuario activo por barbero) y `07_productos_presentacion.sql`; `05_indices_opcionales.sql` es opcional. El 04 ya incluye la corrección de SQL dinámico validada en el Avance 04.
- Si BarberiaDB ya existe, detenerse y respaldarla; no ejecutar 01 indiscriminadamente. La actualización desde V1.1.1 requiere el script 07.
- Configurar TCP/IP y autenticación mixta si se usa login SQL. Comprobar host, instancia y puerto. Crear un login de aplicación dedicado y su usuario en BarberiaDB con permisos de lectura y escritura según `sql/instalacion_usuario_ejemplo.sql.txt`. No usar `sa` ni conceder db_owner a la aplicación.
- Copiar `config.example.properties` como `config.properties` en la raíz. Editar `db.url`, `db.username` y `db.password` localmente. El ejemplo utiliza localhost:1433 y BarberiaDB. Si la contraseña contiene barras inversas, escapar según Java Properties o utilizar la variable de entorno `BARBERIA_DB_PASSWORD`.
- Clean and Build, F6. En una base nueva pulsar Crear primer administrador y establecer credenciales propias. Esta cuenta es distinta del login JDBC.
- Alternativamente, después de Clean and Build, ejecutar `ejecutar.bat` desde la raíz. Usa el JDK en JAVA_HOME o PATH y la ruta JavaFX configurada (o JAVAFX_PATH si está definida). Requiere `dist/SistemaBarberia.jar` generado en el equipo. No es un instalador autónomo.
- Usar únicamente datos ficticios para la exposición. No enviar el archivo privado config.properties, bases con datos reales ni credenciales al docente. El repositorio y el ZIP de entrega deben excluir build, dist y nbproject/private.

## 3. Arquitectura y alcance

`FXML + CSS → controller → service → dao → JDBC → SQL Server`, con entidades del dominio en `model` y enums en `model.enums`. Las 19 vistas y componentes FXML tienen su controlador asociado. Se conserva el componente compartido `FormularioPersona` en Java para evitar duplicar campos. Los diálogos dinámicos y las columnas de tablas se crean en controladores. Las consultas de navegación son cancelables; las operaciones explícitas se ejecutan en un único trabajador con datos capturados en el hilo gráfico y actualizaciones devueltas al hilo gráfico. No se incorporaron frameworks ni nuevas dependencias.

- Administrador: Inicio, Clientes, Barberos, Servicios y combos, Citas, Atenciones e historial, Usuarios, Inventario, Ventas, Liquidaciones, Fidelización, Cierre de caja y Reportes.
- Barbero: solo consulta de su agenda personal, filtro obligatorio en el servicio.
- Usuarios: edición de nombre, recuperación mediante contraseña nueva, desactivación/reactivación, una cuenta activa por barbero. PBKDF2 con sal aleatoria y 600 000 iteraciones. No se puede desactivar la propia cuenta ni el último administrador activo. No se revocan sesiones abiertas en otros procesos.
- Clientes: DNI/CE único; celular de nueve dígitos compartible; reactivación conserva visitas e historial. Catálogo de categorías dinámicas y combos con precio propio; desactivar un servicio permite confirmar los combos afectados.
- Citas: intervalos de disponibilidad de 15 minutos, no se permiten cruces ni fuera de horario. Atención con o sin cita; se puede cambiar barbero solo antes del pago, preservando la asignación original de la cita.

- Selector de clientes compartido: búsqueda exacta y asíncrona por DNI o CE, sin cargar listas completas; conserva el UUID interno. Permite consultar historial de inactivos, no crear operaciones nuevas con ellos. En ventas, dejar el documento vacío o pulsar Limpiar cliente permite vender sin cliente; si se escribió un documento, debe verificarse antes de registrar.

## 4. Reglas financieras conservadas

- Pago, fidelidad e incremento de visitas en una transacción. Configuración inicial: cinco visitas pagadas, 10%, activa; beneficio opcional para la atención siguiente al umbral. El canje reinicia la elegibilidad, no el historial.
- Ticket interno de atención pagada, vista previa y TXT UTF-8; no es comprobante tributario ni impresión directa.
- Ventas y consumo manual de insumos actualizan stock; se rechaza stock insuficiente. Liquidación diaria por barbero: porcentaje de 50% por defecto, modificable; solo servicios pagados no liquidados, por importes netos. No admite nuevos cobros del mismo barbero durante un día ya liquidado.
- Caja: seis totales por concepto y método; ingresos por fecha de pago y fecha de venta. Cierre único, definitivo, sin reapertura. Se rechazan nuevos cobros y ventas en fecha cerrada. Liquidar y cerrar al final de la jornada.
- Reportes diarios/mensuales y elementos de atención pagada (combo cuenta como elemento propio), CSV con punto y coma, UTF-8 BOM y protección básica contra fórmulas. Días sin movimientos no aparecen. VentaDAO conserva la transacción de venta y verifica también marca, nombre y presentación actuales antes de descontar stock.

## 5. Pruebas y documentación

- `probar-dominio.bat`: dominio y utilidades (39 controles superados en este entorno).
- `probar-permisos.bat`: autorización (35), Inicio (5), búsqueda exacta con JDBC simulado (12) y productos (31), superados en este entorno.
- `probar-vistas.bat`: carga efectiva de 19 FXML y CSS con JavaFX real; pendiente de ejecución en Windows.
- `docs/01_trazabilidad.md`: los 40 requerimientos originales y sus casos de aceptación.
- `docs/02_modelo_clases.md`: UML lógico y conceptos POO.
- `docs/03_sustentacion.md`: guion de demostración.
- `docs/04_upgrade_v1_1.md` a `06_upgrade_etapa3.md`: antecedentes históricos.
- `docs/07_consolidacion_final.md`: auditoría, decisiones y límites de esta versión.
- `docs/08_validacion_final.md`: lista de regresión antes de entrega.

## 6. Límites de verificación

Para V2.0 se ejecutaron 122 controles no gráficos con OpenJDK 21: 39 de dominio, 35 de permisos, 5 de Inicio, 12 de búsqueda de clientes con JDBC simulado y 31 de productos (dominio y JDBC simulado). Se comprobaron los 19 FXML como XML y sus referencias de controlador. No se ejecutó JavaFX 25 ni SQL Server 2025. Falta validar la migración, la interfaz gráfica, los tiempos reales de búsqueda y las transacciones sobre SQL Server. No se ha realizado una auditoría formal de seguridad ni pruebas de carga. Si se pierde conexión durante una escritura, comprobar su resultado antes de repetirla.

## 7. Inventario y ventas V2.0

- En Inventario buscar por marca, nombre y contenido; marcar Mostrar inactivos para recuperar un producto. Seleccionar una fila para editarla y pulsar Guardar. Nuevo limpia el formulario. Marca opcional; contenido y unidad deben estar ambos presentes o ambos ausentes. Sin presentación permite limpiar ambos campos. Los registros anteriores quedan sin marca ni presentación hasta editarlos.
- El tipo se fija al registrar el producto. El stock se modifica por movimientos, no mediante la edición. El UUID y el stock existente permanecen intactos. La unicidad usa marca + nombre + contenido + unidad, también para inactivos, conforme a la intercalación de la base de datos.
- En Ventas escribir dos caracteres como mínimo; búsqueda tras 300 ms sin teclear, con Enter o Buscar. Seleccionar un resultado (máximo 20) y la cantidad de envases; Agregar incorpora al carrito y limpia el buscador. Solo se muestran productos activos de venta con stock positivo. Si cambian datos, precio o stock, la venta se rechaza y se debe volver a buscar el producto. Cliente sigue siendo opcional.
- Ver `docs/10_inventario_ventas_v2_0.md` para alcance, decisiones y pruebas manuales.

- `docs/09_busqueda_clientes_v1_1_1.md`: cambios y validaciones de búsqueda por DNI/CE.

## Revisión de calidad del código (V2.0)

La revisión conserva la versión y el esquema SQL. Véase `docs/11_revision_codigo_v2_0.md`. Se incluyen comentarios y Javadoc, mensajes de validación por campo, tratamiento del documento duplicado y columnas explícitas en dos INSERT. Antes de ejecutar, restaure su configuración JDBC privada (preferiblemente `config.properties` en la raíz); no se incluyen credenciales personales ni compilados.
