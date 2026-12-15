package view;

import controller.RestauranteController;
import java.util.List;
import java.util.Scanner;
import model.Pedido;
import model.Prato;

public class RestauranteView {
    private Scanner scanner = new Scanner(System.in);
    private RestauranteController controller;

    public RestauranteView(RestauranteController controller) {
        this.controller = controller;
    }

    public void iniciar() {
        int opcao;
        do {
            exibirMenuPrincipal();
            opcao = lerInteiro("Escolha: ");

            switch (opcao) {
                case 1 -> mostrarCardapio();
                case 2 -> fazerPedido();
                case 3 -> listarPedidos();
                case 4 -> mostrarFaturamento();
                case 0 -> System.out.println("\nEncerrando sistema...");
                default -> System.out.println("Opção inválida!");
            }
        } while (opcao != 0);

        controller.salvarTodosPedidos();
        scanner.close();
    }

    private void exibirMenuPrincipal() {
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

    // ALTERADO: agora usa a variável Prato explicitamente
    private void mostrarCardapio() {
        System.out.println("\n=== CARDÁPIO ===");
        for (int i = 0; i < controller.getTamanhoMenu(); i++) {
            Prato prato = controller.getPrato(i);
            System.out.println((i + 1) + ". " + prato);
        }
    }

    private void fazerPedido() {
        Pedido pedido = controller.iniciarPedido();
        System.out.println("\nNovo pedido #" + pedido.getNumero());

        int escolha;
        do {
            mostrarCardapio();
            escolha = lerInteiro("\nDigite o número do prato (0 para finalizar): ");

            if (escolha > 0 && escolha <= controller.getTamanhoMenu()) {
                controller.adicionarItem(pedido, escolha - 1);
                // ALTERADO: usa a variável Prato explicitamente
                Prato prato = controller.getPrato(escolha - 1);
                System.out.println("✓ " + prato.getNome() + " adicionado!");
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

        controller.finalizarPedido(pedido);
    }

    private void listarPedidos() {
        List<Pedido> pedidos = controller.getPedidos();
        if (pedidos.isEmpty()) {
            System.out.println("Nenhum pedido registrado.");
            return;
        }
        System.out.println("\n=== PEDIDOS ===");
        for (Pedido p : pedidos) {
            System.out.println(p);
            System.out.println("---");
        }
    }

    private void mostrarFaturamento() {
        System.out.printf("\nFaturamento: R$ %.2f%n", controller.calcularFaturamento());
    }

    private int lerInteiro(String msg) {
        System.out.print(msg);
        while (!scanner.hasNextInt()) {
            System.out.print("Valor inválido. Tente novamente: ");
            scanner.next();
        }
        int v = scanner.nextInt();
        scanner.nextLine();
        return v;
    }

    private String lerTexto(String msg) {
        System.out.print(msg);
        return scanner.nextLine();
    }
}