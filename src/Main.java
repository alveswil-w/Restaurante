import controller.RestauranteController;
import view.RestauranteView;

public class Main {
    public static void main(String[] args) {
        // Cria o controller (que inicializa o banco e carrega os pedidos)
        RestauranteController controller = new RestauranteController();

        // Cria a view passando o controller para ela
        RestauranteView view = new RestauranteView(controller);

        // Inicia a interface no console
        view.iniciar();
    }
}
