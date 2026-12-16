import controller.RestauranteController;
import view.RestauranteView;

public class Main {
    public static void main(String[] args) {
        RestauranteController controller = new RestauranteController();
        RestauranteView view = new RestauranteView(controller);
        view.iniciar();
    }
}