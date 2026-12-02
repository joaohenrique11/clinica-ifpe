package com.clinica.ui;

import com.clinica.dao.AtendenteDao;
import com.clinica.dao.ConsultaDao;
import com.clinica.dao.MedicoDao;
import com.clinica.model.Consulta;
import com.clinica.model.FiltroConsulta;
import com.clinica.util.Fmt;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Histórico de consultas da clínica: campo de pesquisa + filtros; Enter dispara a busca no banco. */
public class HistoricoConsultasView extends VBox {
    private final Navegador nav;
    private final ConsultaDao dao = new ConsultaDao();
    private final TextField busca = new TextField();
    private final ToggleButton btnFiltro = new ToggleButton("⛃ Filtros");
    private final TextField tfId = new TextField();
    private final TextField tfMedico = new TextField();
    private final MultiSelectMenu msEspecialidades = new MultiSelectMenu("Especialidades");
    private final MultiSelectMenu msAtendentes = new MultiSelectMenu("Recepcionistas");
    private final TextField tfPacientes = new TextField();
    private final DatePicker dpDe = Ui.datePicker();
    private final DatePicker dpAte = Ui.datePicker();
    private final TableView<Consulta> tabela = Ui.tabela("Nenhuma consulta encontrada. Ajuste a busca e pressione Enter.");

    public HistoricoConsultasView(Navegador nav) {
        this.nav = nav;
        setSpacing(14);
        setPadding(new Insets(20));

        busca.setPromptText("Pesquisar por nº da consulta, médico ou paciente e pressione Enter…");
        busca.setOnAction(e -> pesquisar());
        HBox.setHgrow(busca, Priority.ALWAYS);
        HBox linhaBusca = new HBox(8, busca, btnFiltro, Ui.botao("Buscar", "btn-primary", this::pesquisar));

        tfId.setPromptText("Ex.: 15");
        tfMedico.setPromptText("Nome do médico");
        tfPacientes.setPromptText("Um ou mais nomes, separados por vírgula");
        for (TextField tf : List.of(tfId, tfMedico, tfPacientes)) tf.setOnAction(e -> pesquisar());
        try {
            msEspecialidades.setOpcoes(new MedicoDao().especialidades(false));
            msAtendentes.setOpcoes(new AtendenteDao().nomes());
        } catch (SQLException e) {
            Ui.erro(e);
        }
        FlowPane filtros = Ui.fluxo();
        filtros.getChildren().addAll(
                Ui.campo("ID da consulta", tfId),
                Ui.campo("Nome do médico", tfMedico),
                Ui.campo("Especialidades", msEspecialidades),
                Ui.campo("Recepcionistas", msAtendentes),
                Ui.campo("Pacientes", tfPacientes),
                Ui.campo("Data inicial", dpDe),
                Ui.campo("Data final", dpAte),
                Ui.botao("Limpar filtros", "btn-secondary", this::limpar));
        VBox painelFiltros = Ui.card(filtros);
        painelFiltros.visibleProperty().bind(btnFiltro.selectedProperty());
        painelFiltros.managedProperty().bind(btnFiltro.selectedProperty());

        tabela.getColumns().add(Ui.coluna("Nº", c -> String.valueOf(c.id()), 50));
        tabela.getColumns().add(Ui.coluna("Data", c -> Fmt.data(c.data()), 90));
        tabela.getColumns().add(Ui.coluna("Horário", c -> Fmt.hora(c.inicio()), 70));
        tabela.getColumns().add(Ui.coluna("Paciente", Consulta::pacienteNome, 170));
        tabela.getColumns().add(Ui.coluna("Médico", Consulta::medicoNome, 160));
        tabela.getColumns().add(Ui.coluna("Especialidade", Consulta::especialidade, 120));
        tabela.getColumns().add(Ui.coluna("Recepcionista", Consulta::atendenteNome, 140));
        tabela.getColumns().add(Ui.coluna("Status", Consulta::statusRotulo, 90));
        tabela.setMinHeight(240);
        tabela.setRowFactory(tv -> {
            TableRow<Consulta> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) detalhes(row.getItem());
            });
            return row;
        });

        Button btnDetalhes = Ui.botao("Ver informações da consulta", "btn-secondary", () -> {
            Consulta c = tabela.getSelectionModel().getSelectedItem();
            if (c == null) Ui.aviso("Selecione uma consulta na tabela.");
            else detalhes(c);
        });

        getChildren().addAll(Ui.titulo("Histórico de consultas"), linhaBusca, painelFiltros, tabela, btnDetalhes);
        pesquisar();
    }

    private void limpar() {
        busca.clear();
        tfId.clear();
        tfMedico.clear();
        tfPacientes.clear();
        dpDe.setValue(null);
        dpAte.setValue(null);
        msEspecialidades.limpar();
        msAtendentes.limpar();
        pesquisar();
    }

    private void pesquisar() {
        Integer id = null;
        if (!tfId.getText().isBlank()) {
            try {
                id = Integer.parseInt(tfId.getText().trim());
            } catch (NumberFormatException e) {
                Ui.aviso("O ID da consulta deve ser um número.");
                return;
            }
        }
        LocalDate de = dpDe.getValue();
        LocalDate ate = dpAte.getValue();
        if (de != null && ate != null && de.isAfter(ate)) {
            Ui.aviso("A data inicial não pode ser posterior à data final.");
            return;
        }
        List<String> pacientes = new ArrayList<>();
        for (String s : tfPacientes.getText().split(",")) if (!s.isBlank()) pacientes.add(s.trim());

        FiltroConsulta f = new FiltroConsulta(busca.getText(), id, tfMedico.getText(),
                msEspecialidades.selecionados(), msAtendentes.selecionados(), pacientes, de, ate);
        try {
            tabela.setItems(FXCollections.observableArrayList(dao.buscar(f)));
        } catch (SQLException e) {
            Ui.erro(e);
        }
    }

    /** Todas as informações da consulta numa janela separada. */
    private void detalhes(Consulta c) {
        Ui.janelaDetalhes(nav.janela(), "Consulta #" + c.id(), Detalhes.consulta(c));
    }
}
