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
                case 5 -> adicionarPrato();
                case 6 -> atualizarPrato();
                case 7 -> deletarPrato();
                case 0 -> System.out.println("\nEncerrando sistema...");
                default -> System.out.println("Opção inválida!");
            }
        } while (opcao != 0);

        controller.salvarTodosPedidos();
        scanner.close();
    }

    private void exibirMenuPrincipal() {
        System.out.println("\n╔══════════════════════════════╗");
        System.out.println("║   SISTEMA DE RESTAURANTE     ║");
        System.out.println("╠══════════════════════════════╣");
        System.out.println("║ 1. Ver cardápio              ║");
        System.out.println("║ 2. Fazer pedido              ║");
        System.out.println("║ 3. Listar pedidos            ║");
        System.out.println("║ 4. Ver faturamento           ║");
        System.out.println("║ 5. Adicionar prato (CRUD)    ║");
        System.out.println("║ 6. Atualizar prato (CRUD)    ║");
        System.out.println("║ 7. Deletar prato (CRUD)      ║");
        System.out.println("║ 0. Sair                      ║");
        System.out.println("╚══════════════════════════════╝");
    }

    private void mostrarCardapio() {
        System.out.println("\n=== CARDÁPIO ===");
        List<Prato> pratos = controller.listarPratos();
        if (pratos.isEmpty()) {
            System.out.println("Nenhum prato cadastrado.");
            return;
        }
        for (Prato prato : pratos) {
            System.out.println(prato);
        }
    }

    private void adicionarPrato() {
        String nome = lerTexto("Nome do prato: ");
        double preco = lerDouble("Preço: ");
        String desc = lerTexto("Descrição: ");
        if (controller.inserirPrato(nome, preco, desc)) {
            System.out.println("Prato inserido com sucesso!");
        } else {
            System.out.println("Falha ao inserir prato.");
        }
    }

    private void atualizarPrato() {
        mostrarCardapio();
        int id = lerInteiro("ID do prato a atualizar: ");
        Prato existente = controller.buscarPratoPorId(id);
        if (existente == null) {
            System.out.println("Prato não encontrado.");
            return;
        }
        String nome = lerTexto("Novo nome (" + existente.getNome() + "): ");
        double preco = lerDouble("Novo preço (" + existente.getPreco() + "): ");
        String desc = lerTexto("Nova descrição (" + existente.getDescricao() + "): ");

        if (nome.isEmpty()) nome = existente.getNome();
        if (desc.isEmpty()) desc = existente.getDescricao();

        if (controller.atualizarPrato(id, nome, preco, desc)) {
            System.out.println("Prato atualizado com sucesso!");
        } else {
            System.out.println("Falha ao atualizar prato.");
        }
    }

    private void deletarPrato() {
        mostrarCardapio();
        int id = lerInteiro("ID do prato a deletar: ");
        if (controller.deletarPrato(id)) {
            System.out.println("Prato deletado com sucesso!");
        } else {
            System.out.println("Prato não encontrado.");
        }
    }

    private void fazerPedido() {
        Pedido pedido = controller.iniciarPedido();
        System.out.println("\nNovo pedido #" + pedido.getNumero());

        int escolha;
        do {
            mostrarCardapio();
            escolha = lerInteiro("\nDigite o ID do prato (0 para finalizar): ");

            if (escolha > 0) {
                Prato prato = controller.buscarPratoPorId(escolha);
                if (prato != null) {
                    pedido.adicionarItem(prato);
                    System.out.println("✓ " + prato.getNome() + " adicionado!");
                } else {
                    System.out.println("Prato não encontrado!");
                }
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

    private double lerDouble(String msg) {
        System.out.print(msg);
        while (!scanner.hasNextDouble()) {
            System.out.print("Valor inválido. Tente novamente: ");
            scanner.next();
        }
        double v = scanner.nextDouble();
        scanner.nextLine();
        return v;
    }

    private String lerTexto(String msg) {
        System.out.print(msg);
        return scanner.nextLine();
    }
}
