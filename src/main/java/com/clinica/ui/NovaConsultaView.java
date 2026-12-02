package com.clinica.ui;

import com.clinica.dao.AgendaDao;
import com.clinica.dao.ConsultaDao;
import com.clinica.dao.ConsultorioDao;
import com.clinica.dao.MedicoDao;
import com.clinica.dao.PacienteDao;
import com.clinica.model.Consulta;
import com.clinica.model.Consultorio;
import com.clinica.model.Pessoa;
import com.clinica.util.Fmt;
import com.clinica.util.Sessao;
import com.clinica.util.Validacao;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.DateCell;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/**
 * Criação (e edição) de consulta pelo recepcionista, na ordem dos requisitos:
 * especialidade → médico (e sua agenda) → paciente → data/horário → confirmação.
 */
public class NovaConsultaView extends ScrollPane {
    private static final Consultorio SEM_SALA = new Consultorio(0, "— Não definido —");

    private final Navegador nav;
    private final Consulta existente;
    private final MedicoDao medicoDao = new MedicoDao();
    private final PacienteDao pacienteDao = new PacienteDao();
    private final AgendaDao agendaDao = new AgendaDao();
    private final ConsultaDao consultaDao = new ConsultaDao();

    private final ComboBox<String> cbEspecialidade = new ComboBox<>();
    private final TableView<Pessoa> tabMedicos = Ui.tabela("Escolha uma especialidade e clique em \"Definir especialidade\".");
    private final Map<String, String> resumoAgenda = new HashMap<>();

    private final VBox boxPaciente = new VBox(8);
    private final TextField tfBuscaPaciente = new TextField();
    private final ListView<Pessoa> lvPacientes = new ListView<>();
    private final Label lbPaciente = new Label("Nenhum paciente selecionado");
    private Pessoa paciente;
    private boolean ajustandoBusca;

    private final DatePicker dpData = Ui.datePicker();
    private final FlowPane painelHorarios = new FlowPane(8, 8);
    private final ToggleGroup grupoHorario = new ToggleGroup();
    private final TextArea taMotivo = new TextArea();
    private final ComboBox<Consultorio> cbConsultorio = new ComboBox<>();

    public NovaConsultaView(Navegador nav, Consulta existente) {
        this.nav = nav;
        this.existente = existente;
        setFitToWidth(true);
        getStyleClass().add("rolagem");

        VBox raiz = new VBox(16);
        raiz.setPadding(new Insets(20));
        raiz.getChildren().add(Ui.titulo(existente == null ? "Nova consulta" : "Editar consulta #" + existente.id()));

        raiz.getChildren().addAll(secaoEspecialidade(), secaoMedico(), secaoPaciente(), secaoData(), secaoFinal());
        setContent(raiz);

        carregarEspecialidades();
        carregarConsultorios();
        if (existente != null) preencherExistente();
    }

    // ---------------------------------------------------------------- Seções
    private VBox secaoEspecialidade() {
        cbEspecialidade.setPromptText("Selecione a especialidade");
        FlowPane linha = new FlowPane(10, 10, Ui.campo("1. Especialidade", cbEspecialidade),
                Ui.botao("Definir especialidade", "btn-primary", this::definirEspecialidade));
        linha.setColumnHalignment(javafx.geometry.HPos.LEFT);
        linha.setRowValignment(javafx.geometry.VPos.BOTTOM);
        return Ui.card(linha);
    }

    private VBox secaoMedico() {
        tabMedicos.getColumns().add(Ui.coluna("Médico", p -> p.nome, 170));
        tabMedicos.getColumns().add(Ui.coluna("CRM", p -> p.crm, 80));
        tabMedicos.getColumns().add(Ui.coluna("Agenda (horários inseridos pelo médico)", p -> resumoAgenda.get(p.crm), 320));
        tabMedicos.setMinHeight(170);
        tabMedicos.setPrefHeight(200);
        tabMedicos.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> atualizarHorarios());
        Label rotulo = new Label("2. Escolha do médico");
        rotulo.getStyleClass().add("secao");
        return Ui.card(rotulo, tabMedicos);
    }

    private VBox secaoPaciente() {
        tfBuscaPaciente.setPromptText("Digite o nome ou CPF do paciente…");
        tfBuscaPaciente.textProperty().addListener((o, a, b) -> {
            if (!ajustandoBusca) buscarPacientes(b);
        });
        lvPacientes.setPrefHeight(150);
        lvPacientes.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Pessoa p, boolean vazio) {
                super.updateItem(p, vazio);
                setText(vazio || p == null ? null : p.nome + " — CPF " + Validacao.formatarCpf(p.cpf));
            }
        });
        lvPacientes.setOnMouseClicked(e -> {
            Pessoa sel = lvPacientes.getSelectionModel().getSelectedItem();
            if (sel != null) escolherPaciente(sel);
        });
        lvPacientes.setVisible(false);
        lvPacientes.setManaged(false);
        boxPaciente.getChildren().addAll(tfBuscaPaciente, lvPacientes);
        boxPaciente.setVisible(false);
        boxPaciente.setManaged(false);

        Button escolher = Ui.botao("Escolher paciente", "btn-secondary", () -> {
            boolean mostrar = !boxPaciente.isVisible();
            boxPaciente.setVisible(mostrar);
            boxPaciente.setManaged(mostrar);
            if (mostrar) tfBuscaPaciente.requestFocus();
        });
        lbPaciente.getStyleClass().add("destaque");
        lbPaciente.setWrapText(true);
        Label rotulo = new Label("3. Paciente");
        rotulo.getStyleClass().add("secao");
        FlowPane linha = new FlowPane(12, 8, escolher, lbPaciente);
        return Ui.card(rotulo, linha, boxPaciente);
    }

    private VBox secaoData() {
        dpData.setDayCellFactory(dp -> new DateCell() {
            @Override
            public void updateItem(LocalDate d, boolean vazio) {
                super.updateItem(d, vazio);
                setDisable(vazio || d.isBefore(LocalDate.now()));
            }
        });
        dpData.valueProperty().addListener((o, a, b) -> atualizarHorarios());
        painelHorarios.getChildren().add(new Label("Selecione o médico e a data para ver os horários."));
        Label rotulo = new Label("4. Data e horário");
        rotulo.getStyleClass().add("secao");
        Label rotuloHor = new Label("Horários disponíveis");
        rotuloHor.getStyleClass().add("campo-label");
        return Ui.card(rotulo, Ui.campo("Data da consulta", dpData), rotuloHor, painelHorarios);
    }

    private VBox secaoFinal() {
        taMotivo.setPromptText("Queixa principal / motivo da consulta");
        taMotivo.setPrefRowCount(3);
        taMotivo.setWrapText(true);
        cbConsultorio.setPromptText("Consultório");
        Label rotulo = new Label("5. Detalhes e confirmação");
        rotulo.getStyleClass().add("secao");
        FlowPane botoes = new FlowPane(10, 10,
                Ui.botao(existente == null ? "Confirmar agendamento" : "Salvar alterações", "btn-primary", this::confirmar),
                Ui.botao("Cancelar", "btn-secondary", nav::irHome));
        FlowPane campos = Ui.fluxo();
        campos.getChildren().addAll(Ui.campo("Consultório (opcional)", cbConsultorio),
                Ui.campoLargo(campos, "Queixa principal", taMotivo));
        return Ui.card(rotulo, campos, botoes);
    }

    // ----------------------------------------------------------------- Dados
    private void carregarEspecialidades() {
        try {
            cbEspecialidade.setItems(FXCollections.observableArrayList(medicoDao.especialidades(true)));
        } catch (SQLException e) {
            Ui.erro(e);
        }
    }

    private void carregarConsultorios() {
        try {
            List<Consultorio> lista = new ConsultorioDao().listar();
            cbConsultorio.getItems().add(SEM_SALA);
            cbConsultorio.getItems().addAll(lista);
            cbConsultorio.setValue(SEM_SALA);
        } catch (SQLException e) {
            Ui.erro(e);
        }
    }

    /** Filtra os médicos disponíveis a partir da especialidade escolhida. */
    private void definirEspecialidade() {
        String esp = cbEspecialidade.getValue();
        if (esp == null) {
            Ui.aviso("Selecione uma especialidade.");
            return;
        }
        try {
            List<Pessoa> medicos = medicoDao.porEspecialidade(esp);
            resumoAgenda.clear();
            for (Pessoa m : medicos) resumoAgenda.put(m.crm, agendaDao.resumo(m.crm));
            tabMedicos.setItems(FXCollections.observableArrayList(medicos));
            tabMedicos.getSelectionModel().clearSelection();
            if (medicos.isEmpty()) tabMedicos.setPlaceholder(new Label("Nenhum médico ativo nesta especialidade."));
            atualizarHorarios();
        } catch (SQLException e) {
            Ui.erro(e);
        }
    }

    private void buscarPacientes(String texto) {
        if (texto == null || texto.trim().length() < 2) {
            lvPacientes.setVisible(false);
            lvPacientes.setManaged(false);
            return;
        }
        try {
            List<Pessoa> r = pacienteDao.buscar(texto, true);
            lvPacientes.setItems(FXCollections.observableArrayList(r.size() > 20 ? r.subList(0, 20) : r));
            lvPacientes.setVisible(true);
            lvPacientes.setManaged(true);
        } catch (SQLException e) {
            Ui.erro(e);
        }
    }

    private void escolherPaciente(Pessoa p) {
        paciente = p;
        lbPaciente.setText("✔ " + p.nome + " — CPF " + Validacao.formatarCpf(p.cpf));
        ajustandoBusca = true;
        tfBuscaPaciente.setText(p.nome);
        ajustandoBusca = false;
        lvPacientes.setVisible(false);
        lvPacientes.setManaged(false);
    }

    /** Recalcula os horários livres do médico selecionado na data escolhida. */
    private void atualizarHorarios() {
        painelHorarios.getChildren().clear();
        grupoHorario.getToggles().clear();
        Pessoa medico = tabMedicos.getSelectionModel().getSelectedItem();
        LocalDate data = dpData.getValue();
        if (medico == null || data == null) {
            painelHorarios.getChildren().add(new Label("Selecione o médico e a data para ver os horários."));
            return;
        }
        try {
            List<LocalTime> livres = agendaDao.horariosLivres(medico.crm, data, existente == null ? 0 : existente.id());
            if (livres.isEmpty()) {
                painelHorarios.getChildren().add(new Label("Sem horários disponíveis nesta data para o médico selecionado."));
                return;
            }
            for (LocalTime t : livres) {
                ToggleButton b = new ToggleButton(Fmt.hora(t));
                b.setUserData(t);
                b.setToggleGroup(grupoHorario);
                b.getStyleClass().add("horario");
                painelHorarios.getChildren().add(b);
            }
        } catch (SQLException e) {
            Ui.erro(e);
        }
    }

    private void preencherExistente() {
        try {
            cbEspecialidade.setValue(existente.especialidade());
            definirEspecialidade();
            for (Pessoa m : tabMedicos.getItems()) {
                if (m.crm.equals(existente.medicoCrm())) {
                    tabMedicos.getSelectionModel().select(m);
                    break;
                }
            }
            Pessoa p = pacienteDao.buscarPorId(existente.pacienteCpf());
            if (p != null) escolherPaciente(p);
            taMotivo.setText(Fmt.nvl(existente.motivo()));
            for (Consultorio c : cbConsultorio.getItems()) {
                if (existente.consultorioId() != null && c.id() == existente.consultorioId()) cbConsultorio.setValue(c);
            }
            dpData.setValue(existente.data());
            for (var t : grupoHorario.getToggles()) {
                if (existente.inicio().equals(t.getUserData())) t.setSelected(true);
            }
        } catch (SQLException e) {
            Ui.erro(e);
        }
    }

    // ------------------------------------------------------------ Confirmação
    private void confirmar() {
        Pessoa medico = tabMedicos.getSelectionModel().getSelectedItem();
        if (medico == null) { Ui.aviso("Escolha o médico."); return; }
        if (paciente == null) { Ui.aviso("Escolha o paciente."); return; }
        if (dpData.getValue() == null) { Ui.aviso("Escolha a data da consulta."); return; }
        if (grupoHorario.getSelectedToggle() == null) { Ui.aviso("Escolha um horário disponível."); return; }

        LocalTime inicio = (LocalTime) grupoHorario.getSelectedToggle().getUserData();
        Consultorio sala = cbConsultorio.getValue();
        Integer salaId = sala == null || sala.id() == 0 ? null : sala.id();
        Consulta nova = new Consulta(existente == null ? 0 : existente.id(), salaId, null,
                paciente.cpf, paciente.nome, medico.crm, medico.nome, medico.especialidade,
                Sessao.usuario().cpf(), Sessao.usuario().nome(), Consulta.AGENDADA,
                taMotivo.getText().trim(), dpData.getValue(), inicio, null, null, null);

        String resumo = (existente == null ? "Confirmar o agendamento?" : "Salvar as alterações?")
                + "\n\nPaciente: " + paciente.nome + "\nMédico: " + medico.nome + " (" + medico.especialidade + ")"
                + "\nData: " + Fmt.data(nova.data()) + " às " + Fmt.hora(inicio);
        if (!Ui.confirmar(resumo)) return;
        try {
            if (existente == null) {
                int id = consultaDao.criar(nova);
                Ui.info("Consulta #" + id + " agendada com sucesso. O médico poderá acessá-la na página principal.");
            } else {
                consultaDao.atualizar(nova);
                Ui.info("Consulta atualizada com sucesso.");
            }
            nav.irHome();
        } catch (SQLException e) {
            Ui.erro(e);
            atualizarHorarios();
        }
    }
}
