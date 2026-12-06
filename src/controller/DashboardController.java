package controller;

import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.concurrent.Callable;
import java.util.function.Supplier;
import util.SessionManager;

/**
 * Administra la navegación por módulos y las vistas disponibles según el rol.
 */
public class DashboardController {

    @FXML
    private VBox menu;
    @FXML
    private BorderPane contenido;
    @FXML
    private Label modulo, sesion;
    @FXML
    private Button salir;
    private ToggleButton anterior;
    private final ToggleGroup opciones = new ToggleGroup();
    private final CargaVista cargaVista = new CargaVista();
    private final StackPane area = new StackPane();

    @FXML
    private void initialize() {
        contenido.setCenter(area);
    }

    public void alCerrarSesion(Runnable r) {
        salir.setOnAction(e -> {
            if (OperacionVista.ocupada()) {
                return;
            }
            cerrar();
            r.run();
        });
    }

    public void iniciar() {
        var u = SessionManager.actual();
        if (u == null) {
            throw new SecurityException("Inicie sesión.");
        }
        sesion.setText(u.nombre() + " · " + u.rol());
        if (!SessionManager.admin()) {
            var agenda = new AgendaBarberoController();
            agregar("Mi agenda", agenda.vista(), agenda::prepararCarga);
        } else {
            var inicio = new InicioController();
            agregar("Inicio", inicio.vista(), inicio::prepararCarga);
            var clientes = new ClientesController();
            agregar("Clientes", clientes.vista(), clientes::prepararCarga);
            var barberos = new BarberosController();
            agregar("Barberos", barberos.vista(), barberos::prepararCarga);
            var servicios = new ServiciosController();
            agregar("Servicios y combos", servicios.vista(), servicios::prepararCarga);
            var citas = new CitasController();
            agregar("Citas", citas.vista(), citas::prepararCarga);
            var atenciones = new AtencionesController();
            agregar("Atenciones e historial", atenciones.vista(), atenciones::prepararCarga);
            var usuarios = new UsuariosController();
            agregar("Usuarios", usuarios.vista(), usuarios::prepararCarga);
            var productos = new ProductosController();
            agregar("Inventario", productos.vista(), productos::prepararCarga);
            var ventas = new VentasController();
            agregar("Ventas", ventas.vista(), ventas::prepararCarga);
            var liquidaciones = new LiquidacionesController();
            agregar("Liquidaciones", liquidaciones.vista(), liquidaciones::prepararCarga);
            var fidelizacion = new FidelizacionController();
            agregar("Fidelización", fidelizacion.vista(), fidelizacion::prepararCarga);
            var caja = new CierreCajaController();
            agregar("Cierre de caja", caja.vista(), caja::prepararCarga);
            var reportes = new ReportesController();
            agregar("Reportes", reportes.vista(), reportes::prepararCarga);
        }
        ((ToggleButton) menu.getChildren().get(0)).fire();
    }

    private void agregar(String nombre, Parent vista, Supplier<Callable<Runnable>> cargar) {
        ToggleButton boton = new ToggleButton(nombre);
        boton.setToggleGroup(opciones);
        boton.setMaxWidth(Double.MAX_VALUE);
        boton.getStyleClass().add("menu-boton");
        boton.setOnAction(e -> {
            if (OperacionVista.ocupada()) {
                opciones.selectToggle(anterior);
                return;
            }
            anterior = boton;
            boton.setSelected(true);
            modulo.setText(nombre);
            cargaVista.cargar(area, vista, cargar.get());
        });
        menu.getChildren().add(boton);
    }

    public void cerrar() {
        cargaVista.cerrar();
    }
}
