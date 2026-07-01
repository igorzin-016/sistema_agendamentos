package br.com.easycrow.controller;

import br.com.easycrow.model.Barbeiro;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

public class CardBarbeiroController {

    @FXML private HBox cardContainer;
    @FXML private Label lblNome;
    @FXML private Label lblTelefone;
    @FXML private Button btnEditar;
    @FXML private Button btnExcluir;

    private Barbeiro barbeiro;

    public void setData(Barbeiro barbeiro) {
        this.barbeiro = barbeiro;
        lblNome.setText(barbeiro.getNome());
        lblTelefone.setText(barbeiro.getTelefone());
    }

    public Button getBtnEditar() { return btnEditar; }
    public Button getBtnExcluir() { return btnExcluir; }
}
