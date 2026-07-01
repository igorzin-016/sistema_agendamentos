package br.com.easycrow.controller;

import br.com.easycrow.App;
import br.com.easycrow.dao.BarbeiroDAO;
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
import javafx.scene.layout.GridPane;

import java.io.IOException;
import java.util.List;
import java.util.function.UnaryOperator;

public class BarbeirosController {

    @FXML private TextField nomeBarbeiroField;
    @FXML private TextField telefoneBarbeiroField;
    @FXML private Button btnCadastrarBarbeiro;
    @FXML private ListView<Barbeiro> listViewBarbeiros;

    private ObservableList<Barbeiro> barbeirosList;
    private BarbeiroDAO barbeiroDAO;

    public BarbeirosController() {
        this.barbeiroDAO = new BarbeiroDAO();
        this.barbeirosList = FXCollections.observableArrayList();
    }

    @FXML
    public void initialize() {
        formatarWhatsappField(telefoneBarbeiroField);
        setupListView();
        recarregarLista();
    }

    private void setupListView() {
        listViewBarbeiros.setItems(barbeirosList);
        listViewBarbeiros.setCellFactory(param -> new ListCell<Barbeiro>() {
            @Override
            protected void updateItem(Barbeiro barbeiro, boolean empty) {
                super.updateItem(barbeiro, empty);
                if (empty || barbeiro == null) {
                    setGraphic(null);
                } else {
                    try {
                        FXMLLoader fxmlLoader = new FXMLLoader(App.class.getResource("view/CardBarbeiro.fxml"));
                        Node graphicNode = fxmlLoader.load();
                        CardBarbeiroController cardController = fxmlLoader.getController();
                        cardController.setData(barbeiro);

                        // Ações CRUD
                        cardController.getBtnEditar().setOnAction(e -> abrirDialogEdicao(barbeiro));
                        cardController.getBtnExcluir().setOnAction(e -> {
                            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Deseja excluir o barbeiro " + barbeiro.getNome() + "?", ButtonType.YES, ButtonType.NO);
                            confirm.showAndWait().ifPresent(response -> {
                                if (response == ButtonType.YES) {
                                    barbeiroDAO.deletar(barbeiro.getId());
                                    recarregarLista();
                                }
                            });
                        });

                        setGraphic(graphicNode);
                    } catch (IOException e) { e.printStackTrace(); }
                }
            }
        });
    }

    private void recarregarLista() {
        barbeirosList.setAll(barbeiroDAO.buscarTodos());
    }

    @FXML
    void onCadastrarBarbeiro(ActionEvent event) {
        String nome = nomeBarbeiroField.getText();
        String telefone = telefoneBarbeiroField.getText();

        if (nome == null || nome.trim().isEmpty() || telefone.trim().length() < 14) {
            new Alert(Alert.AlertType.ERROR, "Nome e Telefone são obrigatórios!").showAndWait();
            return;
        }

        String telLimpo = "55" + telefone.replaceAll("[^\\d]", "");
        barbeiroDAO.salvar(new Barbeiro(nome, telLimpo));
        
        recarregarLista();
        nomeBarbeiroField.clear();
        telefoneBarbeiroField.clear();
    }

    private void abrirDialogEdicao(Barbeiro b) {
        Dialog<Barbeiro> dialog = new Dialog<>();
        dialog.setTitle("Editar Barbeiro");
        ButtonType salvarBtn = new ButtonType("Salvar", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(salvarBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10); grid.setVgap(10); grid.setPadding(new Insets(20));
        
        TextField txtNome = new TextField(b.getNome());
        TextField txtTel = new TextField(b.getTelefone().replace("55", ""));
        formatarWhatsappField(txtTel);

        grid.add(new Label("Nome:"), 0, 0); grid.add(txtNome, 1, 0);
        grid.add(new Label("Telefone:"), 0, 1); grid.add(txtTel, 1, 1);
        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn == salvarBtn) {
                b.setNome(txtNome.getText());
                b.setTelefone("55" + txtTel.getText().replaceAll("[^\\d]", ""));
                return b;
            }
            return null;
        });

        dialog.showAndWait().ifPresent(editado -> {
            barbeiroDAO.atualizar(editado);
            recarregarLista();
        });
    }

    private void formatarWhatsappField(TextField textField) {
        UnaryOperator<TextFormatter.Change> filter = change -> {
            String newText = change.getControlNewText();
            if (newText.matches("[()\\d\\s-]*") && newText.length() <= 15) return change;
            return null;
        };
        textField.setTextFormatter(new TextFormatter<>(filter));
        textField.textProperty().addListener((obs, oldText, newText) -> {
            Platform.runLater(() -> {
                String unformatted = newText.replaceAll("[^\\d]", "");
                StringBuilder formatted = new StringBuilder();
                if (unformatted.length() > 0) formatted.append("(").append(unformatted.substring(0, Math.min(2, unformatted.length())));
                if (unformatted.length() > 2) formatted.append(") ").append(unformatted.substring(2, Math.min(7, unformatted.length())));
                if (unformatted.length() > 7) formatted.append("-").append(unformatted.substring(7, Math.min(11, unformatted.length())));
                if (!formatted.toString().equals(textField.getText())) {
                    textField.setText(formatted.toString());
                    textField.positionCaret(formatted.length());
                }
            });
        });
    }
}
