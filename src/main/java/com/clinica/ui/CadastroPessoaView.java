package com.clinica.ui;

import com.clinica.dao.AtendenteDao;
import com.clinica.dao.MedicoDao;
import com.clinica.dao.PacienteDao;
import com.clinica.dao.PessoaDao;
import com.clinica.model.Pessoa;
import com.clinica.model.TipoPessoa;
import com.clinica.util.Fmt;
import com.clinica.util.Sessao;
import com.clinica.util.Validacao;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Cadastro (listar, buscar, novo, editar, inativar) de pacientes, médicos e recepcionistas.
 * Uma única tela parametrizada pelo {@link TipoPessoa}.
 */
public class CadastroPessoaView extends StackPane {
    private static final List<String> GENEROS = List.of("Feminino", "Masculino", "Outro", "Prefiro não informar");

    private final TipoPessoa tipo;
    private final PessoaDao dao;

    // --- modo lista
    private final TextField busca = new TextField();
    private final CheckBox chkInativos = new CheckBox("Mostrar inativos");
    private final TableView<Pessoa> tabela = Ui.tabela("Nenhum cadastro encontrado.");
    private final Button btnEditar = Ui.botao("Editar dados cadastrais", "btn-primary", this::editar);
    private final Button btnInativar = Ui.botao("Inativar perfil", "btn-danger", this::alternarAtivo);
    private final VBox painelLista = new VBox(14);

    // --- modo formulário
    private final VBox painelForm = new VBox(14);
    private final ScrollPane scrollForm = Ui.rolavel(painelForm);
    private final Label tituloForm = Ui.titulo("");
    private final TextField fNome = new TextField();
    private final DatePicker fNascimento = Ui.datePicker();
    private final TextField fCpf = new TextField();
    private final TextField fTelefone = new TextField();
    private final TextField fEndereco = new TextField();
    private final ComboBox<String> fGenero = new ComboBox<>(FXCollections.observableArrayList(GENEROS));
    private final TextArea fAlergias = new TextArea();
    private final TextField fAssistencia = new TextField();
    private final TextField fEspecialidade = new TextField();
    private final TextField fCrm = new TextField();
    private final PasswordField fSenha = new PasswordField();
    private final Map<Node, String> obrigatorios = new LinkedHashMap<>();
    private Pessoa editando; // null = novo cadastro

    public CadastroPessoaView(TipoPessoa tipo) {
        this.tipo = tipo;
        this.dao = switch (tipo) {
            case PACIENTE -> new PacienteDao();
            case MEDICO -> new MedicoDao();
            case ATENDENTE -> new AtendenteDao();
        };
        montarLista();
        montarFormulario();
        getChildren().addAll(painelLista, scrollForm);
        mostrarLista();
        pesquisar();
    }

    // ------------------------------------------------------------------ Lista
    private void montarLista() {
        painelLista.setPadding(new Insets(20));
        busca.setPromptText("Buscar por nome" + (tipo == TipoPessoa.MEDICO ? ", CRM, CPF ou especialidade" : " ou CPF"));
        busca.setOnAction(e -> pesquisar());
        HBox.setHgrow(busca, Priority.ALWAYS);
        chkInativos.setOnAction(e -> pesquisar());
        chkInativos.setVisible(tipo != TipoPessoa.PACIENTE);
        chkInativos.setManaged(tipo != TipoPessoa.PACIENTE);

        FlowPane barra = new FlowPane(10, 10);
        HBox campoBusca = new HBox(8, busca, Ui.botao("Buscar", "btn-secondary", this::pesquisar));
        campoBusca.setPrefWidth(420);
        barra.getChildren().addAll(campoBusca, Ui.botao("＋ Novo cadastro", "btn-primary", this::novo), chkInativos);

        switch (tipo) {
            case PACIENTE -> {
                tabela.getColumns().add(Ui.coluna("Nome", p -> p.nome, 200));
                tabela.getColumns().add(Ui.coluna("CPF", p -> Validacao.formatarCpf(p.cpf), 120));
                tabela.getColumns().add(Ui.coluna("Nascimento", p -> Fmt.data(p.dataNascimento), 100));
                tabela.getColumns().add(Ui.coluna("Telefone", p -> p.telefones, 140));
                tabela.getColumns().add(Ui.coluna("Gênero", p -> p.genero, 110));
            }
            case MEDICO -> {
                tabela.getColumns().add(Ui.coluna("Nome", p -> p.nome, 200));
                tabela.getColumns().add(Ui.coluna("CRM", p -> p.crm, 90));
                tabela.getColumns().add(Ui.coluna("Especialidade", p -> p.especialidade, 140));
                tabela.getColumns().add(Ui.coluna("CPF", p -> Validacao.formatarCpf(p.cpf), 120));
                tabela.getColumns().add(Ui.coluna("Telefone", p -> p.telefones, 130));
                tabela.getColumns().add(Ui.coluna("Situação", Pessoa::situacao, 80));
            }
            case ATENDENTE -> {
                tabela.getColumns().add(Ui.coluna("Nome", p -> p.nome, 220));
                tabela.getColumns().add(Ui.coluna("CPF", p -> Validacao.formatarCpf(p.cpf), 120));
                tabela.getColumns().add(Ui.coluna("Telefone", p -> p.telefones, 140));
                tabela.getColumns().add(Ui.coluna("Situação", Pessoa::situacao, 80));
            }
        }
        tabela.setMinHeight(220);
        tabela.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> atualizarBotoes());
        tabela.setRowFactory(tv -> {
            TableRow<Pessoa> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) editar();
            });
            return row;
        });

        FlowPane acoes = new FlowPane(10, 10, btnEditar);
        if (tipo != TipoPessoa.PACIENTE) acoes.getChildren().add(btnInativar);
        atualizarBotoes();

        painelLista.getChildren().addAll(Ui.titulo(plural()), barra, tabela, acoes);
    }

    private String plural() {
        return switch (tipo) {
            case PACIENTE -> "Pacientes";
            case MEDICO -> "Médicos";
            case ATENDENTE -> "Recepcionistas";
        };
    }

    private void atualizarBotoes() {
        Pessoa sel = tabela.getSelectionModel().getSelectedItem();
        btnEditar.setDisable(sel == null);
        btnInativar.setDisable(sel == null);
        if (sel != null) btnInativar.setText(sel.ativo ? "Inativar perfil" : "Reativar perfil");
    }

    private void pesquisar() {
        try {
            List<Pessoa> r = dao.buscar(busca.getText(), chkInativos.isSelected());
            tabela.setItems(FXCollections.observableArrayList(r));
            atualizarBotoes();
        } catch (SQLException e) {
            Ui.erro(e);
        }
    }

    private void alternarAtivo() {
        Pessoa sel = tabela.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        boolean inativar = sel.ativo;
        if (inativar && Sessao.usuario().cpf().equals(sel.cpf)) {
            Ui.aviso("Você não pode inativar o seu próprio perfil.");
            return;
        }
        String msg = inativar
                ? "Inativar o perfil de " + sel.nome + "?\nO acesso ao sistema e novos agendamentos serão bloqueados; "
                  + "o histórico de prontuários é mantido."
                : "Reativar o perfil de " + sel.nome + "?";
        if (!Ui.confirmar(msg)) return;
        try {
            dao.definirAtivo(sel.id(), !inativar);
            pesquisar();
        } catch (SQLException e) {
            Ui.erro(e);
        }
    }

    // ------------------------------------------------------------- Formulário
    private void montarFormulario() {
        painelForm.setPadding(new Insets(20));
        fGenero.setPromptText("Selecione");
        fNome.setPromptText("Nome completo");
        fCpf.setPromptText("000.000.000-00");
        fTelefone.setPromptText("(81) 99999-9999 — vários separados por vírgula");
        fEndereco.setPromptText("Rua, número, bairro, cidade");
        fAlergias.setPromptText("Ex.: penicilina, látex (deixe em branco se não houver)");
        fAlergias.setPrefRowCount(3);
        fAlergias.setWrapText(true);
        fAssistencia.setPromptText("Ex.: cadeirante, intérprete de Libras (se necessário)");
        fEspecialidade.setPromptText("Ex.: Cardiologia");
        fCrm.setPromptText("Ex.: 12345/PE");

        FlowPane campos = Ui.fluxo();
        campos.getChildren().add(Ui.campo("Nome *", fNome));
        campos.getChildren().add(Ui.campo("Data de nascimento *", fNascimento));
        campos.getChildren().add(Ui.campo("CPF *", fCpf));
        campos.getChildren().add(Ui.campo("Telefone *", fTelefone));
        campos.getChildren().add(Ui.campo("Gênero *", fGenero));
        if (tipo == TipoPessoa.MEDICO) {
            campos.getChildren().add(Ui.campo("CRM *", fCrm));
            campos.getChildren().add(Ui.campo("Especialidade *", fEspecialidade));
        }
        campos.getChildren().add(Ui.campoLargo(campos, "Endereço *", fEndereco));
        if (tipo == TipoPessoa.PACIENTE) {
            campos.getChildren().add(Ui.campoLargo(campos, "Alergias graves", fAlergias));
            campos.getChildren().add(Ui.campoLargo(campos, "Necessidade de assistência especial", fAssistencia));
        } else {
            fSenha.setPromptText("Senha de acesso ao sistema");
            campos.getChildren().add(Ui.campo("Senha de acesso *", fSenha));
        }
        obrigatorios.put(fNome, "Nome");
        obrigatorios.put(fNascimento, "Data de nascimento");
        obrigatorios.put(fCpf, "CPF");
        obrigatorios.put(fTelefone, "Telefone");
        obrigatorios.put(fGenero, "Gênero");
        obrigatorios.put(fEndereco, "Endereço");
        if (tipo == TipoPessoa.MEDICO) {
            obrigatorios.put(fCrm, "CRM");
            obrigatorios.put(fEspecialidade, "Especialidade");
        }

        FlowPane botoes = new FlowPane(10, 10,
                Ui.botao("Confirmar", "btn-primary", this::salvar),
                Ui.botao("Cancelar", "btn-secondary", this::cancelar));
        painelForm.getChildren().addAll(tituloForm, Ui.card(campos), botoes);
    }

    private void mostrarLista() {
        scrollForm.setVisible(false);
        scrollForm.setManaged(false);
        painelLista.setVisible(true);
        painelLista.setManaged(true);
    }

    private void mostrarFormulario() {
        painelLista.setVisible(false);
        painelLista.setManaged(false);
        scrollForm.setVisible(true);
        scrollForm.setManaged(true);
        limparMarcacoes();
    }

    private void novo() {
        editando = null;
        tituloForm.setText("Novo cadastro — " + tipo.rotulo());
        fNome.clear();
        fNascimento.setValue(null);
        fCpf.clear();
        fCpf.setDisable(false);
        fCrm.clear();
        fCrm.setDisable(false);
        fTelefone.clear();
        fEndereco.clear();
        fGenero.setValue(null);
        fAlergias.clear();
        fAssistencia.clear();
        fEspecialidade.clear();
        fSenha.clear();
        fSenha.setPromptText("Senha de acesso ao sistema (mín. 6 caracteres)");
        mostrarFormulario();
    }

    /** Abre o formulário preenchido com os dados atuais da pessoa selecionada. */
    private void editar() {
        Pessoa sel = tabela.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        editando = sel;
        tituloForm.setText("Editar dados — " + sel.nome);
        fNome.setText(sel.nome);
        fNascimento.setValue(sel.dataNascimento);
        fCpf.setText(Validacao.formatarCpf(sel.cpf));
        fCpf.setDisable(true); // CPF/CRM são a chave do cadastro e não podem ser alterados
        fCrm.setText(Fmt.nvl(sel.crm));
        fCrm.setDisable(true);
        fTelefone.setText(Fmt.nvl(sel.telefones));
        fEndereco.setText(sel.endereco);
        fGenero.setValue(sel.genero);
        fAlergias.setText(Fmt.nvl(sel.alergias));
        fAssistencia.setText(Fmt.nvl(sel.assistenciaEspecial));
        fEspecialidade.setText(Fmt.nvl(sel.especialidade));
        fSenha.clear();
        fSenha.setPromptText("Deixe em branco para manter a senha atual");
        mostrarFormulario();
    }

    private void cancelar() {
        // descarta as alterações não salvas e mantém os dados anteriores
        mostrarLista();
    }

    private void salvar() {
        limparMarcacoes();
        List<String> erros = new ArrayList<>();
        for (Map.Entry<Node, String> e : obrigatorios.entrySet()) {
            if (vazio(e.getKey())) marcar(e.getKey(), erros, e.getValue() + " é obrigatório.");
        }
        if (!vazio(fNome) && fNome.getText().trim().length() < 3) marcar(fNome, erros, "Informe o nome completo.");
        if (fNascimento.getValue() == null && !fNascimento.getEditor().getText().isBlank()) {
            marcar(fNascimento, erros, "Data de nascimento inválida (use dd/mm/aaaa).");
        } else if (fNascimento.getValue() != null && (fNascimento.getValue().isAfter(LocalDate.now())
                || fNascimento.getValue().isBefore(LocalDate.of(1900, 1, 1)))) {
            marcar(fNascimento, erros, "Data de nascimento inválida.");
        }
        if (editando == null && !vazio(fCpf) && !Validacao.cpfValido(fCpf.getText())) marcar(fCpf, erros, "CPF inválido.");
        if (!vazio(fTelefone) && !Validacao.telefonesValidos(fTelefone.getText())) {
            marcar(fTelefone, erros, "Telefone inválido (8 a 13 dígitos).");
        }
        if (tipo == TipoPessoa.MEDICO && editando == null && !vazio(fCrm) && !Validacao.crmValido(fCrm.getText())) {
            marcar(fCrm, erros, "CRM inválido (ex.: 12345/PE).");
        }
        if (tipo != TipoPessoa.PACIENTE) {
            String s = fSenha.getText();
            if (editando == null && s.length() < 6) marcar(fSenha, erros, "A senha deve ter ao menos 6 caracteres.");
            if (editando != null && !s.isEmpty() && s.length() < 6) marcar(fSenha, erros, "A nova senha deve ter ao menos 6 caracteres.");
        }
        if (!erros.isEmpty()) {
            Ui.aviso("Corrija os campos destacados:\n\n• " + String.join("\n• ", erros));
            return;
        }

        Pessoa p = editando != null ? editando : new Pessoa(tipo);
        p.nome = fNome.getText().trim();
        p.dataNascimento = fNascimento.getValue();
        p.telefones = fTelefone.getText().trim();
        p.endereco = fEndereco.getText().trim();
        p.genero = fGenero.getValue();
        if (editando == null) {
            p.cpf = Validacao.digitos(fCpf.getText());
            if (tipo == TipoPessoa.MEDICO) p.crm = fCrm.getText().trim().toUpperCase();
        }
        if (tipo == TipoPessoa.PACIENTE) {
            p.alergias = fAlergias.getText().trim();
            p.assistenciaEspecial = fAssistencia.getText().trim();
        }
        if (tipo == TipoPessoa.MEDICO) p.especialidade = fEspecialidade.getText().trim();

        try {
            if (editando == null) dao.inserir(p, fSenha.getText());
            else dao.atualizar(p, fSenha.getText());
            Ui.info(editando == null ? "Cadastro realizado com sucesso." : "Alterações salvas com sucesso.");
            mostrarLista();
            pesquisar();
        } catch (SQLException e) {
            Ui.erro(e);
        }
    }

    private static boolean vazio(Node n) {
        if (n instanceof TextField t) return t.getText() == null || t.getText().isBlank();
        if (n instanceof DatePicker d) return d.getValue() == null && d.getEditor().getText().isBlank();
        if (n instanceof ComboBox<?> c) return c.getValue() == null;
        return false;
    }

    private static void marcar(Node n, List<String> erros, String msg) {
        if (!n.getStyleClass().contains("invalido")) n.getStyleClass().add("invalido");
        erros.add(msg);
    }

    private void limparMarcacoes() {
        for (Node n : List.of(fNome, fNascimento, fCpf, fTelefone, fEndereco, fGenero, fCrm, fEspecialidade, fSenha)) {
            n.getStyleClass().remove("invalido");
        }
    }
}
