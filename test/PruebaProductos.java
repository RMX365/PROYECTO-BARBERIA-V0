import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import model.*;
import model.enums.*;
import service.ProductoService;
import util.SessionManager;

/** Controles de dominio y contrato JDBC; no requieren SQL Server. */
public class PruebaProductos {
    private static int total,consultas,escrituras,commits,rollbacks;
    private static String sql;
    private static final Map<Integer,Object> parametros=new HashMap<>();
    private static final List<String> sentencias=new ArrayList<>();
    private static boolean duplicado;
    private static final String URL="jdbc:prueba-producto:local";
    @FunctionalInterface interface Accion {void ejecutar()throws Exception;}
    private static void comprobar(boolean ok,String caso){if(!ok)throw new AssertionError(caso);total++;System.out.println("OK: "+caso);}
    private static void invalido(Accion a,String caso)throws Exception{try{a.ejecutar();}catch(IllegalArgumentException e){comprobar(true,caso);return;}throw new AssertionError(caso);}
    private static void prohibido(Accion a,String caso)throws Exception{try{a.ejecutar();}catch(SecurityException e){comprobar(true,caso);return;}throw new AssertionError(caso);}
    private static Producto producto(String marca,BigDecimal contenido,UnidadMedida unidad){return new Producto("P1","Matte Wax",TipoProducto.VENTA,new BigDecimal("30.00"),8,2,true,marca,contenido,unidad);}
    private static Producto muestra(){return producto("Bandido",new BigDecimal("150"),UnidadMedida.MILILITRO);}
    @SuppressWarnings("unchecked") private static <T> T proxy(Class<T> t,java.lang.reflect.InvocationHandler h){return (T)Proxy.newProxyInstance(t.getClassLoader(),new Class<?>[]{t},h);}
    private static ResultSet filas(){boolean[] leido={false};return proxy(ResultSet.class,(o,m,a)->switch(m.getName()){
        case "next" -> {boolean b=!leido[0];leido[0]=true;yield b;}
        case "getString" -> switch((String)a[0]){case "codigo"->"P1";case "nombre"->"Matte Wax";case "marca"->"Bandido";case "unidad_medida"->"MILILITRO";case "tipo"->"VENTA";default->throw new AssertionError(a[0]);};
        case "getInt" -> "stock".equals(a[0])?8:2;
        case "getBigDecimal" -> new BigDecimal("contenido".equals(a[0])?"150.000":"30.00");
        case "getBoolean" -> true;
        case "close" -> null;
        default -> throw new AssertionError(m.getName());
    });}
    private static Connection conexion(){return proxy(Connection.class,(o,m,a)->switch(m.getName()){
        case "prepareStatement" -> {sql=(String)a[0];sentencias.add(sql);parametros.clear();yield proxy(PreparedStatement.class,(p,met,args)->switch(met.getName()){
            case "setString","setNString","setInt","setBigDecimal","setBoolean" -> {parametros.put((Integer)args[0],args[1]);yield null;}
            case "setNull" -> {parametros.put((Integer)args[0],null);yield null;}
            case "setQueryTimeout","close" -> null;
            case "executeQuery" -> {consultas++;yield filas();}
            case "executeUpdate" -> {if(duplicado)throw new SQLException("Duplicado","23000",2627);escrituras++;yield 1;}
            default -> throw new AssertionError(met.getName());
        });}
        case "commit" -> {commits++;yield null;}
        case "rollback" -> {rollbacks++;yield null;}
        case "setAutoCommit","close" -> null;
        default -> throw new AssertionError(m.getName());
    });}
    public static void main(String[] args)throws Exception{
        Producto p=muestra();
        comprobar(p.presentacion().equals("150 ml")&&p.stock()==8,"Contenido separado del stock");
        comprobar(p.descripcion().equals("Bandido · Matte Wax · 150 ml"),"Identidad visible completa");
        comprobar(producto(" Bandido ",new BigDecimal("150.0000"),UnidadMedida.MILILITRO).marca().equals("Bandido"),"Marca normalizada y escala equivalente");
        comprobar(producto(null,null,null).presentacion().equals("Sin especificar"),"Producto anterior sin información inventada");
        invalido(()->producto("",BigDecimal.ONE,null),"Contenido sin unidad rechazado");
        invalido(()->producto("",null,UnidadMedida.GRAMO),"Unidad sin contenido rechazada");
        invalido(()->producto("",BigDecimal.ZERO,UnidadMedida.GRAMO),"Contenido cero rechazado");
        invalido(()->producto("",new BigDecimal("-1"),UnidadMedida.GRAMO),"Contenido negativo rechazado");
        invalido(()->producto("",new BigDecimal("0.0001"),UnidadMedida.GRAMO),"Precisión excesiva rechazada");
        invalido(()->producto("",new BigDecimal("1000000000"),UnidadMedida.GRAMO),"Desbordamiento decimal rechazado");
        invalido(()->producto("a".repeat(101),null,null),"Marca demasiado larga rechazada");
        comprobar(new DetalleVenta(p,2).subtotal().compareTo(new BigDecimal("60.00"))==0,"Importe por envases no por mililitros");
        ProductoService servicio=new ProductoService();SessionManager.cerrar();
        prohibido(()->servicio.buscarParaVenta("wax"),"Búsqueda requiere sesión");
        SessionManager.iniciar(new Usuario("U","barbero",RolUsuario.BARBERO,"B",true));
        prohibido(()->servicio.buscar("wax",true),"Inventario protegido");
        prohibido(()->servicio.editar(p),"Edición protegida");
        prohibido(()->servicio.cambiarEstado("P1",true),"Estado protegido");
        prohibido(()->servicio.buscarParaVenta("wax"),"Ventas protegidas");
        Path config=Files.createTempFile("prueba-productos",".properties");String anterior=System.getProperty("barberia.config");
        Driver driver=new Driver(){public boolean acceptsURL(String url){return URL.equals(url);}public Connection connect(String url,Properties p){return acceptsURL(url)?conexion():null;}public DriverPropertyInfo[] getPropertyInfo(String u,Properties p){return new DriverPropertyInfo[0];}public int getMajorVersion(){return 1;}public int getMinorVersion(){return 0;}public boolean jdbcCompliant(){return false;}public java.util.logging.Logger getParentLogger(){return java.util.logging.Logger.getGlobal();}};
        try{
            Files.writeString(config,"db.url="+URL+"\n");System.setProperty("barberia.config",config.toString());DriverManager.registerDriver(driver);
            SessionManager.iniciar(new Usuario("U","admin",RolUsuario.ADMINISTRADOR,null,true));
            comprobar(servicio.buscarParaVenta("a").isEmpty()&&consultas==0,"No consulta para un carácter");
            invalido(()->servicio.buscarParaVenta("a".repeat(101)),"Longitud de búsqueda limitada");
            var resultado=servicio.buscarParaVenta("Bandido 150 ml");
            comprobar(resultado.size()==1&&resultado.get(0).equals(p),"Mapeo JDBC de marca, contenido, unidad y stock");
            comprobar(sql.contains("TOP (20)")&&sql.contains("activo=1 AND tipo='VENTA' AND stock>0"),"Solo resultados vendibles y limitados");
            comprobar(parametros.equals(Map.of(1,"%Bandido%",2,"%150%",3,"%ml%"))&&!sql.contains("Bandido"),"Términos parametrizados, búsqueda por presentación");
            servicio.buscarParaVenta("%_[~");comprobar("%~%~_~[~~%".equals(parametros.get(1)),"Comodines literales escapados");
            servicio.buscar("wax",false);comprobar(sql.contains(" AND activo=1")&&!sql.contains("TOP (20)"),"Filtro de inventario activo");
            servicio.buscar("",true);comprobar(!sql.contains(" AND activo=1")&&parametros.isEmpty(),"Inventario incluye inactivos al solicitarlo");
            int antes=escrituras;servicio.crear(p);comprobar(escrituras==antes+2&&commits==1&&sentencias.get(sentencias.size()-2).contains("marca,contenido,unidad_medida"),"Alta y stock inicial dentro de transacción");
            servicio.editar(p);comprobar(sql.startsWith("UPDATE dbo.producto SET nombre=")&&!sql.contains("SET stock=")&&parametros.get(7).equals("P1")&&parametros.get(5).equals(new BigDecimal("150.000")),"Edición conserva UUID y stock; parámetros correctos");
            servicio.cambiarEstado("P1",false);comprobar(parametros.equals(Map.of(1,false,2,"P1",3,false)),"Desactivación lógica parametrizada");
            servicio.cambiarEstado("P1",true);comprobar(parametros.equals(Map.of(1,true,2,"P1",3,true)),"Reactivación lógica parametrizada");
            duplicado=true;invalido(()->servicio.crear(p),"Duplicado se traduce a validación");comprobar(rollbacks==1,"Alta duplicada revierte transacción");
        }finally{SessionManager.cerrar();DriverManager.deregisterDriver(driver);if(anterior==null)System.clearProperty("barberia.config");else System.setProperty("barberia.config",anterior);Files.deleteIfExists(config);}
        System.out.println("TOTAL: "+total+" controles de productos correctos (dominio y JDBC simulado)");
    }
}
