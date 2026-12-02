package com.clinica;

import com.clinica.dao.Database;
import com.clinica.ui.LoginView;
import com.clinica.ui.Shell;
import com.clinica.ui.Ui;
import com.clinica.util.Sessao;
import javafx.application.Application;
import javafx.application.HostServices;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class App extends Application {
    private static HostServices hostServices;

    public static HostServices hostServices() { return hostServices; }

    @Override
    public void start(Stage stage) {
        hostServices = getHostServices();
        Scene scene = new Scene(new StackPane(), 1180, 760);
        scene.getStylesheets().add(App.class.getResource("/css/style.css").toExternalForm());
        stage.setTitle("Clínica — Agendamento e Prontuário");
        stage.setMinWidth(380);
        stage.setMinHeight(560);
        stage.setScene(scene);
        stage.show();
        iniciar(scene);
    }

    private void iniciar(Scene scene) {
        try {
            Database.inicializar();
            mostrarLogin(scene);
        } catch (Exception e) {
            e.printStackTrace();
            scene.setRoot(telaErroBanco(scene, e));
        }
    }

    private void mostrarLogin(Scene scene) {
        scene.setRoot(new LoginView(usuario -> {
            Sessao.entrar(usuario);
            scene.setRoot(new Shell(() -> {
                Sessao.sair();
                mostrarLogin(scene);
            }));
        }));
    }

    private VBox telaErroBanco(Scene scene, Exception e) {
        Label titulo = new Label("Não foi possível conectar ao banco de dados");
        titulo.getStyleClass().add("titulo");
        Label detalhe = new Label(Ui.mensagem(e)
                + "\n\nVerifique se o MySQL está em execução e ajuste usuário/senha em "
                + "src/main/resources/application.properties (ou crie um application.properties na pasta do projeto).");
        detalhe.setWrapText(true);
        Button tentar = Ui.botao("Tentar novamente", "btn-primary", () -> iniciar(scene));
        VBox card = new VBox(14, titulo, detalhe, tentar);
        card.getStyleClass().add("card");
        card.setMaxWidth(560);
        card.setPadding(new Insets(24));
        VBox raiz = new VBox(card);
        raiz.setAlignment(Pos.CENTER);
        raiz.setPadding(new Insets(20));
        raiz.getStyleClass().add("fundo");
        return raiz;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
