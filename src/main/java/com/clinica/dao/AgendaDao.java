package com.clinica.dao;

import com.clinica.model.AgendaItem;
import com.clinica.util.Config;
import com.clinica.util.Fmt;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Agenda semanal dos médicos e cálculo de horários livres. */
public class AgendaDao {

    public List<AgendaItem> listar(String crm) throws SQLException {
        try (Connection c = Database.conectar();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT idAgenda, DiaSemana, HorarioInicio, HorarioFim FROM AgendaMedica "
                     + "WHERE Medico_CRM = ? ORDER BY DiaSemana, HorarioInicio")) {
            ps.setString(1, crm);
            try (ResultSet rs = ps.executeQuery()) {
                List<AgendaItem> lista = new ArrayList<>();
                while (rs.next()) {
                    lista.add(new AgendaItem(rs.getInt(1), crm, rs.getInt(2),
                            rs.getTime(3).toLocalTime(), rs.getTime(4).toLocalTime()));
                }
                return lista;
            }
        }
    }

    /** Resumo textual da agenda: "Seg 08:00–12:00; Qua 14:00–18:00". */
    public String resumo(String crm) throws SQLException {
        String[] abrev = {"", "Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom"};
        List<String> partes = new ArrayList<>();
        for (AgendaItem a : listar(crm)) {
            partes.add(abrev[a.diaSemana()] + " " + Fmt.hora(a.inicio()) + "–" + Fmt.hora(a.fim()));
        }
        return partes.isEmpty() ? "Sem horários cadastrados" : String.join("; ", partes);
    }

    public void adicionar(String crm, int diaSemana, LocalTime inicio, LocalTime fim) throws SQLException {
        if (!inicio.isBefore(fim)) throw new SQLException("O horário final deve ser maior que o inicial.");
        Database.transacao(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT COUNT(*) FROM AgendaMedica WHERE Medico_CRM = ? AND DiaSemana = ? "
                    + "AND HorarioInicio < ? AND HorarioFim > ?")) {
                ps.setString(1, crm);
                ps.setInt(2, diaSemana);
                ps.setTime(3, Time.valueOf(fim));
                ps.setTime(4, Time.valueOf(inicio));
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    if (rs.getInt(1) > 0) throw new SQLException("Já existe um horário cadastrado que sobrepõe esse intervalo.");
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO AgendaMedica (DiaSemana, HorarioInicio, HorarioFim, Medico_CRM) VALUES (?, ?, ?, ?)")) {
                ps.setInt(1, diaSemana);
                ps.setTime(2, Time.valueOf(inicio));
                ps.setTime(3, Time.valueOf(fim));
                ps.setString(4, crm);
                ps.executeUpdate();
            }
            return null;
        });
    }

    public void remover(int idAgenda, String crm) throws SQLException {
        try (Connection c = Database.conectar();
             PreparedStatement ps = c.prepareStatement("DELETE FROM AgendaMedica WHERE idAgenda = ? AND Medico_CRM = ?")) {
            ps.setInt(1, idAgenda);
            ps.setString(2, crm);
            ps.executeUpdate();
        }
    }

    /**
     * Horários de início livres para o médico na data: divide cada faixa da agenda em blocos de
     * {@link Config#DURACAO_CONSULTA_MIN} minutos e remove os já ocupados por consultas não canceladas.
     *
     * @param ignorarConsultaId consulta a desconsiderar (edição), ou 0
     */
    public List<LocalTime> horariosLivres(String crm, LocalDate data, int ignorarConsultaId) throws SQLException {
        int dia = data.getDayOfWeek().getValue();
        List<LocalTime> livres = new ArrayList<>();
        try (Connection c = Database.conectar()) {
            List<LocalTime[]> ocupados = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT HorarioComeco, HorarioFim FROM Consulta "
                    + "WHERE Medico_CRM = ? AND Data = ? AND Status <> 'CANCELADA' AND idConsulta <> ?")) {
                ps.setString(1, crm);
                ps.setDate(2, Date.valueOf(data));
                ps.setInt(3, ignorarConsultaId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) ocupados.add(new LocalTime[] {rs.getTime(1).toLocalTime(), rs.getTime(2).toLocalTime()});
                }
            }
            LocalTime agora = LocalTime.now();
            boolean hoje = data.equals(LocalDate.now());
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT HorarioInicio, HorarioFim FROM AgendaMedica WHERE Medico_CRM = ? AND DiaSemana = ? "
                    + "ORDER BY HorarioInicio")) {
                ps.setString(1, crm);
                ps.setInt(2, dia);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        LocalTime ini = rs.getTime(1).toLocalTime();
                        LocalTime fim = rs.getTime(2).toLocalTime();
                        for (LocalTime t = ini; !t.plusMinutes(Config.DURACAO_CONSULTA_MIN).isAfter(fim); t = t.plusMinutes(Config.DURACAO_CONSULTA_MIN)) {
                            if (hoje && !t.isAfter(agora)) continue;
                            final LocalTime inicioBloco = t;
                            final LocalTime fimBloco = t.plusMinutes(Config.DURACAO_CONSULTA_MIN);
                            boolean ocupado = ocupados.stream().anyMatch(o -> inicioBloco.isBefore(o[1]) && fimBloco.isAfter(o[0]));
                            if (!ocupado) livres.add(t);
                            if (t.isAfter(LocalTime.of(23, 59).minusMinutes(Config.DURACAO_CONSULTA_MIN))) break;
                        }
                    }
                }
            }
        }
        return livres;
    }
}
