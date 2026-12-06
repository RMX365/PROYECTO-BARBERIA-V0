# V1.1 Final — auditoría y consolidación

Base: V1.1 Etapa 3. El usuario reportó 18/18 pruebas manuales superadas. Este documento distingue ese resultado de la regresión de la nueva compilación.

## Cambios técnicos

- Se migraron Login, Servicios, Citas, Atenciones, Ventas, Liquidaciones y agenda personal a FXML independientes. Se agregó `seleccion_atencion.fxml` para el componente compartido por Citas y Atenciones. Total: 17 archivos FXML. Los controladores se declaran en FXML y la carga reutilizable se centraliza en `VistaFXML`; el dashboard se inicializa después de instalar la escena. FormularioPersona, las columnas de tablas y los diálogos dinámicos se conservan en código Java.
- Autenticación, alta inicial, gestión de usuarios y fidelización, búsqueda/historial, CRUD de servicios, agenda y cambios de estado, atenciones/pagos/tickets, ventas y liquidaciones pasan por tareas en segundo plano. Los parámetros de controles se capturan antes de iniciar la tarea. Los controladores no ejecutan SQL directo. Los diálogos de confirmación y el acceso a controles JavaFX permanecen en el hilo gráfico. La exportación local de archivos TXT/CSV sigue siendo síncrona, por tratarse de archivos pequeños en el equipo.
- Se mantiene un ejecutor de consultas por dashboard, cancelación y descarte por revisión/sesión; se ofrece Reintentar ante fallo de carga. Se conserva un único ejecutor de operaciones explícitas, con bloqueo de controles para evitar doble clic y cierre durante escritura. Se diferencia éxito de escritura seguido de fallo de actualización de una operación no confirmada. Se liberan recursos al cerrar sesión o la aplicación. No se promete cancelación inmediata del controlador JDBC ni latencia medida.
- Eliminados los métodos de recarga síncronos sin referencias y los auxiliares de construcción de paneles sin uso. Estilos CSS comunes y tooltips con texto completo de celdas. Se mantiene un diseño sobrio y no se cambian dependencias.

## Revisión de seguridad e integridad

- Se amplió la prueba de permisos de los servicios. SessionManager rechaza iniciar una sesión con una cuenta inactiva y utiliza una referencia local para leer el rol. CitaService fuerza el identificador del barbero de la sesión. Los controles de cuenta, hash PBKDF2, unicidad de usuario, última cuenta administrativa y cuenta activa por barbero siguen en el DAO/SQL previamente validado.
- Se inspeccionaron los scripts 01–06 y los DAO de cita, atención, venta, liquidación, caja y usuarios. Se mantienen las consultas parametrizadas y las transacciones existentes, claves foráneas, checks e índices. No se realizaron cambios en los scripts ni en los DAO financieros. No se requiere migración nueva. La instalación de cero incluye el índice 06; el 05 es opcional, sin mediciones de rendimiento.
- Límites: conexión JDBC con usuario compartido de aplicación, permisos a nivel de servicio (no identidades SQL por cada operador), revocación de acceso en otros procesos solo al volver a autenticarse; no se implementa auditoría de actividad ni recuperación de claves antiguas. No se ha realizado pentest ni pruebas de concurrencia reales. El ejemplo local usa trustServerCertificate=true; para conexiones no locales configurar certificados verificables y revisar el acceso a la red. No incluir credenciales ni datos reales en entregables.
- Los importes, descuentos, stock, liquidaciones y cierres mantienen su semántica de la Etapa 3. Si el servidor pierde conexión durante un commit, la aplicación no puede garantizar el resultado solo por el mensaje: revisar el registro antes de reintentar.

## Pruebas ejecutadas en el entorno de trabajo

| Verificación | Resultado |
|---|---|
| PruebaDominio | 39/39 |
| PruebaPermisos | 33/33 (15 adicionales) |
| PruebaInicio | 5/5 |
| Total controles no gráficos | 77/77 |
| Código Java (fuentes y pruebas) | Compilación con JDK 21 y firmas JavaFX de verificación |
| Ant clean jar | BUILD SUCCESSFUL con JavaFX de verificación y source/target 21 sobreescritos temporalmente |
| FXML | 17 XML bien formados; 151 referencias de campos y eventos comprobadas contra clases compiladas |
| JavaFX real 25 y SQL Server 2025 | Pendiente en Windows |

Los archivos compilados de verificación no se distribuyen. El proyecto conserva `javac.source=25` y `javac.target=25`. Se incluye `PruebaVistas` para cargar realmente las 17 vistas y CSS con el SDK instalado, sin consultas SQL. Ejecutar `probar-vistas.bat` en Windows con JDK 25; su resultado no se declara aprobado todavía.

## Decisión de cierre

No se agregan requerimientos funcionales. Conservar el respaldo de la Etapa 3 hasta completar `08_validacion_final.md`, incluyendo el entorno de instalación nueva si se necesita demostrar portabilidad. Si falla una prueba, corregir solo el defecto y repetir los casos afectados. Una vez validada, congelar las funcionalidades y actualizar el informe y las historias de usuario con la versión efectivamente entregada. El trabajo académico de prácticas de campo, responsabilidad social, repositorio y sustentación requiere sus evidencias propias.
