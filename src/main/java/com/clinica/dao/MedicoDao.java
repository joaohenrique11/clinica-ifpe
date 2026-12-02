package com.clinica.dao;

import com.clinica.model.Pessoa;
import com.clinica.model.TipoPessoa;
import com.clinica.model.TipoUsuario;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class MedicoDao extends PessoaDaoBase {

    private static final String SELECT =
            "SELECT m.CRM, m.CPF, m.Nome, m.DataNascimento, m.Genero, m.Endereco, m.Especialidade, m.Ativo, "
            + "(SELECT GROUP_CONCAT(t.NumeroTelefone ORDER BY t.NumeroTelefone SEPARATOR ', ') "
            + "   FROM TelefoneMedico t WHERE t.Medico_CRM = m.CRM) AS Telefones "
            + "FROM Medico m ";

    @Override
    public List<Pessoa> buscar(String termo, boolean incluirInativos) throws SQLException {
        String sql = SELECT + "WHERE (m.Nome LIKE ? OR m.CRM LIKE ? OR m.CPF LIKE ? OR m.Especialidade LIKE ?) "
                + (incluirInativos ? "" : "AND m.Ativo = 1 ") + "ORDER BY m.Nome LIMIT 200";
        try (Connection c = Database.conectar(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, like(termo));
            ps.setString(2, like(termo));
            ps.setString(3, likeDocumento(termo));
            ps.setString(4, like(termo));
            return ler(ps);
        }
    }

    /** Médicos ativos da especialidade (usado no agendamento). */
    public List<Pessoa> porEspecialidade(String especialidade) throws SQLException {
        try (Connection c = Database.conectar();
             PreparedStatement ps = c.prepareStatement(SELECT + "WHERE m.Especialidade = ? AND m.Ativo = 1 ORDER BY m.Nome")) {
            ps.setString(1, especialidade);
            return ler(ps);
        }
    }

    /** Especialidades dos médicos ativos. */
    public List<String> especialidades(boolean apenasAtivos) throws SQLException {
        String sql = "SELECT DISTINCT Especialidade FROM Medico " + (apenasAtivos ? "WHERE Ativo = 1 " : "")
                + "ORDER BY Especialidade";
        try (Connection c = Database.conectar(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            List<String> lista = new ArrayList<>();
            while (rs.next()) lista.add(rs.getString(1));
            return lista;
        }
    }

    @Override
    public Pessoa buscarPorId(String crm) throws SQLException {
        try (Connection c = Database.conectar(); PreparedStatement ps = c.prepareStatement(SELECT + "WHERE m.CRM = ?")) {
            ps.setString(1, crm);
            List<Pessoa> l = ler(ps);
            return l.isEmpty() ? null : l.get(0);
        }
    }

    @Override
    public void inserir(Pessoa p, String senha) throws SQLException {
        Database.transacao(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO Medico (CRM, CPF, Nome, DataNascimento, Genero, Endereco, Especialidade, Ativo) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, 1)")) {
                ps.setString(1, p.crm);
                ps.setString(2, p.cpf);
                ps.setString(3, p.nome);
                ps.setDate(4, Date.valueOf(p.dataNascimento));
                ps.setString(5, p.genero);
                ps.setString(6, p.endereco);
                ps.setString(7, p.especialidade);
                ps.executeUpdate();
            }
            gravarTelefones(c, "TelefoneMedico", "Medico_CRM", p.crm, p.telefones);
            UsuarioDao.criarCredencial(c, p.cpf, TipoUsuario.MEDICO, senha);
            return null;
        });
    }

    @Override
    public void atualizar(Pessoa p, String novaSenha) throws SQLException {
        Database.transacao(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE Medico SET Nome = ?, DataNascimento = ?, Genero = ?, Endereco = ?, Especialidade = ? "
                    + "WHERE CRM = ?")) {
                ps.setString(1, p.nome);
                ps.setDate(2, Date.valueOf(p.dataNascimento));
                ps.setString(3, p.genero);
                ps.setString(4, p.endereco);
                ps.setString(5, p.especialidade);
                ps.setString(6, p.crm);
                ps.executeUpdate();
            }
            gravarTelefones(c, "TelefoneMedico", "Medico_CRM", p.crm, p.telefones);
            if (novaSenha != null && !novaSenha.isBlank()) UsuarioDao.trocarSenha(c, p.cpf, novaSenha);
            return null;
        });
    }

    /** Inativar impede novos acessos e agendamentos; o histórico de prontuários é mantido. */
    @Override
    public void definirAtivo(String crm, boolean ativo) throws SQLException {
        try (Connection c = Database.conectar(); PreparedStatement ps = c.prepareStatement("UPDATE Medico SET Ativo = ? WHERE CRM = ?")) {
            ps.setInt(1, ativo ? 1 : 0);
            ps.setString(2, crm);
            ps.executeUpdate();
        }
    }

    private static List<Pessoa> ler(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            List<Pessoa> lista = new ArrayList<>();
            while (rs.next()) {
                Pessoa p = new Pessoa(TipoPessoa.MEDICO);
                p.crm = rs.getString("CRM");
                p.cpf = rs.getString("CPF");
                p.nome = rs.getString("Nome");
                p.dataNascimento = rs.getDate("DataNascimento").toLocalDate();
                p.genero = rs.getString("Genero");
                p.endereco = rs.getString("Endereco");
                p.especialidade = rs.getString("Especialidade");
                p.ativo = rs.getInt("Ativo") == 1;
                p.telefones = rs.getString("Telefones");
                lista.add(p);
            }
            return lista;
        }
    }
}
