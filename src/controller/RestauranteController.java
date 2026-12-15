package controller;

import java.util.List;
import model.Pedido;
import model.Prato;
import model.Restaurante;
import model.dao.PersistenciaSQLite;

public class RestauranteController {
    private Restaurante restaurante;

    public RestauranteController() {
        restaurante = new Restaurante();

        // Inicializa o SQLite e carrega os pedidos salvos
        PersistenciaSQLite.inicializarBanco();
        List<Pedido> pedidosSalvos = PersistenciaSQLite.carregarPedidos();
        restaurante.carregarPedidosDoBanco(pedidosSalvos);
        
        // PersistenciaTxt.carregarPedidos(); // (antiga persistência em TXT - desativada)
    }

    public List<Prato> getMenu() {
        return restaurante.getMenu();
    }

    public int getTamanhoMenu() {
        return restaurante.getTamanhoMenu();
    }

    public Prato getPrato(int index) {
        return restaurante.getPrato(index);
    }

    public Pedido iniciarPedido() {
        return restaurante.criarPedido();
    }

    public void adicionarItem(Pedido pedido, int indexPrato) {
        Prato prato = restaurante.getPrato(indexPrato);
        if (prato != null) {
            pedido.adicionarItem(prato);
        }
    }

    public void finalizarPedido(Pedido pedido) {
        PersistenciaSQLite.salvarPedido(pedido);
    }

    public List<Pedido> getPedidos() {
        return restaurante.getPedidos();
    }

    public double calcularFaturamento() {
        return restaurante.calcularFaturamento();
    }

    public void salvarTodosPedidos() {
        for (Pedido p : restaurante.getPedidos()) {
            PersistenciaSQLite.salvarPedido(p);
            // PersistenciaTxt.salvarPedidos(restaurante.getPedidos()); // (antiga persistência em TXT - desativada)
        }
    }
}
