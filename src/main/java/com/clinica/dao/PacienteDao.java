package com.clinica.dao;

import com.clinica.model.Pessoa;
import com.clinica.model.TipoPessoa;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PacienteDao extends PessoaDaoBase {

    private static final String SELECT =
            "SELECT p.CPF, p.Nome, p.DataNascimento, p.Genero, p.Endereco, p.AssistenciaEspecial, pr.Alergias, "
            + "(SELECT GROUP_CONCAT(t.NumeroTelefone ORDER BY t.NumeroTelefone SEPARATOR ', ') "
            + "   FROM TelefonePaciente t WHERE t.Paciente_CPF = p.CPF) AS Telefones "
            + "FROM Paciente p LEFT JOIN Prontuario pr ON pr.Paciente_CPF = p.CPF ";

    @Override
    public List<Pessoa> buscar(String termo, boolean incluirInativos) throws SQLException {
        String sql = SELECT + "WHERE p.Nome LIKE ? OR p.CPF LIKE ? ORDER BY p.Nome LIMIT 200";
        try (Connection c = Database.conectar(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, like(termo));
            ps.setString(2, likeDocumento(termo));
            try (ResultSet rs = ps.executeQuery()) {
                List<Pessoa> lista = new ArrayList<>();
                while (rs.next()) lista.add(mapear(rs));
                return lista;
            }
        }
    }

    @Override
    public Pessoa buscarPorId(String cpf) throws SQLException {
        try (Connection c = Database.conectar(); PreparedStatement ps = c.prepareStatement(SELECT + "WHERE p.CPF = ?")) {
            ps.setString(1, cpf);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        }
    }

    @Override
    public void inserir(Pessoa p, String senha) throws SQLException {
        Database.transacao(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO Paciente (CPF, Nome, DataNascimento, Genero, Endereco, AssistenciaEspecial) "
                    + "VALUES (?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, p.cpf);
                ps.setString(2, p.nome);
                ps.setDate(3, Date.valueOf(p.dataNascimento));
                ps.setString(4, p.genero);
                ps.setString(5, p.endereco);
                ps.setString(6, vazioParaNulo(p.assistenciaEspecial));
                ps.executeUpdate();
            }
            gravarProntuario(c, p);
            gravarTelefones(c, "TelefonePaciente", "Paciente_CPF", p.cpf, p.telefones);
            return null;
        });
    }

    @Override
    public void atualizar(Pessoa p, String novaSenha) throws SQLException {
        Database.transacao(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE Paciente SET Nome = ?, DataNascimento = ?, Genero = ?, Endereco = ?, AssistenciaEspecial = ? "
                    + "WHERE CPF = ?")) {
                ps.setString(1, p.nome);
                ps.setDate(2, Date.valueOf(p.dataNascimento));
                ps.setString(3, p.genero);
                ps.setString(4, p.endereco);
                ps.setString(5, vazioParaNulo(p.assistenciaEspecial));
                ps.setString(6, p.cpf);
                ps.executeUpdate();
            }
            gravarProntuario(c, p);
            gravarTelefones(c, "TelefonePaciente", "Paciente_CPF", p.cpf, p.telefones);
            return null;
        });
    }

    /** Garante a existência do prontuário do paciente e grava as alergias. */
    private static void gravarProntuario(Connection c, Pessoa p) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT IGNORE INTO Prontuario (Paciente_CPF) VALUES (?)")) {
            ps.setString(1, p.cpf);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = c.prepareStatement("UPDATE Prontuario SET Alergias = ? WHERE Paciente_CPF = ?")) {
            ps.setString(1, vazioParaNulo(p.alergias));
            ps.setString(2, p.cpf);
            ps.executeUpdate();
        }
    }

    private static String vazioParaNulo(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static Pessoa mapear(ResultSet rs) throws SQLException {
        Pessoa p = new Pessoa(TipoPessoa.PACIENTE);
        p.cpf = rs.getString("CPF");
        p.nome = rs.getString("Nome");
        p.dataNascimento = rs.getDate("DataNascimento").toLocalDate();
        p.genero = rs.getString("Genero");
        p.endereco = rs.getString("Endereco");
        p.assistenciaEspecial = rs.getString("AssistenciaEspecial");
        p.alergias = rs.getString("Alergias");
        p.telefones = rs.getString("Telefones");
        return p;
    }
}
