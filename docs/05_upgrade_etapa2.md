# V1.1 — Etapa 2 (actualización incremental)

Base: V1.1 etapa 1, 15/15 validaciones comunicadas por el usuario. Esta actualización no requiere migración SQL. No se modifica el esquema ni se eliminan datos.

## Instalación
1. Respaldar la etapa 1 y BarberiaDB. Extraer en una carpeta nueva.
2. Copiar config.properties local y conservar la configuración de JavaFX/JDK 25 que ya funciona.
3. Abrir con NetBeans, Clean and Build, F6. Usar cuentas existentes. No ejecutar nuevamente 01–06 sobre la base instalada.

## Cambios
- Navegación: las vistas se construyen una vez por sesión. CargaVista ejecuta las consultas de entrada a los 12 módulos y agenda del barbero en un executor de dos hilos, mediante Task. Los valores de filtros se capturan en FX y los resultados se aplican en FX. Se cancela la tarea anterior y se descartan resultados de revisiones/sesiones anteriores. Se muestra un indicador y se bloquea la vista hasta tener datos. Si falla la consulta, seleccionar nuevamente el módulo para reintentar. Al salir se cierra el executor. La cancelación JDBC puede no ser inmediata; no se promete latencia cero.
- Reactivar cliente: seleccionar Mostrar inactivos, elegir uno y confirmar Reactivar. Solo se actualiza persona.activo. Conserva visitas, código, historial y fidelización. Permisos de administrador en servicio.
- Historial: botón Ver historial desde Clientes, incluso si está inactivo.
- Cambiar barbero: solo atención pendiente, barbero nuevo activo, transacción y comprobación del estado. La cita original conserva su asignación; la atención refleja a quien realizó el servicio. Pago comprueba el barbero bloqueado antes de finalizar.
- Desactivar servicio: lista combos activos afectados y solicita confirmación. Comprueba nuevamente el conjunto dentro de una transacción y desactiva sin borrar historial. Cancelar no modifica nada.
- Campos de documento/celular aceptan números y límites de longitud; las validaciones de dominio se mantienen. Tablas creadas con TablaUtil aprovechan el ancho disponible.
- Vistas FXML independientes de Clientes y Fidelización añadidas a Dashboard y Usuarios. Los demás módulos mantienen sus vistas Java por estabilidad. Consultas de actualización manual, acciones de escritura, algunos eventos de filtros y diálogos permanecen síncronos. Pendiente migración FXML restante y extensión de tareas asíncronas tras validar esta versión.

## Pruebas manuales (base de prueba)
1. Inicio de sesión administrador y navegar por 12 módulos. Cambiar de módulo rápidamente mientras carga, comprobar que no se mezclan datos, que el menú responde y que el indicador desaparece. Comparar tiempo de respuesta con etapa 1 (no se ha medido aquí).
2. Cerrar sesión durante una carga y entrar como barbero: solo su agenda; no deben aparecer resultados del administrador.
3. Desactivar un cliente con visitas, marcar Mostrar inactivos, seleccionar y reactivar; comprobar código, visitas e historial intactos al reiniciar. Ver historial desde Clientes antes y después.
4. Intentar cambiar barbero de atención pendiente a otro activo; comprobar la atención y liquidación posterior al pago. Intentar cambiar una atención pagada y comprobar rechazo. Cita original intacta.
5. Crear combo de dos servicios de prueba, desactivar uno, comprobar lista de combos afectados; cancelar y verificar que siguen activos. Repetir y confirmar: servicio y combos afectados inactivos, historial intacto.
6. Verificar documento y celular con letras y longitudes inválidas, formularios y columnas. Revisar configuración de fidelización.
7. Repetir pruebas de usuarios, citas, pagos, ventas, inventario, liquidaciones, cierres y reportes. Probar cierre al final en una base de pruebas.

## Verificación realizada
39 pruebas dominio/utilidades y 18 de autorización superadas con JDK 21, sin SQL Server. Se realizó también una comprobación estática de tipos de las clases gráficas usando copias temporales de firmas de las bibliotecas JavaFX del ZIP inicial adaptadas exclusivamente para que javac 21 las pudiera leer; dichas copias no se distribuyen ni se ejecutan. No equivale a compilación real con JavaFX 25/JDK 25 ni a una prueba de ejecución FXML. Se comprobó que los FXML son XML bien formado. No se midió rendimiento ni se ejecutaron consultas en SQL Server real.
