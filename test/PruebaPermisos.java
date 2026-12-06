import model.Usuario;
import model.enums.RolUsuario;
import util.SessionManager;
import service.*;

/** Prueba de autorización sin conexión a la base de datos. */
public class PruebaPermisos {
    @FunctionalInterface interface Operacion { void ejecutar() throws Exception; }
    private static int total;
    private static void rechazar(Operacion op) throws Exception {
        try { op.ejecutar(); } catch (SecurityException e) { total++; return; }
        throw new AssertionError("Operación no rechazada");
    }
    public static void main(String[] args) throws Exception {
        SessionManager.cerrar();
        rechazar(() -> new ClienteService().buscar(""));
        rechazar(() -> new ClienteService().buscarPorDocumento(model.enums.TipoDocumento.DNI,"00000001"));
        rechazar(() -> new CitaService().listar(null,null));
        SessionManager.iniciar(new Usuario("U","prueba",RolUsuario.BARBERO,"B",true));
        rechazar(() -> new ClienteService().guardar(null,true));
        rechazar(() -> new ClienteService().buscarPorDocumento(model.enums.TipoDocumento.DNI,"00000001"));
        rechazar(() -> new ClienteService().reactivar("C"));
        rechazar(() -> new AtencionService().cambiarBarbero("A","B"));
        rechazar(() -> new ServicioService().combosAfectados("S"));
        rechazar(() -> new ServicioService().desactivarConCombos("S",java.util.List.of()));
        rechazar(() -> new BarberoService().guardar(null,true));
        rechazar(() -> new ServicioService().desactivar("S"));
        rechazar(() -> new CitaService().cancelar("C","motivo"));
        rechazar(() -> new AtencionService().atenderCita("C"));
        rechazar(() -> new AtencionService().pagar("A",null));
        rechazar(() -> new ProductoService().crear(null));
        rechazar(() -> new VentaService().guardar(null));
        rechazar(() -> new CajaService().cerrar(null));
        rechazar(() -> new AuthService().renombrar("U","otro"));
        rechazar(() -> new AuthService().restablecer("U","clave1234"));
        rechazar(() -> new AuthService().cambiarEstado("U",false));
        rechazar(() -> new AuthService().listar());
        rechazar(() -> new AuthService().crear("prueba","clave1234",RolUsuario.ADMINISTRADOR,null,false));
        rechazar(() -> new ClienteService().desactivar("C"));
        rechazar(() -> new BarberoService().listar());
        rechazar(() -> new ServicioService().catalogo(null));
        rechazar(() -> new ServicioService().crearCategoria(null));
        rechazar(() -> new AgendaService().disponibles(null,null,0));
        rechazar(() -> new AtencionService().listar(null));
        rechazar(() -> new AtencionService().ticket("A"));
        rechazar(() -> new ProductoService().ajustar("P",1,false));
        rechazar(() -> new VentaService().listar());
        rechazar(() -> new LiquidacionService().cerrar("B",null,null));
        rechazar(() -> new ReporteService().ingresos(null,null,false));
        rechazar(() -> new DescuentoFidelidadService().estado("C"));
        SessionManager.cerrar();
        rechazar(() -> SessionManager.iniciar(new Usuario("U","inactivo",RolUsuario.ADMINISTRADOR,null,false)));
        System.out.println("TOTAL: "+total+" controles de permisos correctos");
    }
}
