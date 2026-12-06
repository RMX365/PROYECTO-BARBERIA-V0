# Guion técnico para sustentación — V1.1 Final

1. Problema: gestión de clientes, citas, servicios, inventario y caja de una barbería.
2. Arquitectura por capas: explicar Inicio y el flujo FXML → controller → Task → service → DAO → SQL Server; los resultados vuelven al hilo gráfico.
3. POO: mostrar Persona, Cliente, Barbero, ItemServicio, ServicioIndividual y Combo; distinguir composición y agregación.
4. Demostración: registrar cliente y barbero; crear categoría y servicio; agendar cita; rechazar cruce; atender; cobrar; revisar historial.
5. Inventario: registrar entrada, vender producto y comprobar stock; liquidar al barbero excluyendo productos.
6. Reportes: consultar ingresos, exportar CSV y generar ticket. Cerrar caja únicamente al final, usando una base de demostración.
7. Mostrar Usuarios (restablecer contraseña sin crear cuenta duplicada, desactivar/reactivar) y Mi agenda como barbero. Integridad: PreparedStatement, claves foráneas, transacciones, BigDecimal, hash de contraseña, control de roles.
8. Evidencias: repositorio Git, prácticas de campo, 40 requerimientos, historias de usuario, criterios de aceptación y responsabilidad social. Estos documentos académicos externos no se generan ni se dan por completados aquí.

## Límites conocidos
Aplicación de escritorio local con un login JDBC compartido; las autorizaciones de aplicación no sustituyen permisos individuales de SQL Server. El barbero tiene acceso de lectura a su agenda. Los tickets son internos TXT. El consumo de insumos es manual. No hay reapertura de caja ni liquidación. El historial conserva precios y duraciones; los nombres se consultan del catálogo actual. No se realizaron pruebas de carga ni integración SQL en este entorno.
