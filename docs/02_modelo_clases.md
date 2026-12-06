# Modelo de clases del dominio — versión 2.0

Diagrama lógico actualizado según las clases Java. Las asociaciones marcadas por identificador se resuelven en DAO y SQL Server; no son referencias de objeto Java. Se omiten getters y constructores para facilitar la sustentación. Los detalles de pago y liquidación de Atención se guardan en la base de datos, no en el objeto de registro inicial.

```mermaid
classDiagram
class Persona {
 <<abstract>>
 -String codigo
 -TipoDocumento tipoDocumento
 -String numeroDocumento
 -String nombres
 -String apellidoPaterno
 -String apellidoMaterno
 -String celular
 -boolean activo
 +obtenerNombreCompleto() String
 +desactivar()
}
class Cliente {
 -int visitas
 -LocalDate fechaRegistro
 +registrarVisita()
 +esFrecuente(int) boolean
}
class Barbero {
 -LocalTime horaInicio
 -LocalTime horaFin
 +admiteHorario(LocalTime,int) boolean
}
Persona <|-- Cliente
Persona <|-- Barbero
class ItemServicio {
 <<abstract>>
 -String codigo
 -String nombre
 -BigDecimal precio
 -int duracionMin
 -boolean activo
 +getPrecio() BigDecimal
 +getDuracion() int
 +desactivar()
}
ItemServicio <|-- ServicioIndividual
ItemServicio <|-- Combo
ServicioIndividual --> CategoriaServicio
Combo "0..*" o-- "2..*" ServicioIndividual
class Cita {
 -LocalDate fecha
 -LocalTime horaInicio
 -EstadoCita estado
 +calcularTotal() BigDecimal
 +calcularDuracionTotal() int
 +calcularHoraFin() LocalTime
 +reprogramar(LocalDate,LocalTime)
 +cancelar(String)
}
Cita --> Cliente
Cita --> Barbero
Cita "1" *-- "1..*" DetalleCita
DetalleCita --> ItemServicio
class Atencion {
 -String cliente
 -String barbero
 -String cita
 -LocalDate fecha
 +calcularTotal() BigDecimal
 +calcularDuracionTotal() int
}
Atencion "1" *-- "1..*" DetalleAtencion
DetalleAtencion --> ItemServicio
Atencion ..> Cliente : ID
Atencion ..> Barbero : ID
Atencion ..> Cita : ID opcional
class DescuentoFidelidad {
 +esAplicable(int,int) boolean
 +calcularMonto(BigDecimal) BigDecimal
}
class Producto {
 -String codigo
 -String nombre
 -String marca
 -BigDecimal contenido
 -UnidadMedida unidadMedida
 -TipoProducto tipo
 -BigDecimal precio
 -int stock
 -int stockMinimo
 -boolean activo
 +presentacion() String
 +descripcion() String
 +estaEnMinimo() boolean
}
class UnidadMedida {
 <<enumeration>>
 GRAMO
 KILOGRAMO
 MILILITRO
 LITRO
 UNIDAD
}
Producto --> UnidadMedida : opcional
class Venta {
 +total() BigDecimal
}
Venta "1" *-- "1..*" DetalleVenta
DetalleVenta --> Producto
Venta ..> Cliente : ID opcional
class Liquidacion {
 +montoBarbero() BigDecimal
 +montoDueno() BigDecimal
}
Liquidacion ..> Barbero : ID
class Usuario
Usuario ..> Barbero : ID opcional
class CierreCaja {
 -LocalDate fecha
 -boolean cerrada
 -List~Linea~ lineas
 +total() BigDecimal
 +totalTipo(String) BigDecimal
}
class Linea {
 -String tipo
 -MetodoPago metodo
 -BigDecimal total
}
CierreCaja "1" *-- "0..*" Linea
class Reporte
class Ingreso {
 +total() BigDecimal
}
class Servicio
Reporte ..> Ingreso : tipo anidado
Reporte ..> Servicio : tipo anidado
class ResumenInicio {
 +ingresos() BigDecimal
}
class ProximaCita
ResumenInicio "1" *-- "0..*" ProximaCita
```

## POO y arquitectura
- Abstracción: Persona e ItemServicio son abstractas.
- Herencia: Cliente y Barbero; ServicioIndividual y Combo.
- Polimorfismo: listas de ItemServicio contienen ambas especializaciones, tratadas por el tipo base.
- Encapsulamiento: campos privados, constructores con validación, listas copiadas; records para valores y resultados.
- Composición: Cita, Atencion y Venta poseen sus detalles. Agregación: Combo referencia servicios individuales reutilizables.
- Capas: JavaFX → controller → service → DAO → JDBC → SQL Server. El modelo es transversal. 19 FXML (pantallas y selección compartida), CSS central y controladores asociados. FormularioPersona, columnas y diálogos reutilizables permanecen en Java.
- Se retiró GenericDAO porque ningún DAO lo implementaba. Se utilizan interfaces estándar List, Function, Callable y Runnable, además de la interfaz funcional TablaUtil.Tarea para operaciones que pueden lanzar excepciones.

## Flujo de ejecución gráfica

```mermaid
flowchart LR
 F[FXML y CSS] --> C[Controller]
 C --> T[Task y ExecutorService]
 T --> S[Service]
 S --> D[DAO]
 D --> B[(SQL Server)]
 T --> R[Resultado en hilo JavaFX]
 R --> F
```

`CargaVista` administra las consultas cancelables por navegación y `OperacionVista` serializa operaciones explícitas. `SessionManager` conserva la sesión en memoria; los servicios aplican la autorización. El modelo UML es lógico y no sustituye el esquema relacional ni representa todas las clases auxiliares.
