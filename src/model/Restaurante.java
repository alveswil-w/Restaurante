package model;

import java.util.ArrayList;
import java.util.List;

public class Restaurante {
    private List<Prato> menu = new ArrayList<>();
    private List<Pedido> pedidos = new ArrayList<>();
    private int proximoPedido = 1;

    public Restaurante() {
        menu.add(new Prato("Feijoada", 35.90, "Prato típico brasileiro"));
        menu.add(new Prato("Salmão", 42.50, "Peixe grelhado com ervas finas"));
        menu.add(new Prato("Picanha", 58.00, "Carne nobre grelhada"));
        menu.add(new Prato("Pernil Assado", 24.00, "Carne suína assada lentamente"));
        menu.add(new Prato("Refrigerante", 6.00, "Lata 350ml"));
    }

    public List<Prato> getMenu() { return menu; }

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

    public void carregarPedidosDoBanco(List<Pedido> pedidosSalvos) {
        this.pedidos = pedidosSalvos;
        this.proximoPedido = pedidos.stream()
                .mapToInt(Pedido::getNumero)
                .max()
                .orElse(0) + 1;
    }

    public double calcularFaturamento() {
        return pedidos.stream()
                .filter(Pedido::isPago)
                .mapToDouble(Pedido::calcularTotal)
                .sum();
    }
}
