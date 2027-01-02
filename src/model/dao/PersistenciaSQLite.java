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
                pago INTEGER NOT NULL DEFAULT 0,
                data_pedido TEXT DEFAULT (datetime('now'))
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

            adicionarColunaDataPedidoSeNecessario(conn);

            inserirPratosIniciaisSeVazio(conn);
            inserirUsuarioAdminSeVazio(conn);
        } catch (SQLException e) {
            System.err.println("Erro ao inicializar banco: " + e.getMessage());
        }
    }

    private static void adicionarColunaDataPedidoSeNecessario(Connection conn) {
        boolean existe = false;
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("PRAGMA table_info(pedidos)")) {
            while (rs.next()) {
                if ("data_pedido".equalsIgnoreCase(rs.getString("name"))) {
                    existe = true;
                    break;
                }
            }
            if (!existe) {
                st.execute("ALTER TABLE pedidos ADD COLUMN data_pedido TEXT");
                st.execute("UPDATE pedidos SET data_pedido = datetime('now') WHERE data_pedido IS NULL");
            }
        } catch (SQLException e) {
            System.err.println("Erro ao migrar coluna data_pedido: " + e.getMessage());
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
        return listarPratos();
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
        String sqlPedido = """
            INSERT INTO pedidos (numero, pago, data_pedido)
            VALUES (?, ?, COALESCE(?, datetime('now')))
            ON CONFLICT(numero) DO UPDATE SET
                pago = excluded.pago,
                data_pedido = COALESCE(pedidos.data_pedido, excluded.data_pedido)
            """;
        String sqlLimparItens = "DELETE FROM itens_pedido WHERE pedido_numero = ?";
        String sqlItem = "INSERT INTO itens_pedido (pedido_numero, nome_prato, preco) VALUES (?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(URL)) {
            conn.setAutoCommit(false);
            try (PreparedStatement psPedido = conn.prepareStatement(sqlPedido)) {
                psPedido.setInt(1, pedido.getNumero());
                psPedido.setInt(2, pedido.isPago() ? 1 : 0);
                if (pedido.getDataPedido() != null && !pedido.getDataPedido().isBlank()) {
                    psPedido.setString(3, pedido.getDataPedido());
                } else {
                    psPedido.setNull(3, Types.VARCHAR);
                }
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
            SELECT p.numero, p.pago, p.data_pedido, i.nome_prato, i.preco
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
                    String data = rs.getString("data_pedido");
                    pedidoAtual = new Pedido(numero, data);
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

    // ================= RELATÓRIOS =================

    public static double faturamentoPorPeriodo(String dataInicio, String dataFim) {
        StringBuilder sql = new StringBuilder("""
            SELECT COALESCE(SUM(i.preco), 0) AS total
            FROM pedidos p
            JOIN itens_pedido i ON i.pedido_numero = p.numero
            WHERE p.pago = 1
            """);
        List<Object> params = new ArrayList<>();

        if (dataInicio != null && !dataInicio.isBlank()) {
            sql.append(" AND date(p.data_pedido) >= date(?)");
            params.add(dataInicio.trim());
        }
        if (dataFim != null && !dataFim.isBlank()) {
            sql.append(" AND date(p.data_pedido) <= date(?)");
            params.add(dataFim.trim());
        }

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getDouble("total");
            }
        } catch (SQLException e) {
            System.err.println("Erro ao calcular faturamento por período: " + e.getMessage());
        }
        return 0.0;
    }

    public static List<Object[]> pratosMaisVendidos() {
        List<Object[]> resultado = new ArrayList<>();
        String sql = """
            SELECT nome_prato, COUNT(*) AS qtd, SUM(preco) AS total
            FROM itens_pedido
            GROUP BY nome_prato
            ORDER BY qtd DESC, nome_prato ASC
            """;
        try (Connection conn = DriverManager.getConnection(URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                resultado.add(new Object[]{
                    rs.getString("nome_prato"),
                    rs.getInt("qtd"),
                    rs.getDouble("total")
                });
            }
        } catch (SQLException e) {
            System.err.println("Erro ao obter pratos mais vendidos: " + e.getMessage());
        }
        return resultado;
    }

    public static List<Object[]> faturamentoPorDia() {
        List<Object[]> resultado = new ArrayList<>();
        String sql = """
            SELECT date(p.data_pedido) AS dia, COALESCE(SUM(i.preco), 0) AS total
            FROM pedidos p
            JOIN itens_pedido i ON i.pedido_numero = p.numero
            WHERE p.pago = 1
            GROUP BY date(p.data_pedido)
            ORDER BY dia DESC
            """;
        try (Connection conn = DriverManager.getConnection(URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                resultado.add(new Object[]{
                    rs.getString("dia"),
                    rs.getDouble("total")
                });
            }
        } catch (SQLException e) {
            System.err.println("Erro ao obter faturamento por dia: " + e.getMessage());
        }
        return resultado;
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

    // ================= CRUD DE USUÁRIOS =================

    public static class Usuario {
        public int id;
        public String username;

        public Usuario(int id, String username) {
            this.id = id;
            this.username = username;
        }
    }

    public static List<Usuario> listarUsuarios() {
        List<Usuario> usuarios = new ArrayList<>();
        String sql = "SELECT id, username FROM usuarios ORDER BY id";
        try (Connection conn = DriverManager.getConnection(URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                usuarios.add(new Usuario(rs.getInt("id"), rs.getString("username")));
            }
        } catch (SQLException e) {
            System.err.println("Erro ao listar usuários: " + e.getMessage());
        }
        return usuarios;
    }

    public static Usuario buscarUsuarioPorId(int id) {
        if (id <= 0) return null;
        String sql = "SELECT id, username FROM usuarios WHERE id = ?";
        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Usuario(rs.getInt("id"), rs.getString("username"));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erro ao buscar usuário: " + e.getMessage());
        }
        return null;
    }

    public static boolean inserirUsuarioComSenha(String username, String senha) {
        if (username == null || username.isBlank() || senha == null || senha.isBlank()) return false;
        return inserirUsuario(username.trim(), hashPassword(senha));
    }

    public static boolean atualizarSenhaUsuario(int id, String novaSenha) {
        if (id <= 0 || novaSenha == null || novaSenha.isBlank()) return false;
        String sql = "UPDATE usuarios SET password_hash = ? WHERE id = ?";
        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, hashPassword(novaSenha));
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erro ao atualizar senha: " + e.getMessage());
            return false;
        }
    }

    public static boolean atualizarUsernameUsuario(int id, String novoUsername) {
        if (id <= 0 || novoUsername == null || novoUsername.isBlank()) return false;
        String sql = "UPDATE usuarios SET username = ? WHERE id = ?";
        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, novoUsername.trim());
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erro ao atualizar username: " + e.getMessage());
            return false;
        }
    }

    public static boolean deletarUsuario(int id) {
        if (id <= 0) return false;
        String sql = "DELETE FROM usuarios WHERE id = ?";
        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erro ao deletar usuário: " + e.getMessage());
            return false;
        }
    }
}