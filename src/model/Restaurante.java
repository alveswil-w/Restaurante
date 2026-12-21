package model;

import java.util.ArrayList;
import java.util.List;

public class Restaurante {
    private List<Prato> menu = new ArrayList<>();
    private List<Pedido> pedidos = new ArrayList<>();
    private int proximoPedido = 1;

    public List<Prato> getMenu() {
        return new ArrayList<>(menu);
    }

    public void setMenu(List<Prato> menu) {
        this.menu = menu != null ? new ArrayList<>(menu) : new ArrayList<>();
    }

    public Prato getPrato(int index) {
        if (index < 0 || index >= menu.size()) return null;
        return menu.get(index);
    }

    public int getTamanhoMenu() {
        return menu.size();
    }

    public Pedido criarPedido() {
        Pedido p = new Pedido(proximoPedido++);
        pedidos.add(p);
        return p;
    }

    public List<Pedido> getPedidos() {
        return new ArrayList<>(pedidos);
    }

    public void carregarPedidosDoBanco(List<Pedido> pedidosSalvos) {
        this.pedidos = pedidosSalvos != null ? new ArrayList<>(pedidosSalvos) : new ArrayList<>();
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