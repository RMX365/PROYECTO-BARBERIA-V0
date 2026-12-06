import java.lang.reflect.Proxy;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import model.Usuario;
import model.enums.*;
import service.ClienteService;
import util.SessionManager;

/** Prueba sin servidor: verifica SQL parametrizado, argumentos y mapeo JDBC simulado. */
public class PruebaBusquedaCliente {
    private static int total, consultas;
    private static String sql;
    private static final Map<Integer,String> parametros=new HashMap<>();
    private static final String URL="jdbc:prueba-cliente:local";
    private static final String CODIGO="00000000-0000-0000-0000-000000000001";
    @FunctionalInterface interface Accion {void ejecutar()throws Exception;}
    private static void comprobar(boolean condicion,String caso){if(!condicion)throw new AssertionError(caso);total++;System.out.println("OK: "+caso);}
    private static void invalido(Accion accion,String caso)throws Exception{
        int antes=consultas;
        try{accion.ejecutar();throw new AssertionError(caso);}catch(IllegalArgumentException e){comprobar(consultas==antes,caso);}
    }
    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> tipo,java.lang.reflect.InvocationHandler h){return (T)Proxy.newProxyInstance(tipo.getClassLoader(),new Class<?>[]{tipo},h);}
    private static ResultSet filas(){
        String doc=parametros.get(1),tipo=parametros.get(2);boolean existe=("00000001".equals(doc)&&"DNI".equals(tipo))||("012345678".equals(doc)&&"CE".equals(tipo));boolean[] leido={false};
        return proxy(ResultSet.class,(obj,m,args)->switch(m.getName()){
            case "next" -> {boolean siguiente=existe&&!leido[0];leido[0]=true;yield siguiente;}
            case "getString" -> switch((String)args[0]){case "codigo"->CODIGO;case "tipo_documento"->tipo;case "numero_documento"->doc;case "nombres"->"Cliente";case "apellido_paterno"->"De";case "apellido_materno"->"Prueba";case "celular"->"000000000";default->throw new AssertionError(args[0]);};
            case "getBoolean" -> "DNI".equals(tipo);
            case "getInt" -> 3;
            case "getDate" -> java.sql.Date.valueOf("2026-01-01");
            case "close" -> null;
            default -> throw new AssertionError(m.getName());
        });
    }
    private static Connection conexion(){return proxy(Connection.class,(obj,m,args)->switch(m.getName()){
        case "prepareStatement" -> {sql=(String)args[0];parametros.clear();yield proxy(PreparedStatement.class,(s,met,a)->switch(met.getName()){
            case "setString" -> {parametros.put((Integer)a[0],(String)a[1]);yield null;}
            case "executeQuery" -> {consultas++;yield filas();}
            case "close" -> null;
            default -> throw new AssertionError(met.getName());
        });}
        case "close" -> null;
        default -> throw new AssertionError(m.getName());
    });}
    public static void main(String[] args)throws Exception{
        Path config=Files.createTempFile("prueba-busqueda", ".properties");String anterior=System.getProperty("barberia.config");
        Driver driver=new Driver(){public boolean acceptsURL(String url){return URL.equals(url);}public Connection connect(String url,Properties p){return acceptsURL(url)?conexion():null;}public DriverPropertyInfo[] getPropertyInfo(String u,Properties p){return new DriverPropertyInfo[0];}public int getMajorVersion(){return 1;}public int getMinorVersion(){return 0;}public boolean jdbcCompliant(){return false;}public java.util.logging.Logger getParentLogger(){return java.util.logging.Logger.getGlobal();}};
        try{
            Files.writeString(config,"db.url="+URL+"\n");System.setProperty("barberia.config",config.toString());DriverManager.registerDriver(driver);
            SessionManager.iniciar(new Usuario("U","admin",RolUsuario.ADMINISTRADOR,null,true));ClienteService s=new ClienteService();
            invalido(()->s.buscarPorDocumento(TipoDocumento.DNI,"123"),"DNI corto rechazado sin consulta");
            invalido(()->s.buscarPorDocumento(TipoDocumento.DNI,"123456789"),"DNI largo rechazado sin consulta");
            invalido(()->s.buscarPorDocumento(TipoDocumento.DNI,"1234567A"),"Documento con letras rechazado");
            invalido(()->s.buscarPorDocumento(TipoDocumento.CE,"12345678"),"CE corto rechazado");
            invalido(()->s.buscarPorDocumento(TipoDocumento.CE,"1234567890123"),"CE largo rechazado");
            invalido(()->s.buscarPorDocumento(null,"00000001"),"Tipo obligatorio");
            invalido(()->s.buscarPorDocumento(TipoDocumento.DNI,null),"Documento obligatorio");
            var activo=s.buscarPorDocumento(TipoDocumento.DNI,"00000001").orElseThrow();
            comprobar(activo.isActivo()&&activo.getCodigo().equals(CODIGO)&&activo.getVisitas()==3,"DNI activo, UUID y visitas preservados");
            comprobar(sql.contains("p.numero_documento=CAST(? AS varchar(12))")&&sql.contains("p.tipo_documento=CAST(? AS varchar(3))")&&!sql.contains("LIKE")&&"00000001".equals(parametros.get(1))&&"DNI".equals(parametros.get(2)),"Consulta exacta y parametrizada, conserva ceros iniciales");
            var inactivo=s.buscarPorDocumento(TipoDocumento.CE,"012345678").orElseThrow();
            comprobar(!inactivo.isActivo()&&inactivo.getTipoDocumento()==TipoDocumento.CE&&inactivo.getNumeroDocumento().equals("012345678"),"CE inactivo disponible para historial");
            comprobar(s.buscarPorDocumento(TipoDocumento.DNI,"99999999").isEmpty(),"Documento inexistente retorna vacío");
            comprobar(consultas==3,"Una consulta por búsqueda válida");
        }finally{SessionManager.cerrar();DriverManager.deregisterDriver(driver);if(anterior==null)System.clearProperty("barberia.config");else System.setProperty("barberia.config",anterior);Files.deleteIfExists(config);}
        System.out.println("TOTAL: "+total+" controles de búsqueda correctos (JDBC simulado)");
    }
}
