package com.clinica.ui;

import com.clinica.dao.UsuarioDao;
import com.clinica.model.UsuarioLogado;
import java.util.function.Consumer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** Tela de acesso: o sistema identifica se o usuário é recepcionista ou médico. */
public class LoginView extends StackPane {
    private final TextField cpf = new TextField();
    private final PasswordField senha = new PasswordField();
    private final Label mensagem = new Label();

    public LoginView(Consumer<UsuarioLogado> aoEntrar) {
        getStyleClass().add("fundo");
        setPadding(new Insets(20));

        Label marca = new Label("🏥  Clínica");
        marca.getStyleClass().add("marca-grande");
        Label sub = Ui.subtitulo("Acesse com seu CPF e senha");

        cpf.setPromptText("000.000.000-00");
        senha.setPromptText("Senha");
        mensagem.getStyleClass().add("texto-erro");
        mensagem.setWrapText(true);
        mensagem.setManaged(false);
        mensagem.setVisible(false);

        Button entrar = new Button("Entrar");
        entrar.getStyleClass().add("btn-primary");
        entrar.setMaxWidth(Double.MAX_VALUE);
        entrar.setDefaultButton(true);
        entrar.setOnAction(e -> {
            try {
                UsuarioLogado u = new UsuarioDao().autenticar(cpf.getText(), senha.getText());
                aoEntrar.accept(u);
            } catch (UsuarioDao.AutenticacaoException ex) {
                mostrarErro(ex.getMessage());
            } catch (Exception ex) {
                ex.printStackTrace();
                mostrarErro(Ui.mensagem(ex));
            }
        });

        VBox card = new VBox(12, marca, sub, Ui.campo("CPF", cpf), Ui.campo("Senha", senha), mensagem, entrar);
        card.getStyleClass().add("card");
        card.setMaxWidth(400);
        card.setMaxHeight(VBox.USE_PREF_SIZE);
        card.setPadding(new Insets(28));
        card.setAlignment(Pos.CENTER_LEFT);
        getChildren().add(card);
    }

    private void mostrarErro(String m) {
        mensagem.setText(m);
        mensagem.setManaged(true);
        mensagem.setVisible(true);
        senha.clear();
    }
}
