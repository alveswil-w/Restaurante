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
        PersistenciaSQLite.inicializarBanco();

        List<Pedido> pedidosSalvos = PersistenciaSQLite.carregarPedidos();
        restaurante.carregarPedidosDoBanco(pedidosSalvos);

        atualizarMenuDoBanco();
    }

    private void atualizarMenuDoBanco() {
        restaurante.setMenu(PersistenciaSQLite.listarPratos());
    }

    // ================= CRUD DE PRATOS =================

    public List<Prato> listarPratos() {
        atualizarMenuDoBanco();
        return restaurante.getMenu();
    }

    public List<Prato> listarCardapio() {
        return PersistenciaSQLite.listarCardapio();
    }

    public int getTamanhoMenu() {
        return restaurante.getTamanhoMenu();
    }

    public Prato getPrato(int index) {
        return restaurante.getPrato(index);
    }

    public Prato buscarPratoPorId(int id) {
        return PersistenciaSQLite.buscarPratoPorId(id);
    }

    public boolean inserirPrato(String nome, double preco, String descricao) {
        boolean ok = PersistenciaSQLite.inserirPrato(new Prato(nome, preco, descricao));
        atualizarMenuDoBanco();
        return ok;
    }

    public boolean atualizarPrato(int id, String nome, double preco, String descricao) {
        boolean ok = PersistenciaSQLite.atualizarPrato(new Prato(id, nome, preco, descricao));
        atualizarMenuDoBanco();
        return ok;
    }

    public boolean deletarPrato(int id) {
        boolean ok = PersistenciaSQLite.deletarPrato(id);
        atualizarMenuDoBanco();
        return ok;
    }

    // ================= PEDIDOS =================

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
        }
    }
}