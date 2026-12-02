package com.clinica.dao;

import com.clinica.model.Consulta;
import com.clinica.model.FiltroConsulta;
import com.clinica.util.Config;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class ConsultaDao {

    private static final String SELECT =
            "SELECT c.idConsulta, c.Consultorio_idConsultorio, co.Sala, c.Paciente_CPF, p.Nome AS PacienteNome, "
            + "c.Medico_CRM, m.Nome AS MedicoNome, m.Especialidade, c.Atendente_CPF, a.Nome AS AtendenteNome, "
            + "c.Status, c.MotivoConsulta, c.Data, c.HorarioComeco, c.HorarioFim, c.FinalizadaEm, c.Assinatura "
            + "FROM Consulta c "
            + "JOIN Paciente p ON p.CPF = c.Paciente_CPF "
            + "JOIN Medico m ON m.CRM = c.Medico_CRM "
            + "LEFT JOIN Atendente a ON a.CPF = c.Atendente_CPF "
            + "LEFT JOIN Consultorio co ON co.idConsultorio = c.Consultorio_idConsultorio ";

    /** Consultas com status AGENDADA, da mais próxima para a mais distante. {@code crm} nulo = todas. */
    public List<Consulta> agendadas(String crm) throws SQLException {
        String sql = SELECT + "WHERE c.Status = 'AGENDADA' " + (crm != null ? "AND c.Medico_CRM = ? " : "")
                + "ORDER BY c.Data, c.HorarioComeco LIMIT 500";
        try (Connection c = Database.conectar(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (crm != null) ps.setString(1, crm);
            return ler(ps);
        }
    }

    public Consulta buscarPorId(int id) throws SQLException {
        try (Connection c = Database.conectar(); PreparedStatement ps = c.prepareStatement(SELECT + "WHERE c.idConsulta = ?")) {
            ps.setInt(1, id);
            List<Consulta> l = ler(ps);
            return l.isEmpty() ? null : l.get(0);
        }
    }

    /** Pesquisa do histórico de consultas com filtros combinados (AND entre filtros, OR dentro de listas). */
    public List<Consulta> buscar(FiltroConsulta f) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT).append("WHERE 1 = 1");
        List<Object> params = new ArrayList<>();

        if (f.textoGeral() != null && !f.textoGeral().isBlank()) {
            String t = f.textoGeral().trim();
            sql.append(" AND (CAST(c.idConsulta AS CHAR) = ? OR m.Nome LIKE ? OR p.Nome LIKE ?)");
            params.add(t);
            params.add("%" + t + "%");
            params.add("%" + t + "%");
        }
        if (f.id() != null) {
            sql.append(" AND c.idConsulta = ?");
            params.add(f.id());
        }
        if (f.medico() != null && !f.medico().isBlank()) {
            sql.append(" AND m.Nome LIKE ?");
            params.add("%" + f.medico().trim() + "%");
        }
        adicionarIn(sql, params, "m.Especialidade", f.especialidades());
        adicionarIn(sql, params, "a.Nome", f.atendentes());
        if (f.pacientes() != null && !f.pacientes().isEmpty()) {
            sql.append(" AND (");
            for (int i = 0; i < f.pacientes().size(); i++) {
                sql.append(i == 0 ? "" : " OR ").append("p.Nome LIKE ?");
                params.add("%" + f.pacientes().get(i).trim() + "%");
            }
            sql.append(")");
        }
        if (f.de() != null) {
            sql.append(" AND c.Data >= ?");
            params.add(Date.valueOf(f.de()));
        }
        if (f.ate() != null) {
            sql.append(" AND c.Data <= ?");
            params.add(Date.valueOf(f.ate()));
        }
        sql.append(" ORDER BY c.Data DESC, c.HorarioComeco DESC LIMIT 500");

        try (Connection c = Database.conectar(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            return ler(ps);
        }
    }

    private static void adicionarIn(StringBuilder sql, List<Object> params, String coluna, List<String> valores) {
        if (valores == null || valores.isEmpty()) return;
        sql.append(" AND ").append(coluna).append(" IN (");
        for (int i = 0; i < valores.size(); i++) {
            sql.append(i == 0 ? "?" : ", ?");
            params.add(valores.get(i));
        }
        sql.append(")");
    }

    /** Cria a consulta; devolve o id gerado. Valida data, agenda do médico e conflito de horário. */
    public int criar(Consulta n) throws SQLException {
        return Database.transacao(c -> {
            validar(c, n);
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO Consulta (Consultorio_idConsultorio, Paciente_CPF, Medico_CRM, Atendente_CPF, Status, "
                    + "MotivoConsulta, Data, HorarioComeco, HorarioFim) VALUES (?, ?, ?, ?, 'AGENDADA', ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                preencher(ps, n);
                ps.setString(4, n.atendenteCpf());
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    rs.next();
                    return rs.getInt(1);
                }
            }
        });
    }

    /** Atualiza todos os dados de uma consulta ainda agendada. */
    public void atualizar(Consulta n) throws SQLException {
        Database.transacao(c -> {
            validar(c, n);
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE Consulta SET Consultorio_idConsultorio = ?, Paciente_CPF = ?, Medico_CRM = ?, "
                    + "MotivoConsulta = ?, Data = ?, HorarioComeco = ?, HorarioFim = ? "
                    + "WHERE idConsulta = ? AND Status = 'AGENDADA'")) {
                // ordem dos parâmetros comum com criar(): consultório, paciente, médico, (4 = livre), motivo, data, início, fim
                preencherAtualizacao(ps, n);
                if (ps.executeUpdate() == 0) throw new SQLException("Só é possível editar consultas com status Agendada.");
            }
            return null;
        });
    }

    private static void preencher(PreparedStatement ps, Consulta n) throws SQLException {
        if (n.consultorioId() == null) ps.setNull(1, java.sql.Types.INTEGER);
        else ps.setInt(1, n.consultorioId());
        ps.setString(2, n.pacienteCpf());
        ps.setString(3, n.medicoCrm());
        // índice 4 = atendente (definido pelo chamador)
        ps.setString(5, n.motivo());
        ps.setDate(6, Date.valueOf(n.data()));
        ps.setTime(7, Time.valueOf(n.inicio()));
        ps.setTime(8, Time.valueOf(n.inicio().plusMinutes(Config.DURACAO_CONSULTA_MIN)));
    }

    private static void preencherAtualizacao(PreparedStatement ps, Consulta n) throws SQLException {
        if (n.consultorioId() == null) ps.setNull(1, java.sql.Types.INTEGER);
        else ps.setInt(1, n.consultorioId());
        ps.setString(2, n.pacienteCpf());
        ps.setString(3, n.medicoCrm());
        ps.setString(4, n.motivo());
        ps.setDate(5, Date.valueOf(n.data()));
        ps.setTime(6, Time.valueOf(n.inicio()));
        ps.setTime(7, Time.valueOf(n.inicio().plusMinutes(Config.DURACAO_CONSULTA_MIN)));
        ps.setInt(8, n.id());
    }

    private void validar(Connection c, Consulta n) throws SQLException {
        if (n.data().isBefore(LocalDate.now())) throw new SQLException("A data da consulta não pode estar no passado.");
        LocalTime fim = n.inicio().plusMinutes(Config.DURACAO_CONSULTA_MIN);

        // Bloqueia a linha do médico para evitar agendamentos simultâneos no mesmo horário.
        try (PreparedStatement ps = c.prepareStatement("SELECT Ativo FROM Medico WHERE CRM = ? FOR UPDATE")) {
            ps.setString(1, n.medicoCrm());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Médico não encontrado.");
                if (rs.getInt(1) != 1) throw new SQLException("Este médico está inativo e não aceita novos agendamentos.");
            }
        }
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM AgendaMedica WHERE Medico_CRM = ? AND DiaSemana = ? AND HorarioInicio <= ? AND HorarioFim >= ?")) {
            ps.setString(1, n.medicoCrm());
            ps.setInt(2, n.data().getDayOfWeek().getValue());
            ps.setTime(3, Time.valueOf(n.inicio()));
            ps.setTime(4, Time.valueOf(fim));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                if (rs.getInt(1) == 0) throw new SQLException("O horário escolhido está fora da agenda do médico.");
            }
        }
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM Consulta WHERE Medico_CRM = ? AND Data = ? AND Status <> 'CANCELADA' "
                + "AND HorarioComeco < ? AND HorarioFim > ? AND idConsulta <> ?")) {
            ps.setString(1, n.medicoCrm());
            ps.setDate(2, Date.valueOf(n.data()));
            ps.setTime(3, Time.valueOf(fim));
            ps.setTime(4, Time.valueOf(n.inicio()));
            ps.setInt(5, n.id());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                if (rs.getInt(1) > 0) throw new SQLException("Este horário já foi ocupado por outra consulta. Escolha outro.");
            }
        }
    }

    /** Cancela uma consulta agendada. */
    public boolean cancelar(int id) throws SQLException {
        try (Connection c = Database.conectar();
             PreparedStatement ps = c.prepareStatement("UPDATE Consulta SET Status = 'CANCELADA' WHERE idConsulta = ? AND Status = 'AGENDADA'")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    /** Encerra o atendimento aplicando a assinatura eletrônica; bloqueia novas edições. */
    public boolean finalizar(int id, String crm, String assinatura) throws SQLException {
        try (Connection c = Database.conectar();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE Consulta SET Status = 'FINALIZADA', FinalizadaEm = ?, Assinatura = ? "
                     + "WHERE idConsulta = ? AND Medico_CRM = ? AND Status = 'AGENDADA'")) {
            ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            ps.setString(2, assinatura);
            ps.setInt(3, id);
            ps.setString(4, crm);
            return ps.executeUpdate() > 0;
        }
    }

    private static List<Consulta> ler(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            List<Consulta> lista = new ArrayList<>();
            while (rs.next()) {
                int consultorio = rs.getInt("Consultorio_idConsultorio");
                Integer consultorioId = rs.wasNull() ? null : consultorio;
                Timestamp fin = rs.getTimestamp("FinalizadaEm");
                lista.add(new Consulta(
                        rs.getInt("idConsulta"), consultorioId, rs.getString("Sala"),
                        rs.getString("Paciente_CPF"), rs.getString("PacienteNome"),
                        rs.getString("Medico_CRM"), rs.getString("MedicoNome"), rs.getString("Especialidade"),
                        rs.getString("Atendente_CPF"), rs.getString("AtendenteNome"),
                        rs.getString("Status"), rs.getString("MotivoConsulta"),
                        rs.getDate("Data").toLocalDate(), rs.getTime("HorarioComeco").toLocalTime(),
                        rs.getTime("HorarioFim").toLocalTime(),
                        fin == null ? null : fin.toLocalDateTime(), rs.getString("Assinatura")));
            }
            return lista;
        }
    }
}
