import model.Pedido;
import model.Prato;
import service.Restaurante;
import service.PersistenciaSQLite; // <-- IMPORT ADICIONADO AQUI
import java.util.Scanner;

public class Main {
    private static Scanner scanner = new Scanner(System.in);
    private static Restaurante restaurante = new Restaurante();

    public static void main(String[] args) {
        int opcao;
        do {
            exibirMenuPrincipal();
            opcao = lerInteiro("Escolha: ");

            switch (opcao) {
                case 1 -> restaurante.mostrarMenu();
                case 2 -> fazerPedido();
                case 3 -> restaurante.listarPedidos();
                case 4 -> System.out.printf("\nFaturamento: R$ %.2f%n", restaurante.calcularFaturamento());
                case 0 -> System.out.println("\nEncerrando sistema...");
                default -> System.out.println("Opção inválida!");
            }
        } while (opcao != 0);
        restaurante.salvarDados();
        scanner.close();
    }

    private static void exibirMenuPrincipal() {
        System.out.println("\n╔══════════════════════════╗");
        System.out.println("║  SISTEMA DE RESTAURANTE  ║");
        System.out.println("╠══════════════════════════╣");
        System.out.println("║ 1. Ver cardápio          ║");
        System.out.println("║ 2. Fazer pedido          ║");
        System.out.println("║ 3. Listar pedidos        ║");
        System.out.println("║ 4. Ver faturamento       ║");
        System.out.println("║ 0. Sair                  ║");
        System.out.println("╚══════════════════════════╝");
    }

    // ESTE É O MÉTODO SUBSTITUÍDO (já com o salvamento no SQLite)
    private static void fazerPedido() {
        Pedido pedido = restaurante.criarPedido();
        System.out.println("\nNovo pedido #" + pedido.getNumero());

        int escolha;
        do {
            restaurante.mostrarMenu();
            escolha = lerInteiro("\nDigite o número do prato (0 para finalizar): ");

            if (escolha > 0 && escolha <= restaurante.getTamanhoMenu()) {
                Prato p = restaurante.getPrato(escolha - 1);
                pedido.adicionarItem(p);
                System.out.println("✓ " + p.getNome() + " adicionado!");
            } else if (escolha != 0) {
                System.out.println("Prato inválido!");
            }
        } while (escolha != 0);

        System.out.println(pedido);

        String pago = lerTexto("Deseja pagar agora? (s/n): ");
        if (pago.equalsIgnoreCase("s")) {
            pedido.pagar();
            System.out.println("Pedido pago com sucesso!");
        }

        // Salva no SQLite imediatamente após finalizar o pedido
        PersistenciaSQLite.salvarPedido(pedido);
    }

    private static int lerInteiro(String msg) {
        System.out.print(msg);
        while (!scanner.hasNextInt()) {
            System.out.print("Valor inválido. Tente novamente: ");
            scanner.next();
        }
        int v = scanner.nextInt();
        scanner.nextLine();
        return v;
    }

    private static String lerTexto(String msg) {
        System.out.print(msg);
        return scanner.nextLine();
    }
}