# V2.0 — Inventario y ventas

Base: V1.1.1 validada por el usuario. Se conservan 40 requerimientos, la autenticación, las reglas financieras y la búsqueda de clientes. No se añaden dependencias.

## Migración

Cerrar la aplicación y respaldar BarberiaDB y el proyecto. Ejecutar únicamente `sql/07_productos_presentacion.sql` en SSMS como administrador. Se agregan marca (vacía por defecto), contenido decimal(12,3) y unidad_medida (ambos NULL para los productos existentes). Se agrega una restricción CHECK de presentación y un índice UNIQUE compuesto, y se retira la restricción UNIQUE antigua de nombre. No hay DELETE, TRUNCATE ni recreación de tablas. La transacción revierte cambios si falla. Puede repetirse en el esquema estándar; no está diseñada para reconciliar esquemas alterados manualmente. Revisar Mensajes. La versión anterior no es compatible para altas de producto tras migrar: para revertir, restaurar el respaldo anterior completo.

## Decisiones

- UUID interno conservado. Marca como atributo; sin catálogo de marcas ni códigos de barras.
- Contenido por envase; stock en unidades enteras. Unidades: g, kg, ml, l, ud. Sin conversiones; 1 l y 1000 ml se consideran presentaciones distintas. Sin marca/presentación es válido para productos genéricos o registros antiguos. No se inventan datos.
- Identidad única por marca, nombre, contenido y unidad (incluidos inactivos; según intercalación del esquema SQL). Los valores NULL de presentación se incluyen en la unicidad. Si existe un registro equivalente inactivo, reactivarlo en lugar de duplicarlo.
- Edición de nombre, marca, presentación, precio y mínimo; tipo fijo para preservar la distinción venta/insumo, stock solo por movimientos. La edición corrige los datos de un mismo producto: si es otra presentación física, crear otro producto y no reutilizar el UUID.
- Los importes históricos de ventas permanecen en detalle_venta.precio_unitario y venta.total. No existía una instantánea histórica de nombre/marca; la referencia sigue apuntando al producto original y su descripción actual. No se modifican registros históricos.
- Buscador de ventas: mínimo dos caracteres, máximo 100, espera 300 ms, búsqueda parcial por cada palabra, insensible a mayúsculas y acentos, LIKE parametrizado con escape de comodines; máximo 20 filas, orden estable. No carga todo el catálogo de ventas. Inventario tiene filtro por los mismos campos y muestra todo si se deja vacío; no se añadió paginación. LIKE con comodín inicial puede requerir escaneo; no se promete mejora medida del motor.
- Las consultas se cancelan al modificar la búsqueda o abandonar la vista; los resultados antiguos se descartan mediante revisión y sesión. Al guardar venta se verifica stock, estado, tipo, precio y datos de presentación contra la BD en la misma transacción. Si una línea falla, revierte la venta completa.

## Pruebas manuales en una base de prueba

1. Respaldar y ejecutar script 07; comprobar que productos, stocks y ventas anteriores siguen existiendo.
2. Compilar y ejecutar V2.0; ejecutar probar-vistas.bat (19 FXML) si es posible.
3. Editar un producto antiguo completando su marca y presentación sin cambiar el stock.
4. Crear Bandido / Matte Wax / 150 ml, y otra variante de 250 ml con el mismo nombre.
5. Intentar crear una variante idéntica; debe rechazarse incluso si está inactiva.
6. Probar contenido cero/negativo, solo contenido, solo unidad, y stock negativo; deben rechazarse.
7. Registrar producto genérico sin marca ni presentación.
8. Modificar precio y mínimo sin alterar movimientos ni precios de ventas previas.
9. Desactivar, filtrar y reactivar producto; verificar stock e historial.
10. Registrar entradas y consumo de insumos; comprobar stock insuficiente y alerta de mínimo.
11. Buscar por marca, nombre, presentación combinada (Bandido 150 ml), mayúsculas y acentos.
12. Teclear rápidamente, borrar búsqueda, navegar y volver; no debe aparecer una selección antigua. Verificar 20 resultados máximo y exclusión de insumos/inactivos/sin stock.
13. Agregar dos productos de diferentes presentaciones a una venta, con cliente opcional; comprobar total y stock.
14. Cambiar precio o presentación desde Inventario con un producto en el carrito; la venta debe rechazarse hasta retirar y volver a buscar. Comprobar que no se altera stock ni caja al fallar.
15. Comprobar reportes, cierre, ingresos y permisos. Realizar cierre definitivo al final; usar una base de prueba.

Pruebas automatizadas: 91 controles anteriores + 31 de dominio y JDBC simulado para productos = 122 superados con OpenJDK 21. El simulador comprueba mapeos y parámetros, no ejecuta T-SQL real. Pendientes migración, carga real JavaFX 25 y regresión en SQL Server 2025. No se midió rendimiento.
