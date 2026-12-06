import model.*;
import model.enums.*;
import java.time.*;
import java.math.BigDecimal;
import java.util.*;
public class PruebaDominio {
    static int total;
    static void comprobar(boolean condicion,String nombre){if(!condicion)throw new AssertionError(nombre);total++;System.out.println("OK: "+nombre);}
    static void invalido(Runnable r,String nombre){try{r.run();throw new AssertionError(nombre);}catch(IllegalArgumentException e){total++;System.out.println("OK: "+nombre);}}
    static void mensaje(Runnable r, String prefijo) {
        try { r.run(); throw new AssertionError(prefijo); }
        catch (IllegalArgumentException e) {
            comprobar(e.getMessage().startsWith(prefijo) && e.getCause()!=null, "Mensaje de validación: " + prefijo);
        }
    }
    public static void main(String[] args){
        var c=new Cliente("C1",TipoDocumento.DNI,"12345678","Ana","Pérez","Díaz","987654321",true,0,LocalDate.now());
        var c2=new Cliente("C2",TipoDocumento.DNI,"12345679","Luis","Pérez","Díaz","987654321",true,0,LocalDate.now());
        comprobar(c.getCelular().equals(c2.getCelular()),"Celular compartido");
        invalido(()->new Cliente("X",TipoDocumento.DNI,"123","Ana","Pérez","Díaz","987654321",true,0,LocalDate.now()),"DNI inválido");
        var b=new Barbero("B1",TipoDocumento.DNI,"87654321","Juan","Rojas","Díaz","999999999",true,LocalTime.of(9,0),LocalTime.of(21,0));
        comprobar(b.admiteHorario(LocalTime.of(20,30),30),"Fin exacto del horario");comprobar(!b.admiteHorario(LocalTime.of(20,31),30),"Exceso de horario");
        var cat=new CategoriaServicio("CAT1","Corte");var s=new ServicioIndividual("S1","Corte",new BigDecimal("15.50"),30,true,cat);var s2=new ServicioIndividual("S2","Barba",new BigDecimal("10.00"),15,true,cat);var combo=new Combo("CO1","Paquete",new BigDecimal("20"),45,true,List.of(s,s2));
        comprobar(combo.getPrecio().compareTo(new BigDecimal("20"))==0,"Precio propio del combo");invalido(()->new Combo("X","Duplicado",BigDecimal.TEN,30,true,List.of(s,s)),"Combo sin duplicados");
        var d=new DetalleCita(s);var f=LocalDate.now().plusDays(1);var cita=new Cita("A",c,b,f,LocalTime.of(10,0),List.of(d));var otra=new Cita("B",c,b,f,LocalTime.of(10,15),List.of(d));var contigua=new Cita("C",c,b,f,LocalTime.of(10,30),List.of(d));
        comprobar(cita.seCruzaCon(otra),"Cruce de citas");comprobar(!cita.seCruzaCon(contigua),"Citas consecutivas");otra.cancelar("Prueba");comprobar(!cita.seCruzaCon(otra),"Cancelada no bloquea");
        comprobar(cita.calcularTotal().equals(new BigDecimal("15.50")),"Total exacto");comprobar(cita.calcularHoraFin().equals(LocalTime.of(10,30)),"Duración");
        var a=new Atencion("AT1",c.getCodigo(),b.getCodigo(),null,f,List.of(new DetalleAtencion(s),new DetalleAtencion(s2)));
        comprobar(a.calcularTotal().equals(new BigDecimal("25.50")),"Total de atención");
        invalido(()->new Atencion("AT2",c.getCodigo(),b.getCodigo(),null,f,List.of()),"Atención sin servicios");
        var historico=new DetalleAtencion(s,new BigDecimal("12.00"),20);
        comprobar(historico.precio().equals(new BigDecimal("12.00"))&&historico.duracionMin()==20,"Detalle histórico");
        c.desactivar();comprobar(!c.isActivo(),"Desactivación lógica");
        var prod=new Producto("P1","Gel",TipoProducto.VENTA,new BigDecimal("12.50"),3,3,true);
        comprobar(prod.estaEnMinimo(),"Alerta stock mínimo");
        invalido(()->new Producto("P2","Gel",TipoProducto.VENTA,BigDecimal.ZERO,1,0,true),"Precio venta positivo");
        var dv=new DetalleVenta(prod,2);comprobar(dv.subtotal().equals(new BigDecimal("25.00")),"Subtotal venta");
        invalido(()->new DetalleVenta(prod,0),"Cantidad positiva");
        var insumo=new Producto("P3","Talco",TipoProducto.INSUMO,BigDecimal.ZERO,5,1,true);
        invalido(()->new DetalleVenta(insumo,1),"Insumo no vendible");
        comprobar(new Venta("V1",null,MetodoPago.YAPE,List.of(dv)).total().equals(new BigDecimal("25.00")),"Total venta");
        invalido(()->new Venta("V2",null,MetodoPago.YAPE,List.of(dv,dv)),"Venta sin duplicados");
        var l=new Liquidacion("L1","B1",f,new BigDecimal("50"),new BigDecimal("25.51"),2);
        comprobar(l.montoBarbero().equals(new BigDecimal("12.76"))&&l.montoDueno().equals(new BigDecimal("12.75")),"Reparto exacto con redondeo");
        invalido(()->new Liquidacion("L2","B1",f,BigDecimal.valueOf(100),BigDecimal.TEN,1),"Porcentaje inválido");
        String hash=util.ClaveUtil.hash("PruebaClave123");comprobar(util.ClaveUtil.verificar("PruebaClave123",hash)&&!util.ClaveUtil.verificar("otra",hash),"Contraseña hash y verificación");
        comprobar(!hash.equals(util.ClaveUtil.hash("PruebaClave123")),"Sal aleatoria");
        invalido(()->util.ClaveUtil.hash("123"),"Clave mínima");
        var regla=new DescuentoFidelidad(5,new BigDecimal("10"),true);
        comprobar(!regla.esAplicable(4,0)&&regla.esAplicable(5,0),"Umbral de fidelidad");
        comprobar(!regla.esAplicable(6,5)&&regla.esAplicable(10,5),"Canje no repetido");
        comprobar(!new DescuentoFidelidad(5,BigDecimal.TEN,false).esAplicable(10,0),"Fidelidad desactivada");
        comprobar(regla.calcularMonto(new BigDecimal("15.55")).equals(new BigDecimal("1.56")),"Redondeo del descuento");
        comprobar(new DescuentoFidelidad(1,new BigDecimal("100"),true).calcularMonto(new BigDecimal("15.55")).equals(new BigDecimal("15.55")),"Descuento completo");
        invalido(()->new DescuentoFidelidad(0,BigDecimal.TEN,true),"Umbral inválido");
        invalido(()->new DescuentoFidelidad(1,new BigDecimal("101"),true),"Descuento inválido");
        var caja=new CierreCaja(f,true,List.of(new CierreCaja.Linea("SERVICIOS",MetodoPago.YAPE,new BigDecimal("13.50")),new CierreCaja.Linea("PRODUCTOS",MetodoPago.EFECTIVO,new BigDecimal("5.00"))));
        comprobar(caja.total().equals(new BigDecimal("18.50"))&&caja.totalTipo("SERVICIOS").equals(new BigDecimal("13.50")),"Cierre separado por concepto");
        comprobar(new Reporte.Ingreso("2026-12",new BigDecimal("13.50"),new BigDecimal("5.00")).total().equals(caja.total()),"Total del reporte");
        comprobar(util.CSVExporter.campo("=1+1").startsWith("\"'"),"CSV protege fórmulas");
        comprobar(util.CSVExporter.campo("A;B").equals("\"A;B\""),"CSV escapa separador");
        comprobar(util.TicketPrinter.generar("AT1","Ana","Juan",LocalDateTime.now(),"YAPE",List.of("Corte"),new BigDecimal("15.00"),new BigDecimal("1.50"),new BigDecimal("13.50")).contains("TOTAL: S/ 13.50"),"Ticket con descuento");
        // Pruebas del modelo en memoria; no sustituyen las transacciones de persistencia.
        comprobar(c2.getVisitas()==0 && !c2.esFrecuente(1),"Cliente sin visitas");
        c2.registrarVisita();
        comprobar(c2.getVisitas()==1 && c2.esFrecuente(1) && !c2.esFrecuente(0),"Registro y umbral de visitas en memoria");
        cita.marcarAtendida();
        comprobar(cita.getEstado()==EstadoCita.ATENDIDA,"Transición a atendida");
        contigua.marcarInasistencia();
        comprobar(contigua.getEstado()==EstadoCita.INASISTENCIA,"Transición a inasistencia");
        try { cita.cancelar("No procede"); throw new AssertionError("Cita atendida no cancelable"); }
        catch (IllegalStateException e) { comprobar(true,"Cita atendida no cancelable"); }
        comprobar(util.ValidadorUtil.leerEntero("5", "Stock")==5,"Conversión entera");
        comprobar(util.ValidadorUtil.leerDecimal("12.50", "Precio").equals(new BigDecimal("12.50")),"Conversión decimal");
        comprobar(util.ValidadorUtil.leerHora("09:30", "Horario").equals(LocalTime.of(9,30)),"Conversión de hora");
        comprobar(util.ValidadorUtil.leerFechaHora("2026-12-05T09:30").equals(LocalDateTime.of(2026,12,5,9,30)),"Conversión de fecha y hora");
        mensaje(()->util.ValidadorUtil.leerEntero("1.5", "Stock"),"Stock:");
        mensaje(()->util.ValidadorUtil.leerDecimal("abc", "Precio"),"Precio:");
        mensaje(()->util.ValidadorUtil.leerHora("25:00", "Horario"),"Horario:");
        mensaje(()->util.ValidadorUtil.leerFechaHora("2026-02-30T09:00"),"Ingrese una fecha y hora");
        System.out.println("TOTAL: "+total+" pruebas correctas");
    }
}
