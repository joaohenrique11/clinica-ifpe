package com.clinica.ui;

import com.clinica.dao.ConsultaDao;
import com.clinica.model.Consulta;
import com.clinica.model.UsuarioLogado;
import com.clinica.util.Fmt;
import com.clinica.util.Sessao;
import java.sql.SQLException;
import javafx.collections.FXCollections;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.geometry.Insets;

/** Página principal. Os botões mudam conforme o tipo de usuário (recepcionista ou médico). */
public class HomeView extends VBox {
    private final Navegador nav;
    private final UsuarioLogado usuario = Sessao.usuario();
    private final ConsultaDao dao = new ConsultaDao();
    private final TableView<Consulta> tabela = Ui.tabela("Nenhuma consulta agendada.");
    private final Button btnAcessar = Ui.botao("Acessar consulta", "btn-primary", this::acessar);
    private final Button btnEditar = Ui.botao("Editar consulta", "btn-secondary", this::editar);
    private final Button btnCancelar = Ui.botao("Cancelar consulta", "btn-danger", this::cancelar);

    public HomeView(Navegador nav) {
        this.nav = nav;
        setSpacing(16);
        setPadding(new Insets(20));

        Label ola = Ui.titulo("Olá, " + usuario.nome());
        Label papel = Ui.subtitulo(usuario.isMedico()
                ? "Médico(a) — " + usuario.especialidade() + " · CRM " + usuario.crm()
                : "Recepção — agendamento e cadastros");

        // Ações rápidas (RF02–RF06)
        FlowPane acoes = new FlowPane(10, 10);
        if (usuario.isAtendente()) {
            acoes.getChildren().add(Ui.botao("＋ Nova consulta", "btn-primary",
                    () -> nav.ir(new NovaConsultaView(nav, null), "Nova consulta")));
        }
        acoes.getChildren().add(Ui.botao("Histórico de consultas", "btn-secondary",
                () -> nav.ir(new HistoricoConsultasView(nav), "Histórico de consultas")));
        acoes.getChildren().add(Ui.botao("Histórico de usuários", "btn-secondary",
                () -> nav.ir(new HistoricoUsuariosView(nav), "Histórico de usuários")));
        if (usuario.isMedico()) {
            acoes.getChildren().add(Ui.botao("Atualizar agenda", "btn-secondary",
                    () -> nav.ir(new AgendaMedicaView(), "Atualizar agenda")));
        }

        Label lista = new Label(usuario.isMedico() ? "Minhas consultas agendadas" : "Consultas agendadas");
        lista.getStyleClass().add("secao");

        tabela.getColumns().add(Ui.coluna("Nº", c -> String.valueOf(c.id()), 50));
        tabela.getColumns().add(Ui.coluna("Data", c -> Fmt.data(c.data()), 90));
        tabela.getColumns().add(Ui.coluna("Horário", c -> Fmt.hora(c.inicio()), 70));
        tabela.getColumns().add(Ui.coluna("Paciente", Consulta::pacienteNome, 180));
        if (usuario.isAtendente()) tabela.getColumns().add(Ui.coluna("Médico", Consulta::medicoNome, 160));
        tabela.getColumns().add(Ui.coluna("Especialidade", Consulta::especialidade, 130));
        tabela.getColumns().add(Ui.coluna("Sala", Consulta::consultorioSala, 80));
        tabela.setMinHeight(200);

        FlowPane acoesLinha = new FlowPane(10, 10);
        if (usuario.isMedico()) acoesLinha.getChildren().add(btnAcessar);
        if (usuario.isAtendente()) acoesLinha.getChildren().addAll(btnEditar, btnCancelar);
        acoesLinha.getChildren().add(Ui.botao("Atualizar lista", "btn-secondary", this::carregar));
        tabela.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            btnAcessar.setDisable(b == null);
            btnEditar.setDisable(b == null);
            btnCancelar.setDisable(b == null);
        });
        btnAcessar.setDisable(true);
        btnEditar.setDisable(true);
        btnCancelar.setDisable(true);
        tabela.setRowFactory(tv -> {
            javafx.scene.control.TableRow<Consulta> row = new javafx.scene.control.TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty() && usuario.isMedico()) acessar();
            });
            return row;
        });

        getChildren().addAll(ola, papel, acoes, lista, tabela, acoesLinha);
        carregar();
    }

    private void carregar() {
        try {
            tabela.setItems(FXCollections.observableArrayList(dao.agendadas(usuario.isMedico() ? usuario.crm() : null)));
        } catch (SQLException e) {
            Ui.erro(e);
        }
    }

    private Consulta selecionada() { return tabela.getSelectionModel().getSelectedItem(); }

    private void acessar() {
        Consulta c = selecionada();
        if (c != null) nav.ir(new ProntuarioView(nav, c.id()), "Prontuário #" + c.id());
    }

    private void editar() {
        Consulta c = selecionada();
        if (c != null) nav.ir(new NovaConsultaView(nav, c), "Editar consulta #" + c.id());
    }

    private void cancelar() {
        Consulta c = selecionada();
        if (c == null) return;
        if (!Ui.confirmar("Cancelar a consulta #" + c.id() + " de " + c.pacienteNome() + " em "
                + Fmt.data(c.data()) + " às " + Fmt.hora(c.inicio()) + "?")) return;
        try {
            if (dao.cancelar(c.id())) Ui.info("Consulta cancelada. O horário voltou a ficar disponível.");
            else Ui.aviso("Esta consulta não está mais agendada.");
            carregar();
        } catch (SQLException e) {
            Ui.erro(e);
        }
    }
}
