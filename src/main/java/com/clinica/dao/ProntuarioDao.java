package com.clinica.dao;

import com.clinica.model.Evolucao;
import com.clinica.model.Exame;
import com.clinica.model.Prescricao;
import com.clinica.model.RegistroHistorico;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Registros clínicos de uma consulta. Todas as inserções só funcionam enquanto a consulta
 * está com status AGENDADA: depois de finalizada (assinada) o prontuário fica bloqueado.
 */
public class ProntuarioDao {
    private static final String BLOQUEADO = "Atendimento já finalizado: os registros não podem mais ser alterados.";

    // ---------------------------------------------------------------- Evolução
    public List<Evolucao> evolucoes(int consultaId) throws SQLException {
        try (Connection c = Database.conectar();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT idEvolucao, Anotacoes, CID, RegistradaEm FROM Evolucao WHERE Consulta_idConsulta = ? "
                     + "ORDER BY RegistradaEm DESC, idEvolucao DESC")) {
            ps.setInt(1, consultaId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Evolucao> l = new ArrayList<>();
                while (rs.next()) l.add(new Evolucao(rs.getInt(1), consultaId, rs.getString(2), rs.getString(3), data(rs.getTimestamp(4))));
                return l;
            }
        }
    }

    public void adicionarEvolucao(int consultaId, String anotacoes, String cid) throws SQLException {
        executarInsercao("INSERT INTO Evolucao (Consulta_idConsulta, Anotacoes, CID) "
                + "SELECT idConsulta, ?, ? FROM Consulta WHERE idConsulta = ? AND Status = 'AGENDADA'",
                anotacoes, cid == null || cid.isBlank() ? null : cid.trim().toUpperCase(), consultaId);
    }

    // ------------------------------------------------------------- Prescrição
    public List<Prescricao> prescricoes(int consultaId) throws SQLException {
        try (Connection c = Database.conectar();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT idPrescricao, Medicamento, Dosagem, Posologia, CriadoEm FROM Prescricao "
                     + "WHERE Consulta_idConsulta = ? ORDER BY idPrescricao")) {
            ps.setInt(1, consultaId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Prescricao> l = new ArrayList<>();
                while (rs.next()) l.add(new Prescricao(rs.getInt(1), consultaId, rs.getString(2), rs.getString(3), rs.getString(4), data(rs.getTimestamp(5))));
                return l;
            }
        }
    }

    public void adicionarPrescricao(int consultaId, String medicamento, String dosagem, String posologia) throws SQLException {
        executarInsercao("INSERT INTO Prescricao (Consulta_idConsulta, Medicamento, Dosagem, Posologia) "
                + "SELECT idConsulta, ?, ?, ? FROM Consulta WHERE idConsulta = ? AND Status = 'AGENDADA'",
                medicamento, dosagem, posologia == null || posologia.isBlank() ? null : posologia, consultaId);
    }

    // ------------------------------------------------------------------ Exames
    public List<Exame> exames(int consultaId) throws SQLException {
        try (Connection c = Database.conectar();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT idExame, Tipo, Descricao, CriadoEm FROM ExameSolicitado WHERE Consulta_idConsulta = ? ORDER BY idExame")) {
            ps.setInt(1, consultaId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Exame> l = new ArrayList<>();
                while (rs.next()) l.add(new Exame(rs.getInt(1), consultaId, rs.getString(2), rs.getString(3), data(rs.getTimestamp(4))));
                return l;
            }
        }
    }

    public void adicionarExame(int consultaId, String tipo, String descricao) throws SQLException {
        executarInsercao("INSERT INTO ExameSolicitado (Consulta_idConsulta, Tipo, Descricao) "
                + "SELECT idConsulta, ?, ? FROM Consulta WHERE idConsulta = ? AND Status = 'AGENDADA'",
                tipo, descricao, consultaId);
    }

    // --------------------------------------------------------------- Histórico
    /** Todos os registros clínicos do paciente (evoluções, receitas e exames), do mais recente ao mais antigo. */
    public List<RegistroHistorico> historicoDoPaciente(String pacienteCpf) throws SQLException {
        String sql = "SELECT ts, tipo, medico, detalhe, consulta FROM ("
                + " SELECT e.RegistradaEm AS ts, 'Evolução clínica' AS tipo, m.Nome AS medico, "
                + "   CONCAT(COALESCE(CONCAT('[CID ', e.CID, '] '), ''), e.Anotacoes) AS detalhe, c.idConsulta AS consulta "
                + "   FROM Evolucao e JOIN Consulta c ON c.idConsulta = e.Consulta_idConsulta "
                + "   JOIN Medico m ON m.CRM = c.Medico_CRM WHERE c.Paciente_CPF = ? "
                + " UNION ALL "
                + " SELECT r.CriadoEm, 'Prescrição', m.Nome, "
                + "   CONCAT(r.Medicamento, ' — ', r.Dosagem, COALESCE(CONCAT(' — ', r.Posologia), '')), c.idConsulta "
                + "   FROM Prescricao r JOIN Consulta c ON c.idConsulta = r.Consulta_idConsulta "
                + "   JOIN Medico m ON m.CRM = c.Medico_CRM WHERE c.Paciente_CPF = ? "
                + " UNION ALL "
                + " SELECT x.CriadoEm, 'Exame solicitado', m.Nome, CONCAT(x.Tipo, ': ', x.Descricao), c.idConsulta "
                + "   FROM ExameSolicitado x JOIN Consulta c ON c.idConsulta = x.Consulta_idConsulta "
                + "   JOIN Medico m ON m.CRM = c.Medico_CRM WHERE c.Paciente_CPF = ? "
                + ") h ORDER BY ts DESC";
        try (Connection c = Database.conectar(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, pacienteCpf);
            ps.setString(2, pacienteCpf);
            ps.setString(3, pacienteCpf);
            try (ResultSet rs = ps.executeQuery()) {
                List<RegistroHistorico> l = new ArrayList<>();
                while (rs.next()) l.add(new RegistroHistorico(data(rs.getTimestamp(1)), rs.getString(2), rs.getString(3), rs.getString(4), rs.getInt(5)));
                return l;
            }
        }
    }

    // ----------------------------------------------------------------- Interno
    /** Executa INSERT ... SELECT; os últimos parâmetros são sempre o id da consulta (Integer). */
    private static void executarInsercao(String sql, Object... params) throws SQLException {
        try (Connection c = Database.conectar(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            if (ps.executeUpdate() == 0) throw new SQLException(BLOQUEADO);
        }
    }

    private static LocalDateTime data(Timestamp t) { return t == null ? null : t.toLocalDateTime(); }
}
