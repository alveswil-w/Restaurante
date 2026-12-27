package model;

public class Prato {
    private int id;
    private String nome;
    private double preco;
    private String descricao;

    public Prato(String nome, double preco, String descricao) {
        validar(nome, preco, descricao);
        this.nome = nome.trim();
        this.preco = preco;
        this.descricao = descricao.trim();
    }

    public Prato(int id, String nome, double preco, String descricao) {
        if (id < 0) {
            throw new IllegalArgumentException("ID não pode ser negativo.");
        }
        validar(nome, preco, descricao);
        this.id = id;
        this.nome = nome.trim();
        this.preco = preco;
        this.descricao = descricao.trim();
    }

    private static void validar(String nome, double preco, String descricao) {
        if (nome == null || nome.trim().isEmpty()) {
            throw new IllegalArgumentException("O nome do prato não pode ser vazio.");
        }
        if (nome.trim().length() > 100) {
            throw new IllegalArgumentException("O nome do prato não pode exceder 100 caracteres.");
        }
        if (preco < 0) {
            throw new IllegalArgumentException("O preço não pode ser negativo.");
        }
        if (Double.isNaN(preco) || Double.isInfinite(preco)) {
            throw new IllegalArgumentException("Preço inválido.");
        }
        if (descricao == null || descricao.trim().isEmpty()) {
            throw new IllegalArgumentException("A descrição não pode ser vazia.");
        }
        if (descricao.trim().length() > 255) {
            throw new IllegalArgumentException("A descrição não pode exceder 255 caracteres.");
        }
    }

    public int getId() { return id; }

    public void setId(int id) {
        if (id < 0) {
            throw new IllegalArgumentException("ID não pode ser negativo.");
        }
        this.id = id;
    }

    public String getNome() { return nome; }

    public void setNome(String nome) {
        validar(nome, this.preco, this.descricao);
        this.nome = nome.trim();
    }

    public double getPreco() { return preco; }

    public void setPreco(double preco) {
        validar(this.nome, preco, this.descricao);
        this.preco = preco;
    }

    public String getDescricao() { return descricao; }

    public void setDescricao(String descricao) {
        validar(this.nome, this.preco, descricao);
        this.descricao = descricao.trim();
    }

    @Override
    public String toString() {
        return String.format("[%d] \"%-20s\" R$ %.2f - %s", id, nome, preco, descricao);
    }
}