# Lista de regresión — V1.1 Final

Registrar fecha, JDK/JavaFX, equipo, base de prueba y resultado de cada caso. No realizar cierres o liquidaciones definitivas sobre la base de uso real antes de terminar las demás pruebas. El estado inicial de cada caso es pendiente en esta versión.

- [ ] 01. Clean and Build y ejecución con JDK 25/JavaFX 25; `probar-vistas.bat` carga las 17 vistas.
- [ ] 02. Acceso administrador válido, clave incorrecta y cierre de sesión; en base de prueba vacía, crear primer administrador.
- [ ] 03. Navegar entre los 13 módulos rápidamente; maximizar y consultar texto completo de celdas. Verificar carga, actualización y reintento ante fallo temporal de conexión en base de prueba.
- [ ] 04. Inicio: contrastar ingresos, atenciones, agenda, estado de caja, stock y liquidaciones con módulos de origen.
- [ ] 05. Clientes: crear, editar, buscar por DNI/nombre, compartir celular, rechazar documento duplicado, desactivar, reactivar e historial intacto.
- [ ] 06. Barberos: registrar y editar datos, validar horario; usuarios: crear, renombrar, restablecer contraseña, desactivar/reactivar y rechazar cuenta activa duplicada.
- [ ] 07. Servicios: categoría dinámica, filtro, precio, duración, combo con precio propio, confirmar/cancelar desactivación de combos afectados.
- [ ] 08. Citas: agendar, verificar disponibilidad y cruce, citas contiguas, reprogramar, cancelar con motivo y registrar inasistencia; rechazar horarios fuera de jornada.
- [ ] 09. Atenciones: atender cita y registrar atención directa, cambiar barbero antes de cobrar, revisar duración y total, rechazar cambio posterior al cobro.
- [ ] 10. Pagos: efectivo, Yape y tarjeta; no duplicar pago ni visita. Intentar clic repetido durante operación y comprobar un único registro.
- [ ] 11. Fidelización: configurar, avisar y aplicar descuento cuando corresponda; probar no elegible, canje repetido, desactivación y descuento de 100% en base de prueba.
- [ ] 12. Ticket: vista previa y TXT de atención pagada; confirmar importes y método; rechazar ticket de atención pendiente.
- [ ] 13. Inventario: producto/insumo, entrada, consumo, stock mínimo y stock insuficiente.
- [ ] 14. Ventas: carrito de varios productos, retirar, venta con/sin cliente, descuento correcto de stock y no duplicación.
- [ ] 15. Reportes: ingresos diarios/mensuales y servicios solicitados; exportar CSV, contrastar con caja e Inicio.
- [ ] 16. Barbero: ingresar con su cuenta, ver solo Mi agenda, filtrar por fecha, rechazar cuenta desactivada.
- [ ] 17. Liquidar día de prueba: 50% y porcentaje alternativo, excluir ventas, rechazar duplicidad y cobro posterior de ese barbero.
- [ ] 18. Cerrar caja de prueba al final: seis importes, total, cierre duplicado y rechazo de nuevos pagos/ventas del día; reiniciar y comprobar persistencia.
- [ ] 19. Cerrar sesión y aplicación; durante escritura comprobar que se evita cierre accidental. Revisar `config.properties` fuera del repositorio.
- [ ] 20. En otro equipo o instancia vacía de prueba, seguir README de instalación de cero; validar apertura, login inicial y datos persistidos. Si no se dispone de otro equipo, registrar como no ejecutada la prueba de instalación independiente.

Consultar además `01_trazabilidad.md` para marcar los 40 requisitos individualmente y la matriz académica de 120 escenarios. Superar estos controles integrados no equivale por sí solo a ejecutar los 120 escenarios.
