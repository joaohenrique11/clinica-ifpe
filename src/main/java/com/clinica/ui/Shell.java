package com.clinica.ui;

import com.clinica.model.UsuarioLogado;
import com.clinica.util.Sessao;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/**
 * Estrutura principal após o login. Responsiva: em janelas largas mostra um menu lateral;
 * em janelas estreitas (tablet/janela pequena) troca por um menu "hambúrguer" no topo.
 */
public class Shell extends BorderPane implements Navegador {
    private static final double LIMIAR_COMPACTO = 900;

    private record Item(String texto, Supplier<Node> criar) {}

    private final List<Item> itens = new ArrayList<>();
    private final List<Button> botoes = new ArrayList<>();
    private final VBox lateral = new VBox(6);
    private final MenuButton menuCompacto = new MenuButton("☰");
    private final Label lbTitulo = new Label();
    private final Label lbUsuario = new Label();
    private final StackPane conteudo = new StackPane();
    private boolean compacto;

    public Shell(Runnable aoSair) {
        UsuarioLogado u = Sessao.usuario();
        montarItens(u);

        // Menu lateral
        Label marca = new Label("🏥 Clínica");
        marca.getStyleClass().add("marca");
        lateral.getChildren().add(marca);
        lateral.getStyleClass().add("lateral");
        lateral.setPrefWidth(230);
        lateral.setMinWidth(230);
        for (Item item : itens) {
            Button b = new Button(item.texto());
            b.getStyleClass().add("nav-button");
            b.setMaxWidth(Double.MAX_VALUE);
            b.setOnAction(e -> abrir(item));
            botoes.add(b);
            lateral.getChildren().add(b);

            MenuItem mi = new MenuItem(item.texto());
            mi.setOnAction(e -> abrir(item));
            menuCompacto.getItems().add(mi);
        }

        // Barra superior
        menuCompacto.getStyleClass().add("menu-compacto");
        lbTitulo.getStyleClass().add("titulo-barra");
        lbUsuario.setText(u.nome() + " · " + u.rotuloTipo());
        lbUsuario.getStyleClass().add("usuario-barra");
        Region espaco = new Region();
        HBox.setHgrow(espaco, Priority.ALWAYS);
        Button sair = Ui.botao("Sair", "btn-secondary", () -> {
            if (Ui.confirmar("Deseja sair do sistema?")) aoSair.run();
        });
        HBox topo = new HBox(10, menuCompacto, lbTitulo, espaco, lbUsuario, sair);
        topo.setAlignment(Pos.CENTER_LEFT);
        topo.getStyleClass().add("topbar");

        setTop(topo);
        setCenter(conteudo);
        conteudo.getStyleClass().add("fundo");

        widthProperty().addListener((o, antigo, novo) -> ajustar(novo.doubleValue()));
        ajustar(1200);
        irHome();
    }

    private void montarItens(UsuarioLogado u) {
        itens.add(new Item("Início", () -> new HomeView(this)));
        if (u.isAtendente()) itens.add(new Item("Nova consulta", () -> new NovaConsultaView(this, null)));
        itens.add(new Item("Histórico de consultas", () -> new HistoricoConsultasView(this)));
        itens.add(new Item("Histórico de usuários", () -> new HistoricoUsuariosView(this)));
        if (u.isMedico()) itens.add(new Item("Atualizar agenda", AgendaMedicaView::new));
        if (u.isAtendente()) {
            itens.add(new Item("Pacientes", () -> new CadastroPessoaView(com.clinica.model.TipoPessoa.PACIENTE)));
            itens.add(new Item("Médicos", () -> new CadastroPessoaView(com.clinica.model.TipoPessoa.MEDICO)));
            itens.add(new Item("Recepcionistas", () -> new CadastroPessoaView(com.clinica.model.TipoPessoa.ATENDENTE)));
        }
    }

    /** Alterna entre menu lateral (largo) e menu hambúrguer (estreito). */
    private void ajustar(double largura) {
        boolean novoCompacto = largura < LIMIAR_COMPACTO;
        setLeft(novoCompacto ? null : lateral);
        menuCompacto.setVisible(novoCompacto);
        menuCompacto.setManaged(novoCompacto);
        boolean mostrarUsuario = largura >= 640;
        lbUsuario.setVisible(mostrarUsuario);
        lbUsuario.setManaged(mostrarUsuario);
        compacto = novoCompacto;
    }

    public boolean isCompacto() { return compacto; }

    private void abrir(Item item) {
        try {
            ir(item.criar().get(), item.texto());
        } catch (RuntimeException e) {
            Ui.erro(e);
        }
    }

    @Override
    public void ir(Node view, String titulo) {
        conteudo.getChildren().setAll(view);
        lbTitulo.setText(titulo);
        for (int i = 0; i < itens.size(); i++) {
            Button b = botoes.get(i);
            b.getStyleClass().remove("ativo");
            if (itens.get(i).texto().equals(titulo)) b.getStyleClass().add("ativo");
        }
    }

    @Override
    public void irHome() {
        abrir(itens.get(0));
    }

    @Override
    public Window janela() {
        return getScene() == null ? null : getScene().getWindow();
    }
}
