import controller.RestauranteController;
import view.WebView;

public class Main {
    public static void main(String[] args) {
        RestauranteController controller = new RestauranteController();
        WebView view = new WebView(controller);
        try {
            view.iniciar();
        } catch (Exception e) {
            System.err.println("Erro ao iniciar servidor: " + e.getMessage());
            e.printStackTrace();
        }
    }
}









