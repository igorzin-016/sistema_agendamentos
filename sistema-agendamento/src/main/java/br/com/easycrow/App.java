package br.com.easycrow;

import atlantafx.base.theme.PrimerLight;
import br.com.easycrow.dao.ConexaoSQLite;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * JavaFX App
 */
public class App extends Application {

    private static Scene scene;

    @Override
    public void start(Stage stage) throws IOException {
        // Aplica o tema PrimerLight do AtlantaFX
        Application.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());

        scene = new Scene(loadFXML("view/GradeHorarios"), 800, 600);
        stage.setTitle("EasyCrow - Agendamentos");
        stage.setScene(scene);
        stage.show();
    }

    static void setRoot(String fxml) throws IOException {
        scene.setRoot(loadFXML(fxml));
    }

    private static Parent loadFXML(String fxml) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(App.class.getResource(fxml + ".fxml"));
        return fxmlLoader.load();
    }

    public static void main(String[] args) {
        // Inicializa o banco de dados e cria as tabelas necessárias
        ConexaoSQLite.inicializarBanco();
        launch();
    }

}
