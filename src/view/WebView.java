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
import java.util.Map;
import model.Prato;
import java.util.Locale;

public class WebView {
    private final RestauranteController controller;
    private final Path webDir = Paths.get("web").toAbsolutePath().normalize();

    public WebView(RestauranteController controller) {
        this.controller = controller;
    }

    public void iniciar() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        server.createContext("/", this::servirEstatico);
        server.createContext("/api/pratos", this::apiPratos);
        server.createContext("/api/pratos/", this::apiPratoPorId);

        server.setExecutor(null);
        server.start();
        System.out.println("Servidor web rodando em http://localhost:8080");
    }

    // ================= ARQUIVOS ESTÁTICOS (HTML/CSS/JS) =================
    // ================= ARQUIVOS ESTÁTICOS (HTML/CSS/JS) =================

    private void servirEstatico(HttpExchange exchange) throws IOException {
        try {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/") || path.isEmpty()) {
                path = "/index.html";
            }

            // Evita path traversal (../)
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
  

    // ================= API: GET /api/pratos | POST /api/pratos =================

    private void apiPratos(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();

        if ("GET".equalsIgnoreCase(method)) {
            List<Prato> pratos = controller.listarPratos();
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < pratos.size(); i++) {
                Prato p = pratos.get(i);
                json.append(pratoParaJson(p));
                if (i < pratos.size() - 1) json.append(",");
            }
            json.append("]");
            responderJson(exchange, 200, json.toString());

        } else if ("POST".equalsIgnoreCase(method)) {
            Map<String, String> body = lerJsonSimples(exchange);
            String nome = body.getOrDefault("nome", "");
            double preco = 0;
            try {
                preco = Double.parseDouble(body.getOrDefault("preco", "0").replace(",", "."));
            } catch (NumberFormatException ignored) {}
            String descricao = body.getOrDefault("descricao", "");

            if (nome.isBlank()) {
                responderJson(exchange, 400, "{\"erro\":\"Nome obrigatório\"}");
                return;
            }

            controller.inserirPrato(nome, preco, descricao);
            responderJson(exchange, 201, "{\"ok\":true}");
        } else {
            responderJson(exchange, 405, "{\"erro\":\"Método não permitido\"}");
        }
    }

    // ================= API: /api/pratos/{id} (PUT / DELETE) =================

    private void apiPratoPorId(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String idStr = path.substring("/api/pratos/".length());
        int id;
        try {
            id = Integer.parseInt(idStr);
        } catch (NumberFormatException e) {
            responderJson(exchange, 400, "{\"erro\":\"ID inválido\"}");
            return;
        }

        String method = exchange.getRequestMethod();

        if ("DELETE".equalsIgnoreCase(method)) {
            boolean ok = controller.deletarPrato(id);
            responderJson(exchange, ok ? 200 : 404, ok ? "{\"ok\":true}" : "{\"erro\":\"Não encontrado\"}");

        } else if ("PUT".equalsIgnoreCase(method)) {
            Map<String, String> body = lerJsonSimples(exchange);
            String nome = body.getOrDefault("nome", "");
            double preco = 0;
            try {
                preco = Double.parseDouble(body.getOrDefault("preco", "0").replace(",", "."));
            } catch (NumberFormatException ignored) {}
            String descricao = body.getOrDefault("descricao", "");

            boolean ok = controller.atualizarPrato(id, nome, preco, descricao);
            responderJson(exchange, ok ? 200 : 404, ok ? "{\"ok\":true}" : "{\"erro\":\"Não encontrado\"}");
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

       private String escaparJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")   // primeiro: escapa barras invertidas
                .replace("\"", "\\\"")   // depois: escapa aspas duplas
                .replace("\n", "\\n")    // quebras de linha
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

    // Leitor simples de JSON plano {"nome":"...","preco":"...","descricao":"..."}
    private Map<String, String> lerJsonSimples(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8).trim();
        Map<String, String> map = new HashMap<>();
        if (body.startsWith("{") && body.endsWith("}")) {
            body = body.substring(1, body.length() - 1);
        }
        // Divide por vírgula fora de aspas (simples, suficiente para objetos planos)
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
}
