# V1.1 — Etapa 3

Base: Etapa 2.1 validada. No requiere migración SQL nueva. Mantener el índice 06 ya instalado.

## Cambios
- Inicio exclusivo de administrador: ingresos netos cobrados, atenciones pagadas, citas pendientes, próximas seis citas de hoy, caja, stock mínimo, barberos activos y cantidad de barberos con servicios cobrados aún no liquidados hoy. Se utiliza la fecha local del equipo, igual que la aplicación. Los datos provienen de SQL Server; no son datos simulados. Dos consultas de lectura, sin modificar registros. No constituyen una instantánea transaccional de ambas consultas.
- FXML nuevos: inicio, barberos, productos, reportes y cierre_caja. Se conservan clientes, usuarios, fidelizacion y dashboard.
- Tareas manuales asíncronas: clientes (búsqueda/alta/edición/estado), barberos (actualizar/guardar), inventario (actualizar/registrar/entrada/consumo), consultas de reportes, consulta y cierre de caja, actualización de Inicio y agenda personal del barbero. Se capturan entradas en JavaFX, se ejecuta JDBC fuera del hilo gráfico y se aplican resultados en JavaFX. Durante estas tareas explícitas se bloquea temporalmente la interacción para impedir duplicaciones y cambios de sesión; se mantiene el cursor de espera. Las consultas al navegar conservan el esquema previo cancelable.
- Ajuste de columnas en Clientes y mensajes de tabla vacía en tablas que utilizan TablaUtil.
- No se cambia la lógica de cobro, stock, descuentos ni liquidaciones. Si una escritura se completa pero la recarga falla, comprobar el registro antes de repetirla.

## Límites
- Pendiente convertir a FXML login, servicios, citas, atenciones, ventas, liquidaciones y agenda personal. Se conservan sus vistas Java actuales. Algunas consultas y escrituras (incluyendo autenticación y pagos) siguen siendo síncronas.
- No se ha ejecutado JavaFX 25 ni SQL Server 2025 aquí. Se comprobó el código con JDK 21 y firmas de JavaFX, XML bien formado y 62 controles automatizados no gráficos (39 + 18 + 5). No equivale a pruebas de integración ni a medición de rendimiento.

## Validación local
1. Copiar config.properties de Etapa 2.1, configurar JavaFX 25 como antes y ejecutar Clean and Build / F6. No ejecutar scripts anteriores.
2. Entrar como administrador: verificar Inicio con los datos de hoy y contrastar ingresos con Reportes y Caja; revisar próximas citas, stock y liquidaciones. Actualizar tras un cobro o venta.
3. Abrir los 13 módulos. Verificar Barberos, Inventario, Reportes y Cierre de caja, y dimensiones al maximizar.
4. Probar búsqueda, registro, edición, desactivación, reactivación e historial de clientes. Confirmar que se conservan visitas.
5. Probar registro de barberos, producto, entrada y consumo, incluyendo stock insuficiente. Repetir clics durante la operación; no debe duplicarse.
6. Consultar reportes diario/mensual y exportar CSV. Cambiar fecha en caja y verificar importes. Cerrar solo al final, preferiblemente en base de prueba.
7. Ingresar como barbero: solo Mi agenda; probar fecha y actualización. Revisar cierre de sesión y ventana.
8. Regresión de citas, pagos, descuentos, tickets, liquidaciones, usuarios y permisos. Probar fallo de conexión y reintentar actualizando o seleccionando nuevamente el módulo.
