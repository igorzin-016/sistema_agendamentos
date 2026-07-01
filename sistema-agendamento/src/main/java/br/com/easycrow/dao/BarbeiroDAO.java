package br.com.easycrow.dao;

import br.com.easycrow.model.Barbeiro;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class BarbeiroDAO {

    public void salvar(Barbeiro barbeiro) {
        String sql = "INSERT INTO barbeiros(nome, telefone) VALUES(?,?)";
        try (Connection conn = ConexaoSQLite.conectar();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, barbeiro.getNome());
            pstmt.setString(2, barbeiro.getTelefone());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Erro ao salvar barbeiro: " + e.getMessage());
        }
    }

    public void atualizar(Barbeiro barbeiro) {
        String sql = "UPDATE barbeiros SET nome = ?, telefone = ? WHERE id = ?";
        try (Connection conn = ConexaoSQLite.conectar();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, barbeiro.getNome());
            pstmt.setString(2, barbeiro.getTelefone());
            pstmt.setInt(3, barbeiro.getId());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Erro ao atualizar barbeiro: " + e.getMessage());
        }
    }

    public void deletar(int id) {
        String sql = "DELETE FROM barbeiros WHERE id = ?";
        try (Connection conn = ConexaoSQLite.conectar();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Erro ao deletar barbeiro: " + e.getMessage());
        }
    }

    public List<Barbeiro> buscarTodos() {
        List<Barbeiro> barbeiros = new ArrayList<>();
        String sql = "SELECT * FROM barbeiros ORDER BY id ASC";
        try (Connection conn = ConexaoSQLite.conectar();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                barbeiros.add(new Barbeiro(
                    rs.getInt("id"),
                    rs.getString("nome"),
                    rs.getString("telefone")
                ));
            }
        } catch (SQLException e) {
            System.err.println("Erro ao buscar barbeiros: " + e.getMessage());
        }
        return barbeiros;
    }

    public List<String> buscarTodosNomes() {
        List<String> nomes = new ArrayList<>();
        for (Barbeiro b : buscarTodos()) {
            nomes.add(b.getNome());
        }
        return nomes;
    }
}
