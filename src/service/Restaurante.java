package service;

import model.Pedido;
import model.Prato;
import java.util.ArrayList;
import java.util.List;

public class Restaurante {
    private List<Prato> menu = new ArrayList<>();
    private List<Pedido> pedidos = new ArrayList<>();
    private int proximoPedido = 1;

    public Restaurante() {
        // 1. Cardápio inicial
        menu.add(new Prato("Feijoada", 35.90, "Prato típico brasileiro"));
        menu.add(new Prato("Moqueca", 42.50, "Peixe com leite de coco"));
        menu.add(new Prato("Picanha", 58.00, "Carne nobre grelhada"));
        menu.add(new Prato("Salada Caesar", 24.00, "Alface, croutons e frango"));
        menu.add(new Prato("Refrigerante", 6.00, "Lata 350ml"));

        // 2. Inicializa SQLite e carrega dados salvos
        PersistenciaSQLite.inicializarBanco();
        pedidos = PersistenciaSQLite.carregarPedidos();

        // 3. Ajusta o próximo número de pedido com base no que já existe no banco
        proximoPedido = pedidos.stream()
            .mapToInt(Pedido::getNumero)
            .max()
            .orElse(0) + 1;
    }

    public void mostrarMenu() {
        System.out.println("\n=== CARDÁPIO ===");
        for (int i = 0; i < menu.size(); i++) {
            System.out.println((i + 1) + ". " + menu.get(i));
        }
    }

    public Prato getPrato(int index) {
        if (index < 0 || index >= menu.size()) return null;
        return menu.get(index);
    }

    public int getTamanhoMenu() { return menu.size(); }

    public Pedido criarPedido() {
        Pedido p = new Pedido(proximoPedido++);
        pedidos.add(p);
        return p;
    }

    public List<Pedido> getPedidos() { return pedidos; }

    public void listarPedidos() {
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

    public double calcularFaturamento() {
        return pedidos.stream()
                .filter(Pedido::isPago)
                .mapToDouble(Pedido::calcularTotal)
                .sum();
    }

    // NOVO: Salva todos os pedidos no SQLite
    public void salvarDados() {
        for (Pedido p : pedidos) {
            PersistenciaSQLite.salvarPedido(p);
        }
        System.out.println("Todos os pedidos foram salvos no banco de dados.");
    }
}