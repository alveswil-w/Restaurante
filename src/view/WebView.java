package view;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import controller.RestauranteController;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import model.Pedido;
import model.Prato;
import model.dao.PersistenciaSQLite;

public class WebView {
    private final RestauranteController controller;
    private final Path webDir = Paths.get("web").toAbsolutePath().normalize();

    private final Map<String, String> sessoes = new ConcurrentHashMap<>();

    public WebView(RestauranteController controller) {
        this.controller = controller;
    }

    public void iniciar() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        server.createContext("/", this::servirEstatico);
        server.createContext("/api/login", this::apiLogin);
        server.createContext("/api/pratos/buscar", this::apiBuscarPratos);
        server.createContext("/api/pratos", this::apiPratos);
        server.createContext("/api/pratos/", this::apiPratoPorId);
        server.createContext("/api/pedidos", this::apiPedidos);
        server.createContext("/api/pedidos/", this::apiPedidoPorNumero);
        server.createContext("/api/faturamento", this::apiFaturamento);
        server.createContext("/api/exportar/pratos", this::apiExportarPratosCsv);
        server.createContext("/api/relatorios/faturamento", this::apiRelatorioFaturamento);
        server.createContext("/api/relatorios/mais-vendidos", this::apiRelatorioMaisVendidos);
        server.createContext("/api/relatorios/faturamento-por-dia", this::apiRelatorioFaturamentoPorDia);
        server.createContext("/api/usuarios", this::apiUsuarios);
        server.createContext("/api/usuarios/", this::apiUsuarioPorId);

        server.setExecutor(null);
        server.start();
        System.out.println("Servidor web rodando em http://localhost:8080");
    }

    // ================= AUTENTICAÇÃO =================

    private void apiLogin(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            responderJson(exchange, 405, "{\"erro\":\"Método não permitido\"}");
            return;
        }

        Map<String, String> body = lerJsonSimples(exchange);
        String username = body.getOrDefault("username", "").trim();
        String password = body.getOrDefault("password", "");

        if (username.isBlank() || password.isBlank()) {
            responderJson(exchange, 400, "{\"erro\":\"Usuário e senha obrigatórios\"}");
            return;
        }

        boolean ok = controller.autenticar(username, password);
        if (!ok) {
            responderJson(exchange, 401, "{\"erro\":\"Usuário ou senha inválidos\"}");
            return;
        }

        String token = UUID.randomUUID().toString();
        sessoes.put(token, username);

        responderJson(exchange, 200,
            String.format("{\"token\":\"%s\",\"username\":\"%s\"}", token, escaparJson(username)));
    }

    private boolean exigirAutenticacao(HttpExchange exchange) throws IOException {
        String auth = exchange.getRequestHeaders().getFirst("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            responderJson(exchange, 401, "{\"erro\":\"Não autenticado\"}");
            return false;
        }
        String token = auth.substring("Bearer ".length()).trim();
        if (!sessoes.containsKey(token)) {
            responderJson(exchange, 401, "{\"erro\":\"Sessão inválida ou expirada\"}");
            return false;
        }
        return true;
    }

    // ================= ARQUIVOS ESTÁTICOS =================

    private void servirEstatico(HttpExchange exchange) throws IOException {
        try {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/") || path.isEmpty()) {
                path = "/index.html";
            }

            Path arquivo = webDir.resolve(path.substring(1)).normalize();
            if (!arquivo.startsWith(webDir) || !Files.exists(arquivo) || Files.isDirectory(arquivo)) {
                arquivo = webDir.resolve("index.html");
            }

            String contentType = "text/plain; charset=UTF-8";
            String nome = arquivo.getFileName().toString().toLowerCase();
            if (nome.endsWith(".html")) contentType = "text/html; charset=UTF-8";
            else if (nome.endsWith(".css")) contentType = "text/css; charset=UTF-8";
            else if (nome.endsWith(".js")) contentType = "application/javascript; charset=UTF-8";

            byte[] bytes = Files.readAllBytes(arquivo);
            exchange.getResponseHeaders().add("Content-Type", contentType);
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        } catch (Exception e) {
            System.err.println("Erro ao servir estático: " + e.getMessage());
            e.printStackTrace();
            responderJson(exchange, 500, "{\"erro\":\"Erro interno\"}");
        }
    }

    // ================= API: GET /api/pratos/buscar =================

    private void apiBuscarPratos(HttpExchange exchange) throws IOException {
        if (!exigirAutenticacao(exchange)) return;

        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            responderJson(exchange, 405, "{\"erro\":\"Método não permitido\"}");
            return;
        }

        Map<String, String> query = lerQueryString(exchange.getRequestURI().getQuery());
        String nome = query.get("nome");
        Double precoMin = parseDoubleOrNull(query.get("min"));
        Double precoMax = parseDoubleOrNull(query.get("max"));

        if (precoMin != null && precoMax != null && precoMin > precoMax) {
            responderJson(exchange, 400, "{\"erro\":\"Preço mínimo não pode ser maior que o máximo\"}");
            return;
        }

        List<Prato> pratos = controller.buscarPratos(nome, precoMin, precoMax);

        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < pratos.size(); i++) {
            json.append(pratoParaJson(pratos.get(i)));
            if (i < pratos.size() - 1) json.append(",");
        }
        json.append("]");
        responderJson(exchange, 200, json.toString());
    }

    // ================= API: /api/pratos =================

    private void apiPratos(HttpExchange exchange) throws IOException {
        if (!exigirAutenticacao(exchange)) return;

        String method = exchange.getRequestMethod();

        if ("GET".equalsIgnoreCase(method)) {
            List<Prato> pratos = controller.listarPratos();
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < pratos.size(); i++) {
                json.append(pratoParaJson(pratos.get(i)));
                if (i < pratos.size() - 1) json.append(",");
            }
            json.append("]");
            responderJson(exchange, 200, json.toString());

        } else if ("POST".equalsIgnoreCase(method)) {
            Map<String, String> body = lerJsonSimples(exchange);
            String nome = body.getOrDefault("nome", "").trim();
            String descricao = body.getOrDefault("descricao", "").trim();

            double preco;
            try {
                preco = Double.parseDouble(body.getOrDefault("preco", "").replace(",", "."));
            } catch (NumberFormatException e) {
                responderJson(exchange, 400, "{\"erro\":\"Preço inválido\"}");
                return;
            }

            if (nome.isBlank()) {
                responderJson(exchange, 400, "{\"erro\":\"Nome obrigatório\"}");
                return;
            }
            if (preco < 0) {
                responderJson(exchange, 400, "{\"erro\":\"Preço não pode ser negativo\"}");
                return;
            }
            if (descricao.isBlank()) {
                responderJson(exchange, 400, "{\"erro\":\"Descrição obrigatória\"}");
                return;
            }

            boolean ok = controller.inserirPrato(nome, preco, descricao);
            if (ok) {
                responderJson(exchange, 201, "{\"ok\":true}");
            } else {
                responderJson(exchange, 400, "{\"erro\":\"Não foi possível inserir o prato\"}");
            }
        } else {
            responderJson(exchange, 405, "{\"erro\":\"Método não permitido\"}");
        }
    }

    // ================= API: /api/pratos/{id} =================

    private void apiPratoPorId(HttpExchange exchange) throws IOException {
        if (!exigirAutenticacao(exchange)) return;

        String path = exchange.getRequestURI().getPath();
        String idStr = path.substring("/api/pratos/".length());
        int id;
        try {
            id = Integer.parseInt(idStr);
        } catch (NumberFormatException e) {
            responderJson(exchange, 400, "{\"erro\":\"ID inválido\"}");
            return;
        }
        if (id <= 0) {
            responderJson(exchange, 400, "{\"erro\":\"ID inválido\"}");
            return;
        }

        String method = exchange.getRequestMethod();

        if ("DELETE".equalsIgnoreCase(method)) {
            boolean ok = controller.deletarPrato(id);
            responderJson(exchange, ok ? 200 : 404, ok ? "{\"ok\":true}" : "{\"erro\":\"Não encontrado\"}");

        } else if ("PUT".equalsIgnoreCase(method)) {
            Map<String, String> body = lerJsonSimples(exchange);
            String nome = body.getOrDefault("nome", "").trim();
            String descricao = body.getOrDefault("descricao", "").trim();

            double preco;
            try {
                preco = Double.parseDouble(body.getOrDefault("preco", "").replace(",", "."));
            } catch (NumberFormatException e) {
                responderJson(exchange, 400, "{\"erro\":\"Preço inválido\"}");
                return;
            }

            if (nome.isBlank()) {
                responderJson(exchange, 400, "{\"erro\":\"Nome obrigatório\"}");
                return;
            }
            if (preco < 0) {
                responderJson(exchange, 400, "{\"erro\":\"Preço não pode ser negativo\"}");
                return;
            }
            if (descricao.isBlank()) {
                responderJson(exchange, 400, "{\"erro\":\"Descrição obrigatória\"}");
                return;
            }

            boolean ok = controller.atualizarPrato(id, nome, preco, descricao);
            responderJson(exchange, ok ? 200 : 404, ok ? "{\"ok\":true}" : "{\"erro\":\"Não encontrado\"}");
        } else {
            responderJson(exchange, 405, "{\"erro\":\"Método não permitido\"}");
        }
    }

    // ================= API: /api/pedidos =================

    private void apiPedidos(HttpExchange exchange) throws IOException {
        if (!exigirAutenticacao(exchange)) return;

        String method = exchange.getRequestMethod();

        if ("GET".equalsIgnoreCase(method)) {
            List<Pedido> pedidos = controller.getPedidos();
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < pedidos.size(); i++) {
                json.append(pedidoParaJson(pedidos.get(i)));
                if (i < pedidos.size() - 1) json.append(",");
            }
            json.append("]");
            responderJson(exchange, 200, json.toString());

        } else if ("POST".equalsIgnoreCase(method)) {
            Pedido pedido = controller.criarPedido();
            responderJson(exchange, 201,
                String.format(Locale.US, "{\"numero\":%d,\"total\":%.2f}", pedido.getNumero(), 0.0));
        } else {
            responderJson(exchange, 405, "{\"erro\":\"Método não permitido\"}");
        }
    }

    // ================= API: /api/pedidos/{numero} =================

    private void apiPedidoPorNumero(HttpExchange exchange) throws IOException {
        if (!exigirAutenticacao(exchange)) return;

        String path = exchange.getRequestURI().getPath();
        String resto = path.substring("/api/pedidos/".length());
        String[] partes = resto.split("/");

        int numero;
        try {
            numero = Integer.parseInt(partes[0]);
        } catch (NumberFormatException e) {
            responderJson(exchange, 400, "{\"erro\":\"Número inválido\"}");
            return;
        }
        if (numero <= 0) {
            responderJson(exchange, 400, "{\"erro\":\"Número inválido\"}");
            return;
        }

        String method = exchange.getRequestMethod();

        if (partes.length == 1 && "GET".equalsIgnoreCase(method)) {
            Pedido pedido = controller.buscarPedidoPorNumero(numero);
            if (pedido == null) {
                responderJson(exchange, 404, "{\"erro\":\"Pedido não encontrado\"}");
            } else {
                responderJson(exchange, 200, pedidoParaJson(pedido));
            }

        } else if (partes.length == 2 && "itens".equals(partes[1]) && "POST".equalsIgnoreCase(method)) {
            Map<String, String> body = lerJsonSimples(exchange);
            int pratoId;
            try {
                pratoId = Integer.parseInt(body.getOrDefault("pratoId", "0"));
            } catch (NumberFormatException e) {
                responderJson(exchange, 400, "{\"erro\":\"pratoId inválido\"}");
                return;
            }
            if (pratoId <= 0) {
                responderJson(exchange, 400, "{\"erro\":\"pratoId inválido\"}");
                return;
            }
            boolean ok = controller.adicionarItemPedido(numero, pratoId);
            responderJson(exchange, ok ? 200 : 400, ok ? "{\"ok\":true}" : "{\"erro\":\"Falha ao adicionar item\"}");

        } else if (partes.length == 2 && "pagar".equals(partes[1]) && "POST".equalsIgnoreCase(method)) {
            boolean ok = controller.pagarPedido(numero);
            responderJson(exchange, ok ? 200 : 404, ok ? "{\"ok\":true}" : "{\"erro\":\"Pedido não encontrado\"}");

        } else {
            responderJson(exchange, 405, "{\"erro\":\"Método ou rota não permitida\"}");
        }
    }

    // ================= API: /api/faturamento =================

    private void apiFaturamento(HttpExchange exchange) throws IOException {
        if (!exigirAutenticacao(exchange)) return;

        if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            double total = controller.calcularFaturamento();
            responderJson(exchange, 200, String.format(Locale.US, "{\"faturamento\":%.2f}", total));
        } else {
            responderJson(exchange, 405, "{\"erro\":\"Método não permitido\"}");
        }
    }

    // ================= API: /api/exportar/pratos (CSV) =================

    private void apiExportarPratosCsv(HttpExchange exchange) throws IOException {
        if (!exigirAutenticacao(exchange)) return;

        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            responderJson(exchange, 405, "{\"erro\":\"Método não permitido\"}");
            return;
        }

        List<Prato> pratos = controller.listarPratos();
        StringBuilder csv = new StringBuilder("id,nome,preco,descricao\n");
        for (Prato p : pratos) {
            csv.append(p.getId()).append(",")
               .append(escaparCsv(p.getNome())).append(",")
               .append(String.format(Locale.US, "%.2f", p.getPreco())).append(",")
               .append(escaparCsv(p.getDescricao())).append("\n");
        }

        byte[] bytes = csv.toString().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "text/csv; charset=UTF-8");
        exchange.getResponseHeaders().add("Content-Disposition", "attachment; filename=\"pratos.csv\"");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private String escaparCsv(String s) {
        if (s == null) return "";
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    // ================= API: RELATÓRIOS =================

    private void apiRelatorioFaturamento(HttpExchange exchange) throws IOException {
        if (!exigirAutenticacao(exchange)) return;

        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            responderJson(exchange, 405, "{\"erro\":\"Método não permitido\"}");
            return;
        }

        Map<String, String> query = lerQueryString(exchange.getRequestURI().getQuery());
        String inicio = query.get("inicio");
        String fim = query.get("fim");

        double total = controller.faturamentoPorPeriodo(inicio, fim);
        responderJson(exchange, 200, String.format(Locale.US, "{\"faturamento\":%.2f}", total));
    }

    private void apiRelatorioMaisVendidos(HttpExchange exchange) throws IOException {
        if (!exigirAutenticacao(exchange)) return;

        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            responderJson(exchange, 405, "{\"erro\":\"Método não permitido\"}");
            return;
        }

        List<Object[]> lista = controller.pratosMaisVendidos();
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < lista.size(); i++) {
            Object[] row = lista.get(i);
            json.append(String.format(Locale.US,
                "{\"nome\":\"%s\",\"quantidade\":%d,\"total\":%.2f}",
                escaparJson((String) row[0]),
                (Integer) row[1],
                (Double) row[2]
            ));
            if (i < lista.size() - 1) json.append(",");
        }
        json.append("]");
        responderJson(exchange, 200, json.toString());
    }

    private void apiRelatorioFaturamentoPorDia(HttpExchange exchange) throws IOException {
        if (!exigirAutenticacao(exchange)) return;

        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            responderJson(exchange, 405, "{\"erro\":\"Método não permitido\"}");
            return;
        }

        List<Object[]> lista = controller.faturamentoPorDia();
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < lista.size(); i++) {
            Object[] row = lista.get(i);
            json.append(String.format(Locale.US,
                "{\"dia\":\"%s\",\"total\":%.2f}",
                escaparJson((String) row[0]),
                (Double) row[1]
            ));
            if (i < lista.size() - 1) json.append(",");
        }
        json.append("]");
        responderJson(exchange, 200, json.toString());
    }

    // ================= API: /api/usuarios =================

    private void apiUsuarios(HttpExchange exchange) throws IOException {
        if (!exigirAutenticacao(exchange)) return;

        String method = exchange.getRequestMethod();

        if ("GET".equalsIgnoreCase(method)) {
            List<PersistenciaSQLite.Usuario> usuarios = controller.listarUsuarios();
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < usuarios.size(); i++) {
                PersistenciaSQLite.Usuario u = usuarios.get(i);
                json.append(String.format(Locale.US,
                    "{\"id\":%d,\"username\":\"%s\"}",
                    u.id,
                    escaparJson(u.username)
                ));
                if (i < usuarios.size() - 1) json.append(",");
            }
            json.append("]");
            responderJson(exchange, 200, json.toString());

        } else if ("POST".equalsIgnoreCase(method)) {
            Map<String, String> body = lerJsonSimples(exchange);
            String username = body.getOrDefault("username", "").trim();
            String senha = body.getOrDefault("senha", "");

            if (username.isBlank() || senha.isBlank()) {
                responderJson(exchange, 400, "{\"erro\":\"Usuário e senha obrigatórios\"}");
                return;
            }
            boolean ok = controller.inserirUsuario(username, senha);
            if (ok) {
                responderJson(exchange, 201, "{\"ok\":true}");
            } else {
                responderJson(exchange, 400, "{\"erro\":\"Não foi possível inserir o usuário (username pode já existir)\"}");
            }
        } else {
            responderJson(exchange, 405, "{\"erro\":\"Método não permitido\"}");
        }
    }

    // ================= API: /api/usuarios/{id} =================

    private void apiUsuarioPorId(HttpExchange exchange) throws IOException {
        if (!exigirAutenticacao(exchange)) return;

        String path = exchange.getRequestURI().getPath();
        String idStr = path.substring("/api/usuarios/".length());
        int id;
        try {
            id = Integer.parseInt(idStr);
        } catch (NumberFormatException e) {
            responderJson(exchange, 400, "{\"erro\":\"ID inválido\"}");
            return;
        }
        if (id <= 0) {
            responderJson(exchange, 400, "{\"erro\":\"ID inválido\"}");
            return;
        }

        String method = exchange.getRequestMethod();

        if ("DELETE".equalsIgnoreCase(method)) {
            boolean ok = controller.deletarUsuario(id);
            responderJson(exchange, ok ? 200 : 404, ok ? "{\"ok\":true}" : "{\"erro\":\"Usuário não encontrado\"}");

        } else if ("PUT".equalsIgnoreCase(method)) {
            Map<String, String> body = lerJsonSimples(exchange);
            String username = body.getOrDefault("username", "").trim();
            String senha = body.getOrDefault("senha", "");

            if (username.isBlank() && senha.isBlank()) {
                responderJson(exchange, 400, "{\"erro\":\"Informe username ou senha para atualizar\"}");
                return;
            }

            boolean ok = true;
            if (!username.isBlank()) {
                ok = controller.atualizarUsernameUsuario(id, username);
            }
            if (ok && !senha.isBlank()) {
                ok = controller.atualizarSenhaUsuario(id, senha);
            }
            responderJson(exchange, ok ? 200 : 400, ok ? "{\"ok\":true}" : "{\"erro\":\"Não foi possível atualizar o usuário\"}");

        } else {
            responderJson(exchange, 405, "{\"erro\":\"Método não permitido\"}");
        }
    }

    // ================= HELPERS =================

    private String pratoParaJson(Prato p) {
        return String.format(
            Locale.US,
            "{\"id\":%d,\"nome\":\"%s\",\"preco\":%.2f,\"descricao\":\"%s\"}",
            p.getId(),
            escaparJson(p.getNome()),
            p.getPreco(),
            escaparJson(p.getDescricao() == null ? "" : p.getDescricao())
        );
    }

    private String pedidoParaJson(Pedido p) {
        StringBuilder itens = new StringBuilder("[");
        List<Prato> listaItens = p.getItens();
        for (int i = 0; i < listaItens.size(); i++) {
            Prato prato = listaItens.get(i);
            itens.append(String.format(Locale.US,
                "{\"id\":%d,\"nome\":\"%s\",\"preco\":%.2f}",
                prato.getId(),
                escaparJson(prato.getNome()),
                prato.getPreco()
            ));
            if (i < listaItens.size() - 1) itens.append(",");
        }
        itens.append("]");

        return String.format(Locale.US,
            "{\"numero\":%d,\"pago\":%s,\"total\":%.2f,\"dataPedido\":\"%s\",\"itens\":%s}",
            p.getNumero(),
            p.isPago() ? "true" : "false",
            p.calcularTotal(),
            escaparJson(p.getDataPedido() == null ? "" : p.getDataPedido()),
            itens.toString()
        );
    }

    private String escaparJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    private void responderJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private Map<String, String> lerJsonSimples(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8).trim();
        Map<String, String> map = new HashMap<>();
        if (body.startsWith("{") && body.endsWith("}")) {
            body = body.substring(1, body.length() - 1);
        }
        StringBuilder atual = new StringBuilder();
        boolean emAspas = false;
        for (int i = 0; i < body.length(); i++) {
            char c = body.charAt(i);
            if (c == '"' && (i == 0 || body.charAt(i - 1) != '\\')) {
                emAspas = !emAspas;
            }
            if (c == ',' && !emAspas) {
                processarPar(atual.toString(), map);
                atual.setLength(0);
            } else {
                atual.append(c);
            }
        }
        if (atual.length() > 0) {
            processarPar(atual.toString(), map);
        }
        return map;
    }

    private void processarPar(String par, Map<String, String> map) {
        String[] kv = par.split(":", 2);
        if (kv.length == 2) {
            String chave = kv[0].trim().replaceAll("^\"|\"$", "");
            String valor = kv[1].trim();
            if (valor.startsWith("\"") && valor.endsWith("\"")) {
                valor = valor.substring(1, valor.length() - 1)
                        .replace("\\\"", "\"")
                        .replace("\\\\", "\\");
            }
            map.put(chave, valor);
        }
    }

    private Map<String, String> lerQueryString(String query) {
        Map<String, String> map = new HashMap<>();
        if (query == null || query.isEmpty()) return map;
        for (String par : query.split("&")) {
            String[] kv = par.split("=", 2);
            if (kv.length == 2) {
                try {
                    map.put(
                        java.net.URLDecoder.decode(kv[0], StandardCharsets.UTF_8),
                        java.net.URLDecoder.decode(kv[1], StandardCharsets.UTF_8)
                    );
                } catch (Exception ignored) {}
            }
        }
        return map;
    }

    private Double parseDoubleOrNull(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            return Double.parseDouble(s.replace(",", "."));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}


