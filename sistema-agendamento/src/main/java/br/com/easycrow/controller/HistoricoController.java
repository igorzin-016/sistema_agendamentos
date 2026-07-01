package br.com.easycrow.controller;

import br.com.easycrow.dao.AgendamentoDAO;
import br.com.easycrow.model.Agendamento;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;

import java.time.format.DateTimeFormatter;
import java.util.List;

public class HistoricoController {

    @FXML private TableView<Agendamento> tableHistorico;
    @FXML private TableColumn<Agendamento, String> colData;
    @FXML private TableColumn<Agendamento, String> colBarbeiro;
    @FXML private TableColumn<Agendamento, String> colCliente;
    @FXML private TableColumn<Agendamento, String> colServicos;
    @FXML private TableColumn<Agendamento, String> colValor;

    private AgendamentoDAO agendamentoDAO;

    public HistoricoController() {
        this.agendamentoDAO = new AgendamentoDAO();
    }

    @FXML
    public void initialize() {
        configurarColunas();
        carregarHistorico();
    }

    private void configurarColunas() {
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

        colData.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getDataHoraInicio().format(dtf)));
        colCliente.setCellValueFactory(new PropertyValueFactory<>("clienteNome"));
        
        colBarbeiro.setCellValueFactory(data -> {
            String desc = data.getValue().getTipoAgendamento();
            return new SimpleStringProperty(desc.contains(" (") ? desc.split(" \\(")[0] : desc);
        });

        colServicos.setCellValueFactory(data -> {
            String desc = data.getValue().getTipoAgendamento();
            if (desc.contains("(")) {
                return new SimpleStringProperty(desc.substring(desc.indexOf("(") + 1, desc.lastIndexOf(")")));
            }
            return new SimpleStringProperty(desc);
        });

        colValor.setCellValueFactory(data -> {
            double total = 0;
            String desc = data.getValue().getTipoAgendamento();
            if (desc.contains("Corte")) total += GradeController.PRECO_CORTE;
            if (desc.contains("Barba")) total += GradeController.PRECO_BARBA;
            if (desc.contains("Sobrancelha")) total += GradeController.PRECO_SOBRANCELHA;
            if (total == 0) total = GradeController.PRECO_CORTE;
            return new SimpleStringProperty(String.format("R$ %.2f", total));
        });
    }

    public void carregarHistorico() {
        List<Agendamento> lista = agendamentoDAO.buscarHistorico();
        tableHistorico.setItems(FXCollections.observableArrayList(lista));
    }
}
