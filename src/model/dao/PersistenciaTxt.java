package model.dao;

import model.Pedido;
import model.Prato;
import java.io.*;
import java.util.ArrayList;
import java.util.List;

public class PersistenciaTxt {
    private static final String ARQUIVO_PEDIDOS = "pedidos.txt";

    // Salva todos os pedidos no arquivo (sobrescreve)
    public static void salvarPedidos(List<Pedido> pedidos) {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(ARQUIVO_PEDIDOS))) {
            for (Pedido p : pedidos) {
                // Formato: numero|pago|nomePrato1,preco1|nomePrato2,preco2...
                StringBuilder linha = new StringBuilder();
                linha.append(p.getNumero()).append("|");
                linha.append(p.isPago() ? "1" : "0").append("|");
                for (Prato prato : p.getItens()) {
                    linha.append(prato.getNome()).append(",")
                         .append(prato.getPreco()).append(";");
                }
                bw.write(linha.toString());
                bw.newLine();
            }
            System.out.println("Pedidos salvos em " + ARQUIVO_PEDIDOS);
        } catch (IOException e) {
            System.err.println("Erro ao salvar: " + e.getMessage());
        }
    }

    // Carrega pedidos do arquivo
    public static List<Pedido> carregarPedidos() {
        List<Pedido> pedidos = new ArrayList<>();
        File arquivo = new File(ARQUIVO_PEDIDOS);
        if (!arquivo.exists()) return pedidos;

        try (BufferedReader br = new BufferedReader(new FileReader(arquivo))) {
            String linha;
            while ((linha = br.readLine()) != null) {
                String[] partes = linha.split("\\|");
                if (partes.length < 2) continue;

                int numero = Integer.parseInt(partes[0]);
                boolean pago = partes[1].equals("1");
                Pedido pedido = new Pedido(numero);

                if (partes.length > 2 && !partes[2].isEmpty()) {
                    String[] itens = partes[2].split(";");
                    for (String item : itens) {
                        String[] dados = item.split(",");
                        if (dados.length == 2) {
                            Prato prato = new Prato(dados[0],
                                Double.parseDouble(dados[1]), "");
                            pedido.adicionarItem(prato);
                        }
                    }
                }
                if (pago) pedido.pagar();
                pedidos.add(pedido);
            }
        } catch (IOException | NumberFormatException e) {
            System.err.println("Erro ao carregar: " + e.getMessage());
        }
        return pedidos;
    }
}
