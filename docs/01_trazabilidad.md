# Matriz de trazabilidad — 40 requerimientos

Fuente: práctica de campo semana 08. La columna evidencia identifica código inspeccionado, no una prueba de integración ejecutada en esta versión. Marcar cada caso después de probar en NetBeans y SQL Server. Las validaciones anteriores fueron reportadas por el usuario, incluida la Etapa 3 (18/18). La V1.1 Final requiere regresión independiente. Los 40 requerimientos mantienen su alcance.

| ID | Requerimiento | Evidencia en código | Caso de aceptación | V1.1 Final |
|---|---|---|---|---|
| REQ-CLI-01 | Registrar cliente | ClientesController / ClienteDAO | Crear cliente con DNI válido; rechazar DNI duplicado | Pendiente de regresión |
| REQ-CLI-02 | Editar cliente | ClientesController / ClienteDAO / PersonaDAO | Editar y volver a consultar | Pendiente de regresión |
| REQ-CLI-03 | Buscar por nombre o DNI | ClienteDAO.buscar | Buscar por cada criterio | Pendiente de regresión |
| REQ-CLI-04 | Listar clientes | ClientesController.cargar | Mostrar registros al abrir módulo | Pendiente de regresión |
| REQ-CLI-05 | Celular compartido | Persona / sql/01_base.sql | Dos DNI distintos con mismo celular | Pendiente de regresión |
| REQ-CLI-06 | Historial de servicios | ClientesController / AtencionesController / AtencionDAO.listar | Filtrar cliente activo e inactivo | Pendiente de regresión |
| REQ-CLI-07 | Visitas y aviso de fidelidad | AtencionDAO.pagar / DescuentoFidelidadDAO | Pagar una vez y alcanzar umbral | Pendiente de regresión |
| REQ-CLI-08 | Desactivar sin perder historial | ClienteDAO.desactivar | Desactivar, consultar historial, reactivar y verificar visitas | Pendiente de regresión |
| REQ-SER-01 | Registrar servicio | ServiciosController / ItemServicioDAO | Registrar nombre, categoría, precio y duración | Pendiente de regresión |
| REQ-SER-02 | Modificar precio y duración | ItemServicioDAO.guardar | Editar catálogo y comprobar detalle histórico | Pendiente de regresión |
| REQ-SER-03 | Catálogo activo | ServicioService.catalogo | Ver solo activos | Pendiente de regresión |
| REQ-SER-04 | Desactivar servicio | ItemServicioDAO.desactivarConCombos | Confirmar combos afectados; desactivar sin eliminar historial | Pendiente de regresión |
| REQ-SER-05 | Crear combo con precio propio | Combo / ItemServicioDAO | Dos servicios diferentes y precio independiente | Pendiente de regresión |
| REQ-SER-06 | Calcular precio y duración | Cita / Atencion / DetalleAtencion | Sumar dos elementos; verificar duración histórica | Pendiente de regresión |
| REQ-SER-07 | Aplicar descuento | AtencionDAO.pagar | Canjear descuento elegible | Pendiente de regresión |
| REQ-SER-08 | Categorías dinámicas y filtro | CategoriaServicioDAO / ServiciosController | Crear categoría y filtrar | Pendiente de regresión |
| REQ-CIT-01 | Agendar cita | CitaService.agendar / CitaDAO | Registrar fecha futura | Pendiente de regresión |
| REQ-CIT-02 | Evitar cruces | CitaDAO.verificarCruce | Rechazar cruce y permitir citas contiguas | Pendiente de regresión |
| REQ-CIT-03 | Horarios disponibles | AgendaService.disponibles | Consultar agenda con huecos | Pendiente de regresión |
| REQ-CIT-04 | Reprogramar | CitaDAO.reprogramar | Mover a hueco válido | Pendiente de regresión |
| REQ-CIT-05 | Cancelar con motivo | CitaDAO.cambiarEstado | Cancelar con motivo y liberar horario | Pendiente de regresión |
| REQ-CIT-06 | Atendida o inasistencia | AtencionDAO.desdeCita / CitaDAO | Probar ambos estados | Pendiente de regresión |
| REQ-CIT-07 | Agenda diaria por barbero | AgendaBarberoController / CitaService / CitaDAO.listar | Filtrar día y barbero | Pendiente de regresión |
| REQ-CIT-08 | Horario de atención | Barbero.admiteHorario / CitaDAO | Rechazar cita fuera de jornada | Pendiente de regresión |
| REQ-INV-01 | Registrar producto | ProductoDAO.crear / editar / cambiarEstado | Crear producto e insumo; marca, presentación y variantes; editar y reactivar | Pendiente de regresión |
| REQ-INV-02 | Entrada de stock | ProductoDAO.ajustar | Incrementar existencias | Pendiente de regresión |
| REQ-INV-03 | Descontar venta o consumo | VentaDAO / ProductoDAO.ajustar | Vender y consumir; rechazar stock insuficiente | Pendiente de regresión |
| REQ-INV-04 | Alerta mínimo | Producto.estaEnMinimo | Llegar al mínimo | Pendiente de regresión |
| REQ-CAJ-01 | Pago de atención | AtencionDAO.pagar | Probar los tres métodos y pago duplicado | Pendiente de regresión |
| REQ-CAJ-02 | Venta de producto | ProductoService.buscarParaVenta / VentaDAO.guardar | Buscar por marca, nombre y contenido; vender varios productos | Pendiente de regresión |
| REQ-CAJ-03 | Ticket de atención | AtencionDAO.ticket / TicketPrinter | Guardar TXT con total correcto | Pendiente de regresión |
| REQ-CAJ-04 | Cierre diario por método y concepto | CierreCajaDAO | Comparar seis totales y rechazar doble cierre | Pendiente de regresión |
| REQ-BAR-01 | Registrar barbero | BarberosController / BarberoDAO | Registrar horario válido | Pendiente de regresión |
| REQ-BAR-02 | Modificar barbero | BarberoDAO.guardar | Editar datos y horario | Pendiente de regresión |
| REQ-BAR-03 | Barbero de cada atención | AtencionDAO | Registrar y consultar responsable | Pendiente de regresión |
| REQ-BAR-04 | Liquidación diaria | LiquidacionDAO / Liquidacion | Reparto 50% y otro porcentaje; excluir ventas | Pendiente de regresión |
| REQ-BAR-05 | Login y roles | AuthService / SessionManager | Admin y barbero; verificar restricciones, restablecer clave, desactivar/reactivar | Pendiente de regresión |
| REQ-BAR-06 | Ingresos diarios y mensuales | ReporteDAO.ingresos | Comparar ambos agrupamientos | Pendiente de regresión |
| REQ-BAR-07 | Servicios solicitados | ReporteDAO.servicios | Comparar cantidades pagadas | Pendiente de regresión |
| REQ-BAR-08 | Exportar CSV | ReportesController / CSVExporter | Abrir CSV con tildes y totales | Pendiente de regresión |
