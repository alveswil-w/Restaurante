package controller;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import model.Pedido;
import model.Prato;
import model.Restaurante;
import model.dao.PersistenciaSQLite;

public class RestauranteController {
    private Restaurante restaurante;

    private static final DateTimeFormatter FORMATO_DATA =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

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

    // ================= AUTENTICAÇÃO =================

    public boolean autenticar(String username, String senha) {
        if (username == null || username.isBlank() || senha == null || senha.isBlank()) {
            return false;
        }
        String hashSalvo = PersistenciaSQLite.buscarHashPorUsername(username);
        if (hashSalvo == null) return false;
        return PersistenciaSQLite.verificarPassword(senha, hashSalvo);
    }

    // ================= CRUD DE PRATOS =================

    public List<Prato> listarPratos() {
        atualizarMenuDoBanco();
        return restaurante.getMenu();
    }

    public List<Prato> listarCardapio() {
        return PersistenciaSQLite.listarCardapio();
    }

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
        if (id <= 0) return null;
        return PersistenciaSQLite.buscarPratoPorId(id);
    }

    public boolean inserirPrato(String nome, double preco, String descricao) {
        try {
            boolean ok = PersistenciaSQLite.inserirPrato(new Prato(nome, preco, descricao));
            atualizarMenuDoBanco();
            return ok;
        } catch (IllegalArgumentException e) {
            System.err.println("Validação falhou ao inserir prato: " + e.getMessage());
            return false;
        }
    }

    public boolean atualizarPrato(int id, String nome, double preco, String descricao) {
        try {
            if (id <= 0) {
                System.err.println("Validação falhou: ID inválido para atualização.");
                return false;
            }
            boolean ok = PersistenciaSQLite.atualizarPrato(new Prato(id, nome, preco, descricao));
            atualizarMenuDoBanco();
            return ok;
        } catch (IllegalArgumentException e) {
            System.err.println("Validação falhou ao atualizar prato: " + e.getMessage());
            return false;
        }
    }

    public boolean deletarPrato(int id) {
        if (id <= 0) {
            System.err.println("Validação falhou: ID inválido para exclusão.");
            return false;
        }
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
        pedido.setDataPedido(LocalDateTime.now().format(FORMATO_DATA));
        PersistenciaSQLite.salvarPedido(pedido);
        return pedido;
    }

    public Pedido buscarPedidoPorNumero(int numero) {
        if (numero <= 0) return null;
        return restaurante.getPedidos().stream()
                .filter(p -> p.getNumero() == numero)
                .findFirst()
                .orElse(null);
    }

    public boolean adicionarItemPedido(int numeroPedido, int idPrato) {
        if (numeroPedido <= 0 || idPrato <= 0) {
            System.err.println("Validação falhou: número do pedido ou ID do prato inválido.");
            return false;
        }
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
        if (pedido == null) return;
        Prato prato = restaurante.getPrato(indexPrato);
        if (prato != null) {
            pedido.adicionarItem(prato);
        }
    }

    public boolean pagarPedido(int numeroPedido) {
        if (numeroPedido <= 0) return false;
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
        if (pedido == null) return;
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

    // ================= RELATÓRIOS =================

    public double faturamentoPorPeriodo(String dataInicio, String dataFim) {
        return PersistenciaSQLite.faturamentoPorPeriodo(dataInicio, dataFim);
    }

    public List<Object[]> pratosMaisVendidos() {
        return PersistenciaSQLite.pratosMaisVendidos();
    }

    public List<Object[]> faturamentoPorDia() {
        return PersistenciaSQLite.faturamentoPorDia();
    }

    // ================= CRUD DE USUÁRIOS =================

    public List<PersistenciaSQLite.Usuario> listarUsuarios() {
        return PersistenciaSQLite.listarUsuarios();
    }

    public PersistenciaSQLite.Usuario buscarUsuarioPorId(int id) {
        return PersistenciaSQLite.buscarUsuarioPorId(id);
    }

    public boolean inserirUsuario(String username, String senha) {
        return PersistenciaSQLite.inserirUsuarioComSenha(username, senha);
    }

    public boolean atualizarSenhaUsuario(int id, String novaSenha) {
        return PersistenciaSQLite.atualizarSenhaUsuario(id, novaSenha);
    }

    public boolean atualizarUsernameUsuario(int id, String novoUsername) {
        return PersistenciaSQLite.atualizarUsernameUsuario(id, novoUsername);
    }

    public boolean deletarUsuario(int id) {
        return PersistenciaSQLite.deletarUsuario(id);
    }
}

