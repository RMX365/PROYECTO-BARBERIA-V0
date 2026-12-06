import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;
import java.util.List;

/** Carga real de FXML, inyección y CSS. No inicia sesión ni consulta SQL Server. */
public class PruebaVistas {
    private static final List<String> ARCHIVOS=List.of("login","dashboard","inicio","clientes","barberos","servicios","citas","atenciones","usuarios","productos","ventas","liquidaciones","fidelizacion","cierre_caja","reportes","agenda_barbero","seleccion_atencion","selector_cliente","selector_producto");
    public static void main(String[] args)throws Exception{
        CountDownLatch fin=new CountDownLatch(1);AtomicReference<Throwable> error=new AtomicReference<>();
        Platform.startup(()->{});
        Platform.runLater(()->{try{
            for(String nombre:ARCHIVOS){var url=PruebaVistas.class.getResource("/resources/fxml/"+nombre+".fxml");if(url==null)throw new AssertionError("FXML no encontrado: "+nombre);var loader=new FXMLLoader(url);Parent root=loader.load();if(loader.getController()==null)throw new AssertionError("Controlador no encontrado: "+nombre);Scene scene=new Scene(root,1200,760);scene.getStylesheets().add(PruebaVistas.class.getResource("/resources/css/styles.css").toExternalForm());root.applyCss();root.layout();System.out.println("OK: "+nombre);}
            System.out.println("TOTAL: "+ARCHIVOS.size()+" vistas cargadas correctamente");
        }catch(Throwable ex){error.set(ex);}finally{fin.countDown();}});
        fin.await();Platform.exit();if(error.get()!=null)throw new AssertionError("Error de carga de vista",error.get());
    }
}
