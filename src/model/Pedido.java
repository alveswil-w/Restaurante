package model;

import java.util.ArrayList;
import java.util.List;

public class Pedido {
    private int numero;
    private List<Prato> itens = new ArrayList<>();
    private boolean pago = false;
    private String dataPedido; // NOVO: data no formato "yyyy-MM-dd HH:mm:ss"

    public Pedido(int numero) {
        this.numero = numero;
    }

    public Pedido(int numero, String dataPedido) {
        this.numero = numero;
        this.dataPedido = dataPedido;
    }

    public void adicionarItem(Prato prato) {
        if (prato != null) {
            itens.add(prato);
        }
    }

    public double calcularTotal() {
        return itens.stream().mapToDouble(Prato::getPreco).sum();
    }

    public void pagar() { this.pago = true; }
    public boolean isPago() { return pago; }
    public int getNumero() { return numero; }
    public List<Prato> getItens() { return itens; }

    public String getDataPedido() { return dataPedido; }
    public void setDataPedido(String dataPedido) { this.dataPedido = dataPedido; }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Pedido #").append(numero);
        if (dataPedido != null && !dataPedido.isBlank()) {
            sb.append(" (").append(dataPedido).append(")");
        }
        sb.append("\n");
        for (Prato p : itens) {
            sb.append("  - ").append(p.getNome())
              .append(": R$ ").append(String.format("%.2f", p.getPreco()))
              .append("\n");
        }
        sb.append("  Total: R$ ").append(String.format("%.2f", calcularTotal()));
        sb.append(pago ? " [PAGO]" : " [PENDENTE]");
        return sb.toString();
    }
}