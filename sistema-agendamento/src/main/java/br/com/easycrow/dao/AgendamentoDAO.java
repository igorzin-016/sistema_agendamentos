package br.com.easycrow.dao;

import br.com.easycrow.model.Agendamento;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class AgendamentoDAO {

    private static final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public void salvar(Agendamento ag) {
        String sql = "INSERT INTO agendamentos(cliente_nome, cliente_whatsapp, data_hora_inicio, data_hora_fim, status, tipo_agendamento, cor_lead, tempo_total_minutos) VALUES(?,?,?,?,?,?,?,?)";
        try (Connection conn = ConexaoSQLite.conectar();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, ag.getClienteNome());
            pstmt.setString(2, ag.getClienteWhatsapp());
            pstmt.setString(3, ag.getDataHoraInicio().format(formatter));
            pstmt.setString(4, ag.getDataHoraFim().format(formatter));
            pstmt.setString(5, ag.getStatus());
            pstmt.setString(6, ag.getTipoAgendamento());
            pstmt.setString(7, ag.getCorLead());
            pstmt.setInt(8, ag.getTempoTotalMinutos());
            pstmt.executeUpdate();
        } catch (SQLException e) { System.err.println("Erro ao salvar: " + e.getMessage()); }
    }

    public void atualizar(Agendamento ag) {
        String sql = "UPDATE agendamentos SET cliente_nome = ?, cliente_whatsapp = ?, data_hora_inicio = ?, data_hora_fim = ?, status = ?, tipo_agendamento = ?, cor_lead = ?, tempo_total_minutos = ? WHERE id = ?";
        try (Connection conn = ConexaoSQLite.conectar();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, ag.getClienteNome());
            pstmt.setString(2, ag.getClienteWhatsapp());
            pstmt.setString(3, ag.getDataHoraInicio().format(formatter));
            pstmt.setString(4, ag.getDataHoraFim().format(formatter));
            pstmt.setString(5, ag.getStatus());
            pstmt.setString(6, ag.getTipoAgendamento());
            pstmt.setString(7, ag.getCorLead());
            pstmt.setInt(8, ag.getTempoTotalMinutos());
            pstmt.setInt(9, ag.getId());
            pstmt.executeUpdate();
        } catch (SQLException e) { System.err.println("Erro ao atualizar: " + e.getMessage()); }
    }

    public List<Agendamento> buscarPorPeriodo(LocalDate inicio, LocalDate fim) {
        List<Agendamento> agendamentos = new ArrayList<>();
        // Filtramos para NÃO mostrar Finalizados e Cancelados na grade principal (PONTO 1)
        String sql = "SELECT * FROM agendamentos WHERE DATE(data_hora_inicio) >= ? AND DATE(data_hora_inicio) <= ? " +
                     "AND status NOT IN ('Finalizado', 'Cancelado') ORDER BY data_hora_inicio ASC";
        try (Connection conn = ConexaoSQLite.conectar();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, inicio.toString());
            pstmt.setString(2, fim.toString());
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    agendamentos.add(new Agendamento(
                        rs.getInt("id"), rs.getString("cliente_nome"), rs.getString("cliente_whatsapp"),
                        LocalDateTime.parse(rs.getString("data_hora_inicio"), formatter),
                        LocalDateTime.parse(rs.getString("data_hora_fim"), formatter),
                        rs.getString("status"), rs.getString("tipo_agendamento"), rs.getString("cor_lead"),
                        rs.getInt("tempo_total_minutos")
                    ));
                }
            }
        } catch (SQLException e) { System.err.println("Erro ao buscar por período: " + e.getMessage()); }
        return agendamentos;
    }

    public List<Agendamento> buscarHistorico() {
        List<Agendamento> agendamentos = new ArrayList<>();
        String sql = "SELECT * FROM agendamentos WHERE status = 'Finalizado' ORDER BY data_hora_inicio DESC";
        try (Connection conn = ConexaoSQLite.conectar();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                agendamentos.add(new Agendamento(
                    rs.getInt("id"), rs.getString("cliente_nome"), rs.getString("cliente_whatsapp"),
                    LocalDateTime.parse(rs.getString("data_hora_inicio"), formatter),
                    LocalDateTime.parse(rs.getString("data_hora_fim"), formatter),
                    rs.getString("status"), rs.getString("tipo_agendamento"), rs.getString("cor_lead"),
                    rs.getInt("tempo_total_minutos")
                ));
            }
        } catch (SQLException e) { System.err.println("Erro ao buscar histórico: " + e.getMessage()); }
        return agendamentos;
    }

    // --- PARTE 2: RADAR DE DISPONIBILIDADE (CORRIGIDO) ---
    public List<String> buscarBarbeirosLivres(LocalDateTime inicio, LocalDateTime fim) {
        List<String> livres = new ArrayList<>();
        // Query utiliza NOT IN com subconsulta para remover barbeiros com agendamentos sobrepostos
        // Regra de Sobreposição: (data_hora_inicio < novoFim) AND (data_hora_fim > novoInicio)
        String sql = "SELECT nome FROM barbeiros WHERE nome NOT IN (" +
                     "SELECT SUBSTR(tipo_agendamento, 1, INSTR(tipo_agendamento, ' (') - 1) FROM agendamentos " +
                     "WHERE status NOT IN ('Cancelado', 'Finalizado') " +
                     "AND (data_hora_inicio < ? AND data_hora_fim > ?))";

        try (Connection conn = ConexaoSQLite.conectar();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            // Parâmetros formatados para o padrão do SQLite (ISO-8601)
            pstmt.setString(1, fim.format(formatter));
            pstmt.setString(2, inicio.format(formatter));
            
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    livres.add(rs.getString("nome"));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erro no Radar de Disponibilidade: " + e.getMessage());
        }
        return livres;
    }

    public boolean existeConflito(String nomeBarbeiro, LocalDateTime novoInicio, LocalDateTime novoFim) {
        String sql = "SELECT COUNT(*) FROM agendamentos WHERE tipo_agendamento LIKE ? || ' %' AND status NOT IN ('Cancelado', 'Finalizado') AND (data_hora_inicio < ? AND data_hora_fim > ?)";
        try (Connection conn = ConexaoSQLite.conectar();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, nomeBarbeiro);
            pstmt.setString(2, novoFim.format(formatter));
            pstmt.setString(3, novoInicio.format(formatter));
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    public List<Agendamento> buscarPorDia(LocalDate data) { return buscarPorPeriodo(data, data); }

    public void atualizarStatus(int id, String novoStatus) {
        String sql = "UPDATE agendamentos SET status = ? WHERE id = ?";
        try (Connection conn = ConexaoSQLite.conectar();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, novoStatus);
            pstmt.setInt(2, id);
            pstmt.executeUpdate();
        } catch (SQLException e) { System.out.println(e.getMessage()); }
    }

    public void deletar(int id) {
        String sql = "DELETE FROM agendamentos WHERE id = ?";
        try (Connection conn = ConexaoSQLite.conectar();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            pstmt.executeUpdate();
        } catch (SQLException e) { System.err.println("Erro ao deletar: " + e.getMessage()); }
    }
}
