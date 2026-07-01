package br.com.easycrow.controller;

import br.com.easycrow.App;
import br.com.easycrow.dao.AgendamentoDAO;
import br.com.easycrow.dao.BarbeiroDAO;
import br.com.easycrow.dao.ConexaoSQLite;
import br.com.easycrow.model.Agendamento;
import br.com.easycrow.model.Barbeiro;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

public class GradeController {

    public static double PRECO_CORTE;
    public static double PRECO_BARBA;
    public static double PRECO_SOBRANCELHA;
    public static String TEXTO_REENGAJAMENTO;

    @FXML private BorderPane painelPrincipal;
    @FXML private VBox painelAgenda;
    @FXML private TabPane tabPaneBarbeiros;
    @FXML private Button btnRadar;

    private AgendamentoDAO agendamentoDAO;
    private BarbeiroDAO barbeiroDAO;
    
    private ObservableList<Agendamento> agendadosList = FXCollections.observableArrayList();
    private ObservableList<Agendamento> ativosList = FXCollections.observableArrayList();

    private String barbeiroFiltro = null; 
    private LocalDate dataInicioAtual = LocalDate.now();
    private LocalDate dataFimAtual = LocalDate.now();
    
    private HistoricoController historicoController; // Referência para o PONTO 2

    private static final Map<String, Integer> DURACAO_SERVICOS = new HashMap<>();
    static {
        DURACAO_SERVICOS.put("Corte", 40);
        DURACAO_SERVICOS.put("Barba", 20);
        DURACAO_SERVICOS.put("Cabelo + Barba", 60);
    }

    private final ObservableList<String> horariosMock = FXCollections.observableArrayList(
        "09:00", "09:30", "10:00", "10:30", "11:00", "11:30", "13:00", "13:30",
        "14:00", "14:30", "15:00", "15:30", "16:00", "16:30", "17:00", "17:30"
    );

    public GradeController() {
        this.agendamentoDAO = new AgendamentoDAO();
        this.barbeiroDAO = new BarbeiroDAO();
    }

    @FXML
    public void initialize() {
        carregarConfiguracoes();
        configurarAbas(); 
        onFiltroHoje(null); 
        painelPrincipal.setCenter(painelAgenda);
    }

    private void carregarConfiguracoes() {
        PRECO_CORTE = Double.parseDouble(buscarConfig_2("preco_corte", "40.00"));
        PRECO_BARBA = Double.parseDouble(buscarConfig_2("preco_barba", "25.00"));
        PRECO_SOBRANCELHA = Double.parseDouble(buscarConfig_2("preco_sobrancelha", "15.00"));
        TEXTO_REENGAJAMENTO = buscarConfig_2("texto_reengajamento", "");
    }

    private String buscarConfig_2(String chave, String padrao) {
        String sql = "SELECT valor FROM configuracoes WHERE chave = ?";
        try (Connection conn = ConexaoSQLite.conectar();
            PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, chave);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) return rs.getString("valor");
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return padrao;
    }

    // --- LÓGICA DE ABAS DINÂMICAS E ATUALIZAÇÃO SOB DEMANDA (PONTO 1 E 2) ---
    private void configurarAbas() {
        tabPaneBarbeiros.getTabs().clear();
        
        // Aba Visão Geral
        Tab tabGeral = new Tab("Visão Geral");
        tabGeral.setContent(criarEstruturaListas());
        tabPaneBarbeiros.getTabs().add(tabGeral);
        
        // Abas dos Barbeiros (Ordenadas por ID - PONTO 1)
        List<Barbeiro> barbeiros = barbeiroDAO.buscarTodos();
        for (Barbeiro b : barbeiros) {
            Tab tabB = new Tab(b.getNome());
            tabB.setContent(criarEstruturaListas());
            tabPaneBarbeiros.getTabs().add(tabB);
        }
        
        // Aba Histórico (PONTO 2)
        Tab tabHistorico = new Tab("Histórico");
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("view/Historico.fxml"));
            tabHistorico.setContent(loader.load());
            historicoController = loader.getController();
        } catch (IOException e) { e.printStackTrace(); }
        tabPaneBarbeiros.getTabs().add(tabHistorico);

        // ChangeListener (PONTO 2)
        tabPaneBarbeiros.getSelectionModel().selectedItemProperty().addListener((obs, oldTab, newTab) -> {
            if (newTab != null) {
                String nome = newTab.getText();
                if (nome.equals("Histórico")) {
                    barbeiroFiltro = null;
                    if (historicoController != null) historicoController.carregarHistorico();
                } else {
                    barbeiroFiltro = nome.equals("Visão Geral") ? null : nome;
                    recarregarDadosAtuais();
                }
            }
        });
    }

    // --- BOTÃO DE SINCRONIZAÇÃO GERAL (PONTO 3) ---
    @FXML
    void onSincronizar(ActionEvent event) {
        carregarConfiguracoes();
        configurarAbas(); // Reconstrói abas e limpa duplicatas
        recarregarDadosAtuais();
    }

    private Node criarEstruturaListas() {
        ListView<Agendamento> lvAgendados = new ListView<>(agendadosList);
        ListView<Agendamento> lvAtivos = new ListView<>(ativosList);
        setupListView(lvAgendados); setupListView(lvAtivos);
        VBox v1 = new VBox(10, new Label("AGENDADOS"), lvAgendados);
        VBox v2 = new VBox(10, new Label("NA CADEIRA (EM ANDAMENTO)"), lvAtivos);
        VBox.setVgrow(lvAgendados, Priority.ALWAYS); VBox.setVgrow(lvAtivos, Priority.ALWAYS);
        HBox.setHgrow(v1, Priority.ALWAYS); HBox.setHgrow(v2, Priority.ALWAYS);
        HBox root = new HBox(20, v1, v2); root.setPadding(new Insets(10, 0, 0, 0));
        return root;
    }

    private void setupListView(ListView<Agendamento> listView) {
        listView.getStyleClass().add("edge-to-edge");
        listView.setCellFactory(param -> new ListCell<Agendamento>() {
            @Override
            protected void updateItem(Agendamento agendamento, boolean empty) {
                super.updateItem(agendamento, empty);
                if (empty || agendamento == null) { setGraphic(null); } else {
                    try {
                        FXMLLoader fxmlLoader = new FXMLLoader(App.class.getResource("view/CardAgendamento.fxml"));
                        Node node = fxmlLoader.load();
                        CardAgendamentoController controller = fxmlLoader.getController();
                        controller.setData(agendamento);
                        controller.getBtnConfirmar().setOnAction(e -> { agendamentoDAO.atualizarStatus(agendamento.getId(), "Em Andamento"); recarregarDadosAtuais(); });
                        controller.getBtnFinalizar().setOnAction(e -> { agendamentoDAO.atualizarStatus(agendamento.getId(), "Finalizado"); recarregarDadosAtuais(); });
                        controller.getBtnCancelar().setOnAction(e -> { agendamentoDAO.atualizarStatus(agendamento.getId(), "Cancelado"); recarregarDadosAtuais(); });
                        controller.getBtnEditar().setOnAction(e -> abrirDialogAgendamento(agendamento));
                        controller.getBtnExcluir().setOnAction(e -> {
                            Alert c = new Alert(Alert.AlertType.CONFIRMATION, "Excluir?", ButtonType.YES, ButtonType.NO);
                            c.showAndWait().ifPresent(r -> { if (r == ButtonType.YES) { agendamentoDAO.deletar(agendamento.getId()); recarregarDadosAtuais(); } });
                        });
                        setGraphic(node);
                    } catch (IOException e) { e.printStackTrace(); }
                }
            }
        });
    }

    private void carregarAgendamentos(LocalDate inicio, LocalDate fim) {
        this.dataInicioAtual = inicio; this.dataFimAtual = fim;
        List<Agendamento> todos = agendamentoDAO.buscarPorPeriodo(inicio, fim);
        agendadosList.clear(); ativosList.clear();
        for (Agendamento ag : todos) {
            if (barbeiroFiltro != null && !ag.getTipoAgendamento().contains(barbeiroFiltro)) continue;
            if ("Agendado".equals(ag.getStatus())) agendadosList.add(ag);
            else ativosList.add(ag);
        }
    }

    private void recarregarDadosAtuais() { carregarAgendamentos(dataInicioAtual, dataFimAtual); }

    @FXML void onFiltroHoje(ActionEvent event) { carregarAgendamentos(LocalDate.now(), LocalDate.now()); }
    @FXML void onFiltroSemana(ActionEvent event) { carregarAgendamentos(LocalDate.now(), LocalDate.now().plusDays(7)); }
    @FXML void onFiltroMes(ActionEvent event) { 
        LocalDate h = LocalDate.now();
        carregarAgendamentos(h.with(TemporalAdjusters.firstDayOfMonth()), h.with(TemporalAdjusters.lastDayOfMonth())); 
    }

    @FXML void onNovoAgendamento(ActionEvent event) { abrirDialogAgendamento(null); }

    private void abrirDialogAgendamento(Agendamento agExistente) {
        Dialog<Agendamento> dialog = new Dialog<>();
        dialog.setTitle(agExistente == null ? "Novo Agendamento" : "Editar Agendamento");
        ButtonType salvarBtnType = new ButtonType("Salvar", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(salvarBtnType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10); grid.setVgap(10); grid.setPadding(new Insets(20));

        CheckBox cbMarcarNaHora = new CheckBox("Marcar na Hora");
        DatePicker datePicker = new DatePicker(LocalDate.now());
        ComboBox<String> timeCombo = new ComboBox<>(horariosMock);
        TextField nomeField = new TextField();
        TextField whatsappField = new TextField();
        formatarWhatsappField(whatsappField);
        ComboBox<String> serviceCombo = new ComboBox<>(FXCollections.observableArrayList(DURACAO_SERVICOS.keySet()));
        ComboBox<String> barberCombo = new ComboBox<>(FXCollections.observableArrayList(barbeiroDAO.buscarTodosNomes()));
        CheckBox cbSobrancelha = new CheckBox("Sobrancelha (+15 min)");
        ColorPicker colorPicker = new ColorPicker(Color.web("#3B82F6"));

        cbMarcarNaHora.selectedProperty().addListener((obs, ov, nv) -> { datePicker.setDisable(nv); timeCombo.setDisable(nv); });

        if (agExistente != null) {
            nomeField.setText(agExistente.getClienteNome());
            whatsappField.setText(agExistente.getClienteWhatsapp().replace("55", ""));
            datePicker.setValue(agExistente.getDataHoraInicio().toLocalDate());
            timeCombo.setValue(agExistente.getDataHoraInicio().format(DateTimeFormatter.ofPattern("HH:mm")));
            barberCombo.setValue(agExistente.getTipoAgendamento().split(" \\+")[0]);
            if (agExistente.getTipoAgendamento().contains("Sobrancelha")) cbSobrancelha.setSelected(true);
            for (String s : DURACAO_SERVICOS.keySet()) if (agExistente.getTipoAgendamento().contains(s)) serviceCombo.setValue(s);
            if (agExistente.getCorLead() != null) colorPicker.setValue(Color.web(agExistente.getCorLead()));
        } else if (barbeiroFiltro != null) { barberCombo.setValue(barbeiroFiltro); }

        grid.add(new Label("Opções:"), 0, 0); grid.add(cbMarcarNaHora, 1, 0);
        grid.add(new Label("Data:"), 0, 1); grid.add(datePicker, 1, 1);
        grid.add(new Label("Horário:"), 0, 2); grid.add(timeCombo, 1, 2);
        grid.add(new Label("Nome:"), 0, 3); grid.add(nomeField, 1, 3);
        grid.add(new Label("WhatsApp:"), 0, 4); grid.add(whatsappField, 1, 4);
        grid.add(new Label("Serviço:"), 0, 5); grid.add(serviceCombo, 1, 5);
        grid.add(new Label("Barbeiro:"), 0, 6); grid.add(barberCombo, 1, 6);
        grid.add(cbSobrancelha, 1, 7);
        grid.add(new Label("Cor:"), 0, 8); grid.add(colorPicker, 1, 8);

        dialog.getDialogPane().setContent(grid);

        final Button btnSalvar = (Button) dialog.getDialogPane().lookupButton(salvarBtnType);
        btnSalvar.addEventFilter(ActionEvent.ACTION, event -> {
            if (nomeField.getText().trim().isEmpty() || whatsappField.getText().length() < 14 || serviceCombo.getValue() == null || barberCombo.getValue() == null) {
                new Alert(Alert.AlertType.ERROR, "Campos obrigatórios!").showAndWait();
                event.consume();
                return;
            }
            if (!cbMarcarNaHora.isSelected()) {
                if (timeCombo.getValue() == null) { new Alert(Alert.AlertType.ERROR, "Selecione o horário.").showAndWait(); event.consume(); return; }
                LocalDateTime inicio = LocalDateTime.of(datePicker.getValue(), LocalTime.parse(timeCombo.getValue()));
                if (inicio.isBefore(LocalDateTime.now().minusMinutes(1))) { new Alert(Alert.AlertType.ERROR, "Horário já passou!").showAndWait(); event.consume(); return; }
                
                int dur = DURACAO_SERVICOS.getOrDefault(serviceCombo.getValue(), 30) + (cbSobrancelha.isSelected() ? 15 : 0);
                if (agExistente == null && agendamentoDAO.existeConflito(barberCombo.getValue(), inicio, inicio.plusMinutes(dur))) {
                    new Alert(Alert.AlertType.WARNING, "Barbeiro ocupado!").showAndWait();
                    event.consume();
                }
            }
        });

        dialog.setResultConverter(db -> {
            if (db == salvarBtnType) {
                LocalDateTime inicio = cbMarcarNaHora.isSelected() ? LocalDateTime.now() : LocalDateTime.of(datePicker.getValue(), LocalTime.parse(timeCombo.getValue()));
                int dur = DURACAO_SERVICOS.getOrDefault(serviceCombo.getValue(), 30) + (cbSobrancelha.isSelected() ? 15 : 0);
                String tel = "55" + whatsappField.getText().replaceAll("[^\\d]", "");
                String serv = barberCombo.getValue() + " (" + serviceCombo.getValue() + (cbSobrancelha.isSelected() ? " + Sobrancelha" : "") + ")";
                String cor = String.format("#%02X%02X%02X", (int)(colorPicker.getValue().getRed()*255), (int)(colorPicker.getValue().getGreen()*255), (int)(colorPicker.getValue().getBlue()*255));
                
                if (agExistente != null) {
                    agExistente.setClienteNome(nomeField.getText()); agExistente.setClienteWhatsapp(tel);
                    agExistente.setDataHoraInicio(inicio); agExistente.setDataHoraFim(inicio.plusMinutes(dur));
                    agExistente.setTipoAgendamento(serv); agExistente.setCorLead(cor);
                    agExistente.setTempoTotalMinutos(dur);
                    return agExistente;
                }
                return new Agendamento(nomeField.getText(), tel, inicio, inicio.plusMinutes(dur), cbMarcarNaHora.isSelected() ? "Em Andamento" : "Agendado", serv, cor, dur);
            }
            return null;
        });

        dialog.showAndWait().ifPresent(ag -> {
            if (ag.getId() != -1) agendamentoDAO.atualizar(ag); else agendamentoDAO.salvar(ag);
            recarregarDadosAtuais();
        });
    }

    @FXML
    void onRadarDisponibilidade(ActionEvent event) {
        Dialog<Void> radarDialog = new Dialog<>();
        radarDialog.setTitle("Radar de Horários Livres");
        radarDialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        GridPane grid = new GridPane(); grid.setHgap(10); grid.setVgap(10); grid.setPadding(new Insets(20));
        DatePicker dp = new DatePicker(LocalDate.now()); ComboBox<String> timeC = new ComboBox<>(horariosMock); ComboBox<String> servC = new ComboBox<>(FXCollections.observableArrayList(DURACAO_SERVICOS.keySet()));
        Button btnBuscar = new Button("🔍 Buscar Barbeiros Livres"); ListView<String> lvResultados = new ListView<>(); lvResultados.setPrefHeight(150);
        grid.add(new Label("Data:"), 0, 0); grid.add(dp, 1, 0); grid.add(new Label("Hora:"), 0, 1); grid.add(timeC, 1, 1); grid.add(new Label("Serviço:"), 0, 2); grid.add(servC, 1, 2); grid.add(btnBuscar, 1, 3); grid.add(new Label("Disponíveis:"), 0, 4); grid.add(lvResultados, 1, 4);
        radarDialog.getDialogPane().setContent(grid);
        btnBuscar.setOnAction(e -> {
            if (dp.getValue() == null || timeC.getValue() == null || servC.getValue() == null) return;
            LocalDateTime inicioBusca = LocalDateTime.of(dp.getValue(), LocalTime.parse(timeC.getValue()));
            if (inicioBusca.isBefore(LocalDateTime.now().minusMinutes(1))) { new Alert(Alert.AlertType.WARNING, "Horário Inválido").showAndWait(); return; }
            int duracao = DURACAO_SERVICOS.getOrDefault(servC.getValue(), 30);
            List<String> livres = agendamentoDAO.buscarBarbeirosLivres(inicioBusca, inicioBusca.plusMinutes(duracao));
            lvResultados.setItems(FXCollections.observableArrayList(livres));
            if (livres.isEmpty()) lvResultados.setPlaceholder(new Label("Nenhum barbeiro livre."));
        });
        radarDialog.showAndWait();
    }

    private void formatarWhatsappField(TextField tf) {
        UnaryOperator<TextFormatter.Change> filter = c -> { if (c.getControlNewText().matches("[()\\d\\s-]*") && c.getControlNewText().length() <= 15) return c; return null; };
        tf.setTextFormatter(new TextFormatter<>(filter));
        tf.textProperty().addListener((obs, ot, nt) -> {
            Platform.runLater(() -> {
                String u = nt.replaceAll("[^\\d]", ""); StringBuilder f = new StringBuilder();
                if (u.length() > 0) f.append("(").append(u.substring(0, Math.min(2, u.length())));
                if (u.length() > 2) f.append(") ").append(u.substring(2, Math.min(7, u.length())));
                if (u.length() > 7) f.append("-").append(u.substring(7, Math.min(11, u.length())));
                if (!f.toString().equals(tf.getText())) { tf.setText(f.toString()); tf.positionCaret(f.length()); }
            });
        });
    }

    @FXML void onEnviarLembretes(ActionEvent event) { System.out.println("Enviando..."); }
    @FXML void onMenuAgenda(ActionEvent event) { painelPrincipal.setCenter(painelAgenda); recarregarDadosAtuais(); }
    @FXML void onMenuBarbeiros(ActionEvent event) { carregarPainel("view/Barbeiros.fxml"); }
    @FXML void onMenuConfiguracoes(ActionEvent event) { carregarPainel("view/Configuracoes.fxml"); }
    @FXML void onMenuHistorico(ActionEvent event) { carregarPainel("view/Historico.fxml"); }
    private void carregarPainel(String fxmlPath) { try { FXMLLoader fxmlLoader = new FXMLLoader(App.class.getResource(fxmlPath)); painelPrincipal.setCenter(fxmlLoader.load()); } catch (IOException e) { e.printStackTrace(); } }
}
