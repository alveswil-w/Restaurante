package service;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import model.Pedido;
import model.Prato;

public class PersistenciaSQLite {
    private static final String URL = "jdbc:sqlite:restaurante.db";

    // Cria as tabelas caso ainda não existam
    public static void inicializarBanco() {
        String sqlPedidos = """
            CREATE TABLE IF NOT EXISTS pedidos (
                numero INTEGER PRIMARY KEY,
                pago INTEGER NOT NULL DEFAULT 0
            );
            """;

        String sqlItens = """
            CREATE TABLE IF NOT EXISTS itens_pedido (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                pedido_numero INTEGER NOT NULL,
                nome_prato TEXT NOT NULL,
                preco REAL NOT NULL,
                FOREIGN KEY (pedido_numero) REFERENCES pedidos(numero) ON DELETE CASCADE
            );
            """;

        try (Connection conn = DriverManager.getConnection(URL);
             Statement stmt = conn.createStatement()) {

            stmt.execute(sqlPedidos);
            stmt.execute(sqlItens);
            System.out.println("Banco de dados inicializado com sucesso.");

        } catch (SQLException e) {
            System.err.println("Erro ao inicializar banco: " + e.getMessage());
        }
    }

    // Salva um pedido (insere ou atualiza) e seus itens usando transação
    public static void salvarPedido(Pedido pedido) {
        String sqlPedido = "INSERT OR REPLACE INTO pedidos (numero, pago) VALUES (?, ?)";
        String sqlLimparItens = "DELETE FROM itens_pedido WHERE pedido_numero = ?";
        String sqlItem = "INSERT INTO itens_pedido (pedido_numero, nome_prato, preco) VALUES (?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(URL)) {
            conn.setAutoCommit(false); // inicia transação

            try (PreparedStatement psPedido = conn.prepareStatement(sqlPedido)) {
                psPedido.setInt(1, pedido.getNumero());
                psPedido.setInt(2, pedido.isPago() ? 1 : 0);
                psPedido.executeUpdate();
            }

            // Evita duplicar itens se o pedido for salvo novamente
            try (PreparedStatement psLimpar = conn.prepareStatement(sqlLimparItens)) {
                psLimpar.setInt(1, pedido.getNumero());
                psLimpar.executeUpdate();
            }

            try (PreparedStatement psItem = conn.prepareStatement(sqlItem)) {
                for (Prato prato : pedido.getItens()) {
                    psItem.setInt(1, pedido.getNumero());
                    psItem.setString(2, prato.getNome());
                    psItem.setDouble(3, prato.getPreco());
                    psItem.addBatch();
                }
                psItem.executeBatch();
            }

            conn.commit(); // confirma transação
            System.out.println("Pedido #" + pedido.getNumero() + " salvo no SQLite.");

        } catch (SQLException e) {
            System.err.println("Erro ao salvar pedido: " + e.getMessage());
        }
    }

    // Carrega todos os pedidos e seus itens do banco
    public static List<Pedido> carregarPedidos() {
        List<Pedido> pedidos = new ArrayList<>();

        String sql = """
            SELECT p.numero, p.pago, i.nome_prato, i.preco
            FROM pedidos p
            LEFT JOIN itens_pedido i ON i.pedido_numero = p.numero
            ORDER BY p.numero, i.id
            """;

        try (Connection conn = DriverManager.getConnection(URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            Pedido pedidoAtual = null;
            int numeroAtual = -1;

            while (rs.next()) {
                int numero = rs.getInt("numero");

                // Cria um novo Pedido quando muda o número
                if (numero != numeroAtual) {
                    pedidoAtual = new Pedido(numero);

                    // Se estiver pago no banco, marca como pago
                    if (rs.getInt("pago") == 1) {
                        pedidoAtual.pagar();
                    }

                    pedidos.add(pedidoAtual);
                    numeroAtual = numero;
                }

                // Adiciona o prato, se existir (LEFT JOIN pode retornar null)
                String nomePrato = rs.getString("nome_prato");
                if (nomePrato != null) {
                    double preco = rs.getDouble("preco");
                    pedidoAtual.adicionarItem(new Prato(nomePrato, preco, ""));
                }
            }

        } catch (SQLException e) {
            System.err.println("Erro ao carregar pedidos: " + e.getMessage());
        }

        return pedidos;
    }
}
