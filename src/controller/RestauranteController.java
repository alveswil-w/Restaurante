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

    // NOVO MÉTODO ADICIONADO: busca/filtro
    public List<Prato> buscarPratos(String nome, Double precoMin, Double precoMax) {
        return PersistenciaSQLite.buscarPratos(nome, precoMin, precoMax);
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

    public Pedido criarPedido() {
        Pedido pedido = restaurante.criarPedido();
        PersistenciaSQLite.salvarPedido(pedido);
        return pedido;
    }

    public Pedido buscarPedidoPorNumero(int numero) {
        return restaurante.getPedidos().stream()
                .filter(p -> p.getNumero() == numero)
                .findFirst()
                .orElse(null);
    }

    public boolean adicionarItemPedido(int numeroPedido, int idPrato) {
        Pedido pedido = buscarPedidoPorNumero(numeroPedido);
        Prato prato = PersistenciaSQLite.buscarPratoPorId(idPrato);
        if (pedido != null && prato != null) {
            pedido.adicionarItem(prato);
            PersistenciaSQLite.salvarPedido(pedido);
            return true;
        }
        return false;
    }

    public void adicionarItem(Pedido pedido, int indexPrato) {
        Prato prato = restaurante.getPrato(indexPrato);
        if (prato != null) {
            pedido.adicionarItem(prato);
        }
    }

    public boolean pagarPedido(int numeroPedido) {
        Pedido pedido = buscarPedidoPorNumero(numeroPedido);
        if (pedido != null) {
            pedido.pagar();
            PersistenciaSQLite.atualizarStatusPagamento(numeroPedido, true);
            PersistenciaSQLite.salvarPedido(pedido);
            return true;
        }
        return false;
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
