package br.com.easycrow.controller;

import br.com.easycrow.dao.ConexaoSQLite;
import br.com.easycrow.model.Agendamento;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

import java.awt.Desktop;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;

public class CardAgendamentoController {

    @FXML private HBox cardContainer;
    @FXML private Label lblHorario;
    @FXML private Label lblBarbeiro;
    @FXML private Label lblClienteNome;
    @FXML private Label lblClienteWhatsapp;
    @FXML private Label lblTempo;
    
    @FXML private Button btnConfirmar;
    @FXML private Button btnFinalizar;
    @FXML private Button btnWhatsapp;
    @FXML private Button btnEditar;
    @FXML private Button btnExcluir;
    @FXML private Button btnCancelar;

    private Agendamento agendamento;

    public void setData(Agendamento agendamento) {
        this.agendamento = agendamento;

        DateTimeFormatter customFormatter = DateTimeFormatter.ofPattern("dd/MM HH:mm");
        lblHorario.setText(agendamento.getDataHoraInicio().format(customFormatter));
        
        lblBarbeiro.setText(agendamento.getTipoAgendamento());
        lblClienteNome.setText(agendamento.getClienteNome());
        lblClienteWhatsapp.setText(formatarWhatsappVisual(agendamento.getClienteWhatsapp()));
        lblTempo.setText("⏱ " + agendamento.getTempoTotalMinutos() + " min");

        configurarBotoesPorStatus(agendamento.getStatus());
        
        // --- APLICAÇÃO DA COR DO LEAD (PONTO 1) ---
        if (agendamento.getCorLead() != null && !agendamento.getCorLead().isEmpty()) {
            cardContainer.setStyle("-fx-border-color: " + agendamento.getCorLead() + ";");
        } else {
            aplicarEstiloStatusPadrao(agendamento.getStatus());
        }

        btnWhatsapp.setOnAction(e -> dispararWhatsApp());
    }

    private void aplicarEstiloStatusPadrao(String status) {
        cardContainer.getStyleClass().removeAll("status-agendado", "status-confirmado", "status-cancelado");
        switch (status) {
            case "Agendado": cardContainer.getStyleClass().add("status-agendado"); break;
            case "Em Andamento":
            case "Confirmado": cardContainer.getStyleClass().add("status-confirmado"); break;
            case "Cancelado": cardContainer.getStyleClass().add("status-cancelado"); break;
        }
    }

    private void dispararWhatsApp() {
        try {
            String textoPadrao = buscarConfig("texto_reengajamento");
            String mensagem = textoPadrao.replace("[Nome]", agendamento.getClienteNome());
            String url = "https://wa.me/" + agendamento.getClienteWhatsapp() + "?text=" + URLEncoder.encode(mensagem, StandardCharsets.UTF_8.toString());
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI(url));
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    private String buscarConfig(String chave) {
        String sql = "SELECT valor FROM configuracoes WHERE chave = ?";
        try (Connection conn = ConexaoSQLite.conectar();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, chave);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) return rs.getString("valor");
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return "";
    }

    private String formatarWhatsappVisual(String tel) {
        if (tel.length() == 13) return "(" + tel.substring(2, 4) + ") " + tel.substring(4, 9) + "-" + tel.substring(9);
        return tel;
    }

    private void configurarBotoesPorStatus(String status) {
        btnConfirmar.setVisible(false); btnConfirmar.setManaged(false);
        btnFinalizar.setVisible(false); btnFinalizar.setManaged(false);
        btnCancelar.setVisible(false); btnCancelar.setManaged(false);
        if ("Agendado".equals(status)) {
            btnConfirmar.setVisible(true); btnConfirmar.setManaged(true);
            btnCancelar.setVisible(true); btnCancelar.setManaged(true);
        } else if ("Em Andamento".equals(status) || "Confirmado".equals(status)) {
            btnFinalizar.setVisible(true); btnFinalizar.setManaged(true);
        }
    }

    public Button getBtnConfirmar() { return btnConfirmar; }
    public Button getBtnFinalizar() { return btnFinalizar; }
    public Button getBtnEditar() { return btnEditar; }
    public Button getBtnExcluir() { return btnExcluir; }
    public Button getBtnCancelar() { return btnCancelar; }
}
