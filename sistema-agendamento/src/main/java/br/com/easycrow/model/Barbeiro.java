package br.com.easycrow.model;

public class Barbeiro {
    private int id;
    private String nome;
    private String telefone;

    public Barbeiro(int id, String nome, String telefone) {
        this.id = id;
        this.nome = nome;
        this.telefone = telefone;
    }

    public Barbeiro(String nome, String telefone) {
        this(-1, nome, telefone);
    }

    // Getters e Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }

    @Override
    public String toString() { return nome; }
}
