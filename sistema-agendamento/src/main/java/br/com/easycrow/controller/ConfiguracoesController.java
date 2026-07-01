package br.com.easycrow.controller;

import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import br.com.easycrow.dao.AgendamentoDAO;
import br.com.easycrow.dao.ConexaoSQLite;
import br.com.easycrow.model.Agendamento;
import javafx.application.Application;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class ConfiguracoesController {

    @FXML private Label lblFaturamento;
    @FXML private TextField txtPrecoCorte;
    @FXML private TextField txtPrecoBarba;
    @FXML private TextField txtPrecoSobrancelha;
    @FXML private ToggleButton btnModoEscuro;
    @FXML private TextArea txtAreaMensagem;

    private AgendamentoDAO agendamentoDAO;

    public ConfiguracoesController() {
        this.agendamentoDAO = new AgendamentoDAO();
    }

    @FXML
    public void initialize() {
        carregarDados();
        
        // Sincroniza o botão de tema
        String currentStyle = Application.getUserAgentStylesheet();
        if (currentStyle != null && currentStyle.contains("primer-dark")) {
            btnModoEscuro.setSelected(true);
            btnModoEscuro.setText("Ativado");
        }
    }

    private void carregarDados() {
        txtAreaMensagem.setText(buscarConfiguracao("texto_reengajamento"));
        txtPrecoCorte.setText(buscarConfiguracao("preco_corte"));
        txtPrecoBarba.setText(buscarConfiguracao("preco_barba"));
        txtPrecoSobrancelha.setText(buscarConfiguracao("preco_sobrancelha"));
        atualizarFaturamento();
    }

    private void atualizarFaturamento() {
        // PONTO 4: Faturamento Dinâmico usando valores atuais
        double pCorte = Double.parseDouble(txtPrecoCorte.getText());
        double pBarba = Double.parseDouble(txtPrecoBarba.getText());
        double pSobrancelha = Double.parseDouble(txtPrecoSobrancelha.getText());

        double faturamento = agendamentoDAO.buscarPorDia(LocalDate.now()).stream()
                .filter(ag -> "Finalizado".equals(ag.getStatus()))
                .mapToDouble(ag -> {
                    double total = 0;
                    String desc = ag.getTipoAgendamento(); // No MVP usamos o nome do barbeiro/serviço aqui
                    // Como o MVP está simplificado, vamos basear no conteúdo do texto por enquanto
                    if (desc.contains("Corte")) total += pCorte;
                    if (desc.contains("Barba")) total += pBarba;
                    if (desc.contains("Sobrancelha")) total += pSobrancelha;
                    
                    // Se estiver vazio (fallback), assume corte
                    return total == 0 ? pCorte : total;
                }).sum();
        lblFaturamento.setText(String.format("R$ %.2f", faturamento));
    }

    @FXML
    void onSalvarConfiguracoes(ActionEvent event) {
        try {
            salvarConfiguracao("texto_reengajamento", txtAreaMensagem.getText());
            salvarConfiguracao("preco_corte", txtPrecoCorte.getText());
            salvarConfiguracao("preco_barba", txtPrecoBarba.getText());
            salvarConfiguracao("preco_sobrancelha", txtPrecoSobrancelha.getText());

            // Força o GradeController a atualizar suas variáveis estáticas
            GradeController.PRECO_CORTE = Double.parseDouble(txtPrecoCorte.getText());
            GradeController.PRECO_BARBA = Double.parseDouble(txtPrecoBarba.getText());
            GradeController.PRECO_SOBRANCELHA = Double.parseDouble(txtPrecoSobrancelha.getText());
            GradeController.TEXTO_REENGAJAMENTO = txtAreaMensagem.getText();

            atualizarFaturamento();
            new Alert(Alert.AlertType.INFORMATION, "Configurações salvas com sucesso!").showAndWait();
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, "Erro ao salvar: Verifique os valores numéricos.").showAndWait();
        }
    }

    private String buscarConfiguracao(String chave) {
        String sql = "SELECT valor FROM configuracoes WHERE chave = ?";
        try (Connection conn = ConexaoSQLite.conectar();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, chave);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) return rs.getString("valor");
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return "0.00";
    }

    private void salvarConfiguracao(String chave, String valor) {
        String sql = "UPDATE configuracoes SET valor = ? WHERE chave = ?";
        try (Connection conn = ConexaoSQLite.conectar();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, valor);
            pstmt.setString(2, chave);
            pstmt.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    @FXML
    void onToggleTema(ActionEvent event) {
        if (btnModoEscuro.isSelected()) {
            Application.setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());
            btnModoEscuro.setText("Ativado");
        } else {
            Application.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
            btnModoEscuro.setText("Desativado");
        }
    }
}
