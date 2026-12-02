package com.clinica.ui;

import com.clinica.dao.AgendaDao;
import com.clinica.model.AgendaItem;
import com.clinica.util.Fmt;
import com.clinica.util.Sessao;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

/** O médico cadastra os dias e horários em que atende (RF06 da interface geral). */
public class AgendaMedicaView extends VBox {
    private final AgendaDao dao = new AgendaDao();
    private final String crm = Sessao.usuario().crm();
    private final ComboBox<Integer> cbDia = new ComboBox<>();
    private final ComboBox<LocalTime> cbInicio = new ComboBox<>();
    private final ComboBox<LocalTime> cbFim = new ComboBox<>();
    private final TableView<AgendaItem> tabela = Ui.tabela("Nenhum horário cadastrado.");

    public AgendaMedicaView() {
        setSpacing(16);
        setPadding(new Insets(20));

        cbDia.setItems(FXCollections.observableArrayList(1, 2, 3, 4, 5, 6, 7));
        cbDia.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(Integer d) {
                if (d == null) return "";
                String n = DayOfWeek.of(d).getDisplayName(TextStyle.FULL, Locale.forLanguageTag("pt-BR"));
                return Character.toUpperCase(n.charAt(0)) + n.substring(1);
            }
            @Override public Integer fromString(String s) { return null; }
        });
        List<LocalTime> horas = new ArrayList<>();
        for (LocalTime t = LocalTime.of(6, 0); !t.isAfter(LocalTime.of(22, 0)); t = t.plusMinutes(30)) horas.add(t);
        for (ComboBox<LocalTime> cb : List.of(cbInicio, cbFim)) {
            cb.setItems(FXCollections.observableArrayList(horas));
            cb.setConverter(new javafx.util.StringConverter<>() {
                @Override public String toString(LocalTime t) { return Fmt.hora(t); }
                @Override public LocalTime fromString(String s) { return null; }
            });
        }

        FlowPane form = Ui.fluxo();
        form.getChildren().addAll(Ui.campo("Dia da semana", cbDia), Ui.campo("Início", cbInicio), Ui.campo("Fim", cbFim));
        FlowPane botoes = new FlowPane(10, 10,
                Ui.botao("Adicionar horário", "btn-primary", this::adicionar),
                Ui.botao("Remover selecionado", "btn-danger", this::remover));

        tabela.getColumns().add(Ui.coluna("Dia", AgendaItem::nomeDia, 160));
        tabela.getColumns().add(Ui.coluna("Início", a -> Fmt.hora(a.inicio()), 90));
        tabela.getColumns().add(Ui.coluna("Fim", a -> Fmt.hora(a.fim()), 90));
        tabela.setMinHeight(220);

        Label dica = Ui.subtitulo("Cada consulta dura 30 minutos. Os horários cadastrados aqui ficam disponíveis para a recepção agendar.");
        getChildren().addAll(Ui.titulo("Minha agenda"), dica, Ui.card(form, botoes), tabela);
        carregar();
    }

    private void carregar() {
        try {
            tabela.setItems(FXCollections.observableArrayList(dao.listar(crm)));
        } catch (SQLException e) {
            Ui.erro(e);
        }
    }

    private void adicionar() {
        if (cbDia.getValue() == null || cbInicio.getValue() == null || cbFim.getValue() == null) {
            Ui.aviso("Selecione o dia da semana, o horário inicial e o horário final.");
            return;
        }
        if (!cbInicio.getValue().isBefore(cbFim.getValue())) {
            Ui.aviso("O horário final deve ser maior que o inicial.");
            return;
        }
        try {
            dao.adicionar(crm, cbDia.getValue(), cbInicio.getValue(), cbFim.getValue());
            carregar();
        } catch (SQLException e) {
            Ui.erro(e);
        }
    }

    private void remover() {
        AgendaItem sel = tabela.getSelectionModel().getSelectedItem();
        if (sel == null) {
            Ui.aviso("Selecione um horário na tabela.");
            return;
        }
        if (!Ui.confirmar("Remover " + sel.nomeDia() + " " + Fmt.hora(sel.inicio()) + "–" + Fmt.hora(sel.fim()) + "?")) return;
        try {
            dao.remover(sel.id(), crm);
            carregar();
        } catch (SQLException e) {
            Ui.erro(e);
        }
    }
}
