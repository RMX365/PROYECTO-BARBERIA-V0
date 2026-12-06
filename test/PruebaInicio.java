import model.ResumenInicio;
import service.InicioService;
import util.SessionManager;
import model.Usuario;
import model.enums.RolUsuario;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

public class PruebaInicio {
    public static void main(String[] args) throws Exception {
        var citas = new ArrayList<ResumenInicio.ProximaCita>();
        citas.add(new ResumenInicio.ProximaCita(LocalTime.NOON,"Cliente","Barbero"));
        var r = new ResumenInicio(new BigDecimal("15.10"),new BigDecimal("4.20"),1,1,0,1,1,false,citas);
        if(!r.ingresos().equals(new BigDecimal("19.30")))throw new AssertionError("Suma decimal incorrecta");
        citas.clear();if(r.proximas().size()!=1)throw new AssertionError("Lista mutable");
        try{r.proximas().clear();throw new AssertionError("Lista modificable");}catch(UnsupportedOperationException esperado){}
        SessionManager.cerrar();rechazar();
        SessionManager.iniciar(new Usuario("u","barbero",RolUsuario.BARBERO,"b",true));rechazar();SessionManager.cerrar();
        System.out.println("TOTAL: 5 controles de Inicio correctos");
    }
    private static void rechazar() throws Exception {
        try{new InicioService().consultar(LocalDateTime.now());throw new AssertionError("Acceso no autorizado");}catch(SecurityException esperado){}
    }
}
