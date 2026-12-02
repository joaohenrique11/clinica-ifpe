package com.clinica.ui;

import com.clinica.dao.ConsultaDao;
import com.clinica.dao.PacienteDao;
import com.clinica.dao.ProntuarioDao;
import com.clinica.model.Consulta;
import com.clinica.model.Evolucao;
import com.clinica.model.Exame;
import com.clinica.model.Pessoa;
import com.clinica.model.Prescricao;
import com.clinica.model.RegistroHistorico;
import com.clinica.model.UsuarioLogado;
import com.clinica.util.Fmt;
import com.clinica.util.Senha;
import com.clinica.util.Sessao;
import com.clinica.util.Validacao;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

/** Prontuário médico da consulta: dados do paciente, evolução, prescrição, exames, histórico e finalização. */
public class ProntuarioView extends ScrollPane {
    private final Navegador nav;
    private final int consultaId;
    private final ConsultaDao consultaDao = new ConsultaDao();
    private final ProntuarioDao dao = new ProntuarioDao();
    private final UsuarioLogado medico = Sessao.usuario();

    private Consulta consulta;
    private Pessoa paciente;
    private final List<Node> editaveis = new ArrayList<>();

    private final Label lbStatus = new Label();
    private final Label lbAssinatura = new Label();
    private final Button btnFinalizar = Ui.botao("Finalizar atendimento", "btn-primary", this::finalizar);

    private final TextArea taEvolucao = new TextArea();
    private final TextField tfCid = new TextField();
    private final TableView<Evolucao> tabEvolucao = Ui.tabela("Nenhuma evolução registrada nesta consulta.");

    private final TextField tfMedicamento = new TextField();
    private final TextField tfDosagem = new TextField();
    private final TextField tfPosologia = new TextField();
    private final TableView<Prescricao> tabPrescricao = Ui.tabela("Nenhum medicamento prescrito.");

    private final ComboBox<String> cbTipoExame = new ComboBox<>(FXCollections.observableArrayList("Laboratorial", "Imagem"));
    private final TextField tfExame = new TextField();
    private final TableView<Exame> tabExames = Ui.tabela("Nenhum exame solicitado.");

    private final TableView<RegistroHistorico> tabHistorico = Ui.tabela("Paciente sem registros anteriores.");

    public ProntuarioView(Navegador nav, int consultaId) {
        this.nav = nav;
        this.consultaId = consultaId;
        setFitToWidth(true);
        getStyleClass().add("rolagem");

        VBox raiz = new VBox(16);
        raiz.setPadding(new Insets(20));
        setContent(raiz);

        try {
            consulta = consultaDao.buscarPorId(consultaId);
            if (consulta == null || !medico.isMedico() || !medico.crm().equals(consulta.medicoCrm())) {
                raiz.getChildren().addAll(Ui.titulo("Acesso negado"),
                        Ui.subtitulo("Somente o médico responsável pode acessar o prontuário desta consulta."));
                return;
            }
            paciente = new PacienteDao().buscarPorId(consulta.pacienteCpf());
        } catch (SQLException e) {
            Ui.erro(e);
            return;
        }

        raiz.getChildren().addAll(Ui.titulo("Prontuário — consulta #" + consultaId), cabecalho(), abas(), rodape());
        recarregar();
    }

    // --------------------------------------------------------------- Layout
    /** RF01: dados cadastrais do paciente e queixa principal. */
    private VBox cabecalho() {
        FlowPane dados = new FlowPane(24, 12);
        int idade = Period.between(paciente.dataNascimento, java.time.LocalDate.now()).getYears();
        dados.getChildren().addAll(
                info("Nome completo", paciente.nome),
                info("Data de nascimento", Fmt.data(paciente.dataNascimento) + " (" + idade + " anos)"),
                info("Sexo", paciente.genero),
                info("Documento (CPF)", Validacao.formatarCpf(paciente.cpf)),
                info("Telefone", paciente.telefones),
                info("Endereço", paciente.endereco),
                info("Assistência especial", paciente.assistenciaEspecial));

        Label alergias = new Label(paciente.alergias == null || paciente.alergias.isBlank()
                ? "Nenhuma alergia grave relatada" : "⚠ Alergias graves: " + paciente.alergias);
        alergias.setWrapText(true);
        alergias.getStyleClass().add(paciente.alergias == null || paciente.alergias.isBlank() ? "subtitulo" : "alerta");

        Label queixaTitulo = new Label("Queixa principal");
        queixaTitulo.getStyleClass().add("campo-label");
        Label queixa = new Label(consulta.motivo() == null || consulta.motivo().isBlank() ? "Não informada" : consulta.motivo());
        queixa.setWrapText(true);

        lbStatus.getStyleClass().add("destaque");
        lbAssinatura.setWrapText(true);
        lbAssinatura.getStyleClass().add("subtitulo");
        return Ui.card(dados, alergias, queixaTitulo, queixa, lbStatus, lbAssinatura);
    }

    private static VBox info(String rotulo, String valor) {
        Label l = new Label(rotulo);
        l.getStyleClass().add("campo-label");
        Label v = new Label(valor == null || valor.isBlank() ? "—" : valor);
        v.setWrapText(true);
        v.setMaxWidth(320);
        VBox box = new VBox(2, l, v);
        box.setPrefWidth(260);
        return box;
    }

    private TabPane abas() {
        TabPane abas = new TabPane(abaEvolucao(), abaPrescricao(), abaExames(), abaHistorico());
        abas.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        abas.setMinHeight(520);
        return abas;
    }

    private Tab abaEvolucao() {
        taEvolucao.setPromptText("Anotações do estado do paciente, exame físico, conduta…");
        taEvolucao.setPrefRowCount(5);
        taEvolucao.setWrapText(true);
        tfCid.setPromptText("Ex.: J00 ou A09.0");
        Button registrar = Ui.botao("Registrar evolução", "btn-primary", this::registrarEvolucao);
        editaveis.addAll(List.of(taEvolucao, tfCid, registrar));

        tabEvolucao.getColumns().add(Ui.coluna("Data/hora", e -> Fmt.dataHora(e.em()), 130));
        tabEvolucao.getColumns().add(Ui.coluna("CID", Evolucao::cid, 70));
        tabEvolucao.getColumns().add(Ui.coluna("Anotações", Evolucao::anotacoes, 420));
        tabEvolucao.setPrefHeight(220);
        VBox c = new VBox(12, Ui.campo("Anotações da evolução clínica *", taEvolucao), Ui.campo("Diagnóstico (CID)", tfCid),
                registrar, tabEvolucao);
        c.setPadding(new Insets(14));
        return new Tab("Evolução clínica", c);
    }

    private Tab abaPrescricao() {
        tfMedicamento.setPromptText("Medicamento");
        tfDosagem.setPromptText("Ex.: 500 mg");
        tfPosologia.setPromptText("Ex.: 1 comprimido a cada 8 horas por 7 dias");
        Button adicionar = Ui.botao("Adicionar à receita", "btn-primary", this::adicionarPrescricao);
        Button gerar = Ui.botao("Gerar receita digital", "btn-secondary", this::gerarReceita);
        editaveis.addAll(List.of(tfMedicamento, tfDosagem, tfPosologia, adicionar));

        FlowPane campos = Ui.fluxo();
        campos.getChildren().addAll(Ui.campo("Medicamento *", tfMedicamento), Ui.campo("Dosagem *", tfDosagem),
                Ui.campoLargo(campos, "Posologia", tfPosologia));
        tabPrescricao.getColumns().add(Ui.coluna("Medicamento", Prescricao::medicamento, 200));
        tabPrescricao.getColumns().add(Ui.coluna("Dosagem", Prescricao::dosagem, 110));
        tabPrescricao.getColumns().add(Ui.coluna("Posologia", Prescricao::posologia, 280));
        tabPrescricao.setPrefHeight(220);
        VBox c = new VBox(12, campos, new FlowPane(10, 10, adicionar, gerar), tabPrescricao);
        c.setPadding(new Insets(14));
        return new Tab("Prescrição", c);
    }

    private Tab abaExames() {
        cbTipoExame.setValue("Laboratorial");
        tfExame.setPromptText("Ex.: Hemograma completo, Raio-X de tórax");
        Button adicionar = Ui.botao("Adicionar pedido", "btn-primary", this::adicionarExame);
        Button emitir = Ui.botao("Emitir pedido de exames", "btn-secondary", this::emitirExames);
        editaveis.addAll(List.of(cbTipoExame, tfExame, adicionar));

        FlowPane campos = Ui.fluxo();
        campos.getChildren().addAll(Ui.campo("Tipo", cbTipoExame), Ui.campoLargo(campos, "Exame *", tfExame));
        tabExames.getColumns().add(Ui.coluna("Tipo", Exame::tipo, 120));
        tabExames.getColumns().add(Ui.coluna("Exame", Exame::descricao, 380));
        tabExames.setPrefHeight(220);
        VBox c = new VBox(12, campos, new FlowPane(10, 10, adicionar, emitir), tabExames);
        c.setPadding(new Insets(14));
        return new Tab("Exames", c);
    }

    private Tab abaHistorico() {
        tabHistorico.getColumns().add(Ui.coluna("Data/hora", r -> Fmt.dataHora(r.em()), 130));
        tabHistorico.getColumns().add(Ui.coluna("Tipo", RegistroHistorico::tipo, 130));
        tabHistorico.getColumns().add(Ui.coluna("Consulta", r -> "#" + r.consultaId(), 70));
        tabHistorico.getColumns().add(Ui.coluna("Médico", RegistroHistorico::medico, 150));
        tabHistorico.getColumns().add(Ui.coluna("Detalhes", RegistroHistorico::detalhe, 380));
        tabHistorico.setPrefHeight(340);
        VBox c = new VBox(12, Ui.subtitulo("Evoluções, receitas e exames do paciente, do mais recente ao mais antigo."), tabHistorico);
        c.setPadding(new Insets(14));
        return new Tab("Histórico do paciente", c);
    }

    private FlowPane rodape() {
        FlowPane f = new FlowPane(10, 10, btnFinalizar, Ui.botao("Voltar", "btn-secondary", nav::irHome));
        editaveis.add(btnFinalizar);
        return f;
    }

    // ---------------------------------------------------------------- Dados
    private void recarregar() {
        try {
            consulta = consultaDao.buscarPorId(consultaId);
            tabEvolucao.setItems(FXCollections.observableArrayList(dao.evolucoes(consultaId)));
            tabPrescricao.setItems(FXCollections.observableArrayList(dao.prescricoes(consultaId)));
            tabExames.setItems(FXCollections.observableArrayList(dao.exames(consultaId)));
            tabHistorico.setItems(FXCollections.observableArrayList(dao.historicoDoPaciente(consulta.pacienteCpf())));
        } catch (SQLException e) {
            Ui.erro(e);
        }
        aplicarEstado();
    }

    /** Após finalizada a consulta, bloqueia qualquer edição. */
    private void aplicarEstado() {
        boolean bloqueada = !Consulta.AGENDADA.equals(consulta.status());
        editaveis.forEach(n -> n.setDisable(bloqueada));
        lbStatus.setText("Status: " + consulta.statusRotulo() + " — " + Fmt.data(consulta.data()) + " às " + Fmt.hora(consulta.inicio()));
        lbAssinatura.setText(consulta.assinatura() == null ? "" : consulta.assinatura());
        lbAssinatura.setVisible(consulta.assinatura() != null);
        lbAssinatura.setManaged(consulta.assinatura() != null);
    }

    private void registrarEvolucao() {
        if (taEvolucao.getText().isBlank()) {
            Ui.aviso("Escreva as anotações da evolução clínica.");
            return;
        }
        if (!tfCid.getText().isBlank() && !Validacao.cidValido(tfCid.getText())) {
            Ui.aviso("CID inválido. Use o formato da CID-10, por exemplo J00 ou A09.0.");
            return;
        }
        executar(() -> {
            dao.adicionarEvolucao(consultaId, taEvolucao.getText().trim(), tfCid.getText());
            taEvolucao.clear();
            tfCid.clear();
        });
    }

    private void adicionarPrescricao() {
        if (tfMedicamento.getText().isBlank() || tfDosagem.getText().isBlank()) {
            Ui.aviso("Informe o medicamento e a dosagem.");
            return;
        }
        executar(() -> {
            dao.adicionarPrescricao(consultaId, tfMedicamento.getText().trim(), tfDosagem.getText().trim(), tfPosologia.getText().trim());
            tfMedicamento.clear();
            tfDosagem.clear();
            tfPosologia.clear();
        });
    }

    private void adicionarExame() {
        if (tfExame.getText().isBlank()) {
            Ui.aviso("Informe o exame solicitado.");
            return;
        }
        executar(() -> {
            dao.adicionarExame(consultaId, cbTipoExame.getValue(), tfExame.getText().trim());
            tfExame.clear();
        });
    }

    @FunctionalInterface
    private interface Acao {
        void rodar() throws SQLException;
    }

    private void executar(Acao acao) {
        try {
            acao.rodar();
            recarregar();
        } catch (SQLException e) {
            Ui.erro(e);
            recarregar();
        }
    }

    private void gerarReceita() {
        if (tabPrescricao.getItems().isEmpty()) {
            Ui.aviso("Adicione ao menos um medicamento para gerar a receita.");
            return;
        }
        Documentos.salvarEAbrir(nav.janela(), "receita_consulta_" + consultaId + ".html",
                Documentos.receita(paciente, consulta, medico, tabPrescricao.getItems()));
    }

    private void emitirExames() {
        if (tabExames.getItems().isEmpty()) {
            Ui.aviso("Adicione ao menos um exame para emitir o pedido.");
            return;
        }
        Documentos.salvarEAbrir(nav.janela(), "exames_consulta_" + consultaId + ".html",
                Documentos.pedidoExames(paciente, consulta, medico, tabExames.getItems()));
    }

    /** RF06: encerra o atendimento aplicando assinatura eletrônica e bloqueando edições. */
    private void finalizar() {
        if (!Ui.confirmar("Finalizar o atendimento?\n\nOs registros serão assinados eletronicamente e "
                + "não poderão mais ser alterados.")) return;
        try {
            LocalDateTime agora = LocalDateTime.now();
            StringBuilder conteudo = new StringBuilder().append(consultaId).append(medico.crm()).append(agora);
            tabEvolucao.getItems().forEach(e -> conteudo.append(e.anotacoes()).append(e.cid()));
            tabPrescricao.getItems().forEach(p -> conteudo.append(p.medicamento()).append(p.dosagem()).append(p.posologia()));
            tabExames.getItems().forEach(x -> conteudo.append(x.tipo()).append(x.descricao()));
            String assinatura = "Assinado eletronicamente por Dr(a). " + medico.nome() + " (CRM " + medico.crm() + ") em "
                    + Fmt.dataHora(agora) + " · SHA-256: " + Senha.sha256(conteudo.toString());
            if (consultaDao.finalizar(consultaId, medico.crm(), assinatura)) {
                Ui.info("Atendimento finalizado e assinado.");
            } else {
                Ui.aviso("Esta consulta não está mais disponível para finalização.");
            }
            recarregar();
        } catch (SQLException e) {
            Ui.erro(e);
        }
    }
}
