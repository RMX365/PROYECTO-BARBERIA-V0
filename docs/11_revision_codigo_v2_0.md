# Revisión de calidad — V2.0 (sin cambio de versión)

- Se conservó el código fuente con el formato realizado por el autor. Se recuperaron los comentarios pertinentes de la copia comentada y se documentaron las responsabilidades de las clases, especialmente el dominio, persistencia y operaciones asíncronas.
- `ClienteDAO`: los errores de unicidad 2601/2627 se traducen a un mensaje sobre DNI/CE únicamente si, después del rollback, se confirma que otra persona tiene el documento. Se conserva la excepción original cuando no corresponde o falla la comprobación. La restricción de SQL Server sigue siendo la autoridad.
- `VentaDAO` y `LiquidacionDAO`: INSERT con columnas explícitas, en el orden de parámetros existente. Sin migración SQL.
- `ValidadorUtil` y formularios: mensajes de conversión por campo para números, horas y fecha/hora; se conservan los formatos admitidos y las validaciones del dominio.
- `TablaUtil` y `AtencionDAO`: constantes para columnas y condiciones repetidas, sin modificar la SQL resultante.
- `Persona` e `ItemServicio`: se documenta la razón de la abstracción sin métodos abstractos artificiales.
- Se conservan los métodos de dominio que aparecen en el UML; se documenta su alcance en memoria y se prueban explícitamente. Las transiciones y visitas persistentes se mantienen en SQL por atomicidad, evitando duplicar mutaciones. La regla de cruces persistentes también considera citas atendidas, a diferencia del método de dominio que compara pendientes.
- Se conserva la configuración de construcción Java/JavaFX 25 y la ruta del SDK definida por el autor. La configuración JDBC interna se sustituye por la plantilla original sin contraseña; use su configuración local privada. Se excluyen build, dist y nbproject/private.

## Comprobaciones ejecutadas

OpenJDK 21, sin SQL Server real: 52 pruebas de dominio/utilidades, 35 de permisos, 5 de Inicio, 12 de búsqueda de clientes, 31 de productos y 5 de documento duplicado (JDBC simulado): **140/140**. Comprobación estática de tipos de todo el código con copias temporales de las bibliotecas JavaFX aportadas, adaptadas únicamente para que el compilador JDK 21 lea sus firmas; estas copias no se distribuyen. No equivale a una compilación o ejecución real en JavaFX 25. Se requiere Clean and Build y una prueba manual de documento duplicado, mensajes de entrada, venta y liquidación en el equipo Windows. No se modifican FXML ni scripts SQL.
