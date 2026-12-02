package com.clinica.ui;

import com.clinica.dao.AtendenteDao;
import com.clinica.dao.MedicoDao;
import com.clinica.dao.PacienteDao;
import com.clinica.dao.PessoaDao;
import com.clinica.dao.UsuarioDao;
import com.clinica.model.Pessoa;
import com.clinica.model.UsuarioResumo;
import com.clinica.util.Validacao;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Histórico de usuários cadastrados: pesquisa com filtros; Enter dispara a busca no banco. */
public class HistoricoUsuariosView extends VBox {
    private final Navegador nav;
    private final UsuarioDao dao = new UsuarioDao();
    private final TextField busca = new TextField();
    private final ToggleButton btnFiltro = new ToggleButton("⛃ Filtros");
    private final ComboBox<String> cbTipo = new ComboBox<>(FXCollections.observableArrayList(
            "Todos", "Paciente", "Recepcionista", "Médico"));
    private final ComboBox<String> cbEspecialidade = new ComboBox<>();
    private final TextField tfId = new TextField();
    private final TableView<UsuarioResumo> tabela = Ui.tabela("Nenhum usuário encontrado. Ajuste a busca e pressione Enter.");

    public HistoricoUsuariosView(Navegador nav) {
        this.nav = nav;
        setSpacing(14);
        setPadding(new Insets(20));

        busca.setPromptText("Pesquisar por nome de usuário e pressione Enter…");
        busca.setOnAction(e -> pesquisar());
        HBox.setHgrow(busca, Priority.ALWAYS);
        Button btnBuscar = Ui.botao("Buscar", "btn-primary", this::pesquisar);
        HBox linhaBusca = new HBox(8, busca, btnFiltro, btnBuscar);

        cbTipo.setValue("Todos");
        cbEspecialidade.setPromptText("Todas as especialidades");
        tfId.setPromptText("CPF ou CRM");
        tfId.setOnAction(e -> pesquisar());
        cbTipo.setOnAction(e -> pesquisar());
        cbEspecialidade.setOnAction(e -> pesquisar());
        try {
            List<String> esp = new ArrayList<>(new MedicoDao().especialidades(false));
            cbEspecialidade.setItems(FXCollections.observableArrayList(esp));
        } catch (SQLException e) {
            Ui.erro(e);
        }
        FlowPane filtros = Ui.fluxo();
        filtros.getChildren().addAll(
                Ui.campo("Tipo de usuário", cbTipo),
                Ui.campo("Especialidade do médico", cbEspecialidade),
                Ui.campo("ID do usuário", tfId),
                Ui.botao("Limpar filtros", "btn-secondary", this::limpar));
        VBox painelFiltros = Ui.card(filtros);
        painelFiltros.visibleProperty().bind(btnFiltro.selectedProperty());
        painelFiltros.managedProperty().bind(btnFiltro.selectedProperty());

        tabela.getColumns().add(Ui.coluna("Tipo", UsuarioResumo::tipoRotulo, 110));
        tabela.getColumns().add(Ui.coluna("ID", UsuarioResumo::id, 110));
        tabela.getColumns().add(Ui.coluna("Nome", UsuarioResumo::nome, 220));
        tabela.getColumns().add(Ui.coluna("CPF", u -> Validacao.formatarCpf(u.cpf()), 120));
        tabela.getColumns().add(Ui.coluna("Especialidade", UsuarioResumo::especialidade, 140));
        tabela.getColumns().add(Ui.coluna("Situação", u -> u.ativo() ? "Ativo" : "Inativo", 80));
        tabela.setMinHeight(240);
        tabela.setRowFactory(tv -> {
            TableRow<UsuarioResumo> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) detalhes(row.getItem());
            });
            return row;
        });

        Button btnDetalhes = Ui.botao("Ver informações", "btn-secondary", () -> {
            UsuarioResumo u = tabela.getSelectionModel().getSelectedItem();
            if (u == null) Ui.aviso("Selecione um usuário na tabela.");
            else detalhes(u);
        });

        getChildren().addAll(Ui.titulo("Histórico de usuários cadastrados"), linhaBusca, painelFiltros, tabela, btnDetalhes);
        pesquisar();
    }

    private void limpar() {
        busca.clear();
        cbTipo.setOnAction(null);
        cbEspecialidade.setOnAction(null);
        cbTipo.setValue("Todos");
        cbEspecialidade.setValue(null);
        tfId.clear();
        cbTipo.setOnAction(e -> pesquisar());
        cbEspecialidade.setOnAction(e -> pesquisar());
        pesquisar();
    }

    private void pesquisar() {
        String tipo = switch (cbTipo.getValue() == null ? "Todos" : cbTipo.getValue()) {
            case "Paciente" -> "PACIENTE";
            case "Recepcionista" -> "ATENDENTE";
            case "Médico" -> "MEDICO";
            default -> null;
        };
        try {
            tabela.setItems(FXCollections.observableArrayList(
                    dao.buscar(busca.getText(), tipo, cbEspecialidade.getValue(), tfId.getText())));
        } catch (SQLException e) {
            Ui.erro(e);
        }
    }

    /** Abre uma janela separada com todas as informações do usuário. */
    private void detalhes(UsuarioResumo u) {
        try {
            PessoaDao pd = switch (u.tipo()) {
                case "PACIENTE" -> new PacienteDao();
                case "MEDICO" -> new MedicoDao();
                default -> new AtendenteDao();
            };
            Pessoa p = pd.buscarPorId(u.id());
            if (p == null) {
                Ui.aviso("Cadastro não encontrado.");
                return;
            }
            Ui.janelaDetalhes(nav.janela(), p.nome, Detalhes.pessoa(p));
        } catch (SQLException e) {
            Ui.erro(e);
        }
    }
}
