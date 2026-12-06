# V1.1.1 — Búsqueda de clientes por documento

Actualización puntual de V1.1 Final. No cambia el modelo, las reglas financieras, el UUID interno ni el esquema SQL. No se agregan dependencias.

## Cambios
- `SelectorCliente.java` y `selector_cliente.fxml`: componente compartido por Citas, Atenciones e historial y Ventas. DNI (8 dígitos) y CE (9–12); Buscar o Enter; nombre completo y estado; Limpiar cliente. Editar el documento o el tipo invalida inmediatamente la selección previa. Las búsquedas usan `OperacionVista` para ejecutar JDBC fuera del hilo gráfico. Al refrescar un módulo se verifica la selección previa y su UUID, sin descargar la cartera de clientes.
- `ClienteDAO.buscarPorDocumento` / `ClienteService.buscarPorDocumento`: coincidencia exacta parametrizada y autorización administrativa; se convierte el parámetro al tipo varchar de la columna para no convertir la columna indexada. Se devuelve un Optional con el cliente encontrado. Se conserva la búsqueda general por nombre/documento del módulo Clientes.
- Un cliente inactivo puede consultarse para el historial; las nuevas citas, atenciones directas y ventas asociadas exigen cliente activo. En Ventas, el documento vacío significa sin cliente; un documento no verificado no se acepta como venta anónima. Al filtrar historial sin cliente seleccionado, se muestra tabla vacía, no todos los clientes.
- Se mantienen las comprobaciones de cliente activo de los DAO de operaciones. No se cambian los flujos de cobro, stock ni liquidación.

## Actualización
Cerrar NetBeans y respaldar la carpeta V1.1 Final. Extraer el parche en la raíz (la carpeta que contiene build.xml) y aceptar reemplazar archivos. Alternativamente, extraer el ZIP completo en una carpeta nueva y copiar config.properties y la ruta JavaFX local. Clean and Build y F6. No ejecutar SQL.

## Validaciones
1. En Citas, buscar DNI registrado y agendar una cita; comprobar que conserva el cliente correcto.
2. Buscar un documento inexistente, inválido y un CE válido (crear cliente de prueba si es necesario); comprobar el resultado y los ceros iniciales.
3. Tras encontrar un cliente, modificar el documento sin buscar: intentar agendar. Debe rechazarse. Buscar un segundo cliente y verificar que se utiliza el segundo.
4. En Atenciones, buscar un cliente activo, registrar una atención y comprobar pago e historial; activar el filtro sin selección y verificar tabla vacía.
5. Buscar un inactivo en Atenciones: consultar historial y comprobar que no permite registrar una nueva atención. Verificar también que Citas rechaza el inactivo.
6. En Ventas, registrar con cliente activo; buscar un inactivo o escribir documento no encontrado y comprobar rechazo. Limpiar cliente y registrar sin cliente.
7. Cambiar de módulo, desactivar o corregir documento de un cliente seleccionado desde Clientes y regresar; verificar que no se utiliza la selección obsoleta. Probar Enter y Limpiar en los tres módulos.
8. Ejecutar `probar-vistas.bat` (18 FXML) y `probar-permisos.bat`. Repetir pruebas de regresión pendientes de V1.1 Final.

## Evidencias de esta actualización
Con OpenJDK 21: 39 pruebas de dominio/utilidades, 35 permisos, 5 Inicio y 12 búsqueda con JDBC simulado: 91/91. XML de 18 FXML verificado. No se ha compilado ni ejecutado la interfaz con JavaFX 25, ni se ha ejecutado la consulta contra SQL Server 2025 real. No se ha medido el rendimiento con volúmenes grandes de clientes.
