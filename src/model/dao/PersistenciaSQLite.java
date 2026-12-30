package model.dao;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import model.Pedido;
import model.Prato;

// Imports para hash de senha (PBKDF2)
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.SecureRandom;
import java.security.MessageDigest;
import java.util.Base64;

public class PersistenciaSQLite {
    private static final String URL = "jdbc:sqlite:restaurante.db";

    public static void inicializarBanco() {
        String sqlPratos = """
            CREATE TABLE IF NOT EXISTS pratos (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nome TEXT NOT NULL,
                preco REAL NOT NULL,
                descricao TEXT
            );
            """;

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

        String sqlUsuarios = """
            CREATE TABLE IF NOT EXISTS usuarios (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                username TEXT NOT NULL UNIQUE,
                password_hash TEXT NOT NULL
            );
            """;

        try (Connection conn = DriverManager.getConnection(URL);
             Statement stmt = conn.createStatement()) {
            stmt.execute(sqlPratos);
            stmt.execute(sqlPedidos);
            stmt.execute(sqlItens);
            stmt.execute(sqlUsuarios);
            inserirPratosIniciaisSeVazio(conn);
            inserirUsuarioAdminSeVazio(conn);
        } catch (SQLException e) {
            System.err.println("Erro ao inicializar banco: " + e.getMessage());
        }
    }

    private static void inserirPratosIniciaisSeVazio(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM pratos")) {
            if (rs.next() && rs.getInt(1) == 0) {
                String sql = "INSERT INTO pratos (nome, preco, descricao) VALUES (?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    Object[][] iniciais = {
                        {"Feijoada", 35.90, "Prato típico brasileiro"},
                        {"Salmão", 42.50, "Peixe grelhado com ervas finas"},
                        {"Picanha", 58.00, "Carne nobre grelhada"},
                        {"Pernil Assado", 24.00, "Carne suína assada lentamente"},
                        {"Refrigerante", 6.00, "Lata 350ml"}
                    };
                    for (Object[] p : iniciais) {
                        ps.setString(1, (String) p[0]);
                        ps.setDouble(2, (Double) p[1]);
                        ps.setString(3, (String) p[2]);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
            }
        }
    }

    // Cria o usuário admin padrão (admin / admin123) se não houver nenhum usuário
    private static void inserirUsuarioAdminSeVazio(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM usuarios")) {
            if (rs.next() && rs.getInt(1) == 0) {
                String sql = "INSERT INTO usuarios (username, password_hash) VALUES (?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, "admin");
                    ps.setString(2, hashPassword("admin123"));
                    ps.executeUpdate();
                    System.out.println("Usuário padrão criado: admin / admin123");
                }
            }
        }
    }

    // ================= CRUD DE PRATOS =================

    public static List<Prato> listarPratos() {
        List<Prato> pratos = new ArrayList<>();
        String sql = "SELECT id, nome, preco, descricao FROM pratos ORDER BY id";
        try (Connection conn = DriverManager.getConnection(URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                pratos.add(new Prato(
                    rs.getInt("id"),
                    rs.getString("nome"),
                    rs.getDouble("preco"),
                    rs.getString("descricao")
                ));
            }
        } catch (SQLException e) {
            System.err.println("Erro ao listar pratos: " + e.getMessage());
        }
        return pratos;
    }

    public static List<Prato> listarCardapio() {
        List<Prato> cardapio = new ArrayList<>();
        String sql = "SELECT id, nome, preco, descricao FROM pratos ORDER BY id";

        try (Connection conn = DriverManager.getConnection(URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Prato prato = new Prato(
                    rs.getInt("id"),
                    rs.getString("nome"),
                    rs.getDouble("preco"),
                    rs.getString("descricao")
                );
                cardapio.add(prato);
            }
        } catch (SQLException e) {
            System.err.println("Erro ao listar cardápio: " + e.getMessage());
        }
        return cardapio;
    }

    public static List<Prato> buscarPratos(String nome, Double precoMin, Double precoMax) {
        List<Prato> pratos = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT id, nome, preco, descricao FROM pratos WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (nome != null && !nome.isBlank()) {
            sql.append(" AND LOWER(nome) LIKE LOWER(?)");
            params.add("%" + nome.trim() + "%");
        }
        if (precoMin != null) {
            sql.append(" AND preco >= ?");
            params.add(precoMin);
        }
        if (precoMax != null) {
            sql.append(" AND preco <= ?");
            params.add(precoMax);
        }
        sql.append(" ORDER BY id");

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    pratos.add(new Prato(
                        rs.getInt("id"),
                        rs.getString("nome"),
                        rs.getDouble("preco"),
                        rs.getString("descricao")
                    ));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erro ao buscar pratos: " + e.getMessage());
        }
        return pratos;
    }

    public static Prato buscarPratoPorId(int id) {
        if (id <= 0) return null;
        String sql = "SELECT id, nome, preco, descricao FROM pratos WHERE id = ?";
        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Prato(
                        rs.getInt("id"),
                        rs.getString("nome"),
                        rs.getDouble("preco"),
                        rs.getString("descricao")
                    );
                }
            }
        } catch (SQLException e) {
            System.err.println("Erro ao buscar prato: " + e.getMessage());
        }
        return null;
    }

    public static boolean inserirPrato(Prato prato) {
        if (prato == null) {
            System.err.println("Erro: prato nulo.");
            return false;
        }
        String sql = "INSERT INTO pratos (nome, preco, descricao) VALUES (?, ?, ?)";
        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, prato.getNome());
            ps.setDouble(2, prato.getPreco());
            ps.setString(3, prato.getDescricao());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erro ao inserir prato: " + e.getMessage());
            return false;
        }
    }

    public static boolean atualizarPrato(Prato prato) {
        if (prato == null || prato.getId() <= 0) {
            System.err.println("Erro: prato inválido para atualização.");
            return false;
        }
        String sql = "UPDATE pratos SET nome = ?, preco = ?, descricao = ? WHERE id = ?";
        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, prato.getNome());
            ps.setDouble(2, prato.getPreco());
            ps.setString(3, prato.getDescricao());
            ps.setInt(4, prato.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erro ao atualizar prato: " + e.getMessage());
            return false;
        }
    }

    public static boolean deletarPrato(int id) {
        if (id <= 0) {
            System.err.println("Erro: ID inválido para exclusão.");
            return false;
        }
        String sql = "DELETE FROM pratos WHERE id = ?";
        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erro ao deletar prato: " + e.getMessage());
            return false;
        }
    }

    // ================= PEDIDOS =================

    public static void salvarPedido(Pedido pedido) {
        if (pedido == null) {
            System.err.println("Erro: pedido nulo.");
            return;
        }
        String sqlPedido = "INSERT OR REPLACE INTO pedidos (numero, pago) VALUES (?, ?)";
        String sqlLimparItens = "DELETE FROM itens_pedido WHERE pedido_numero = ?";
        String sqlItem = "INSERT INTO itens_pedido (pedido_numero, nome_prato, preco) VALUES (?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(URL)) {
            conn.setAutoCommit(false);
            try (PreparedStatement psPedido = conn.prepareStatement(sqlPedido)) {
                psPedido.setInt(1, pedido.getNumero());
                psPedido.setInt(2, pedido.isPago() ? 1 : 0);
                psPedido.executeUpdate();
            }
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
            conn.commit();
        } catch (SQLException e) {
            System.err.println("Erro ao salvar pedido: " + e.getMessage());
        }
    }

    public static boolean atualizarStatusPagamento(int numeroPedido, boolean pago) {
        if (numeroPedido <= 0) return false;
        String sql = "UPDATE pedidos SET pago = ? WHERE numero = ?";
        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, pago ? 1 : 0);
            ps.setInt(2, numeroPedido);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erro ao atualizar pagamento: " + e.getMessage());
            return false;
        }
    }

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
                if (numero != numeroAtual) {
                    pedidoAtual = new Pedido(numero);
                    if (rs.getInt("pago") == 1) pedidoAtual.pagar();
                    pedidos.add(pedidoAtual);
                    numeroAtual = numero;
                }
                String nomePrato = rs.getString("nome_prato");
                if (nomePrato != null) {
                    pedidoAtual.adicionarItem(new Prato(nomePrato, rs.getDouble("preco"), "Item do pedido"));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erro ao carregar pedidos: " + e.getMessage());
        }
        return pedidos;
    }

    // ================= USUÁRIOS / AUTENTICAÇÃO =================

    public static String hashPassword(String senha) {
        try {
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);
            PBEKeySpec spec = new PBEKeySpec(senha.toCharArray(), salt, 120000, 256);
            byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(salt) + ":" + Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static boolean verificarPassword(String senha, String hashSalvo) {
        try {
            String[] partes = hashSalvo.split(":");
            byte[] salt = Base64.getDecoder().decode(partes[0]);
            byte[] hashEsperado = Base64.getDecoder().decode(partes[1]);

            PBEKeySpec spec = new PBEKeySpec(senha.toCharArray(), salt, 120000, 256);
            byte[] hashCalculado = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();

            return MessageDigest.isEqual(hashEsperado, hashCalculado);
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean inserirUsuario(String username, String passwordHash) {
        if (username == null || username.isBlank() || passwordHash == null) return false;
        String sql = "INSERT INTO usuarios (username, password_hash) VALUES (?, ?)";
        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            ps.setString(2, passwordHash);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erro ao inserir usuário: " + e.getMessage());
            return false;
        }
    }

    public static String buscarHashPorUsername(String username) {
        if (username == null || username.isBlank()) return null;
        String sql = "SELECT password_hash FROM usuarios WHERE username = ?";
        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("password_hash");
                }
            }
        } catch (SQLException e) {
            System.err.println("Erro ao buscar usuário: " + e.getMessage());
        }
        return null;
    }
}
