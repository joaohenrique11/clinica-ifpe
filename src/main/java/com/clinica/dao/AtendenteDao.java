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

public class AtendenteDao extends PessoaDaoBase {

    private static final String SELECT =
            "SELECT a.CPF, a.Nome, a.DataNascimento, a.Genero, a.Endereco, a.Ativo, "
            + "(SELECT GROUP_CONCAT(t.NumeroTelefone ORDER BY t.NumeroTelefone SEPARATOR ', ') "
            + "   FROM TelefoneAtendente t WHERE t.Atendente_CPF = a.CPF) AS Telefones "
            + "FROM Atendente a ";

    @Override
    public List<Pessoa> buscar(String termo, boolean incluirInativos) throws SQLException {
        String sql = SELECT + "WHERE (a.Nome LIKE ? OR a.CPF LIKE ?) " + (incluirInativos ? "" : "AND a.Ativo = 1 ")
                + "ORDER BY a.Nome LIMIT 200";
        try (Connection c = Database.conectar(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, like(termo));
            ps.setString(2, likeDocumento(termo));
            return ler(ps);
        }
    }

    /** Nomes dos recepcionistas (filtro do histórico de consultas). */
    public List<String> nomes() throws SQLException {
        try (Connection c = Database.conectar(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT DISTINCT Nome FROM Atendente ORDER BY Nome")) {
            List<String> lista = new ArrayList<>();
            while (rs.next()) lista.add(rs.getString(1));
            return lista;
        }
    }

    @Override
    public Pessoa buscarPorId(String cpf) throws SQLException {
        try (Connection c = Database.conectar(); PreparedStatement ps = c.prepareStatement(SELECT + "WHERE a.CPF = ?")) {
            ps.setString(1, cpf);
            List<Pessoa> l = ler(ps);
            return l.isEmpty() ? null : l.get(0);
        }
    }

    @Override
    public void inserir(Pessoa p, String senha) throws SQLException {
        Database.transacao(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO Atendente (CPF, Nome, DataNascimento, Genero, Endereco, Ativo) VALUES (?, ?, ?, ?, ?, 1)")) {
                ps.setString(1, p.cpf);
                ps.setString(2, p.nome);
                ps.setDate(3, Date.valueOf(p.dataNascimento));
                ps.setString(4, p.genero);
                ps.setString(5, p.endereco);
                ps.executeUpdate();
            }
            gravarTelefones(c, "TelefoneAtendente", "Atendente_CPF", p.cpf, p.telefones);
            UsuarioDao.criarCredencial(c, p.cpf, TipoUsuario.ATENDENTE, senha);
            return null;
        });
    }

    @Override
    public void atualizar(Pessoa p, String novaSenha) throws SQLException {
        Database.transacao(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE Atendente SET Nome = ?, DataNascimento = ?, Genero = ?, Endereco = ? WHERE CPF = ?")) {
                ps.setString(1, p.nome);
                ps.setDate(2, Date.valueOf(p.dataNascimento));
                ps.setString(3, p.genero);
                ps.setString(4, p.endereco);
                ps.setString(5, p.cpf);
                ps.executeUpdate();
            }
            gravarTelefones(c, "TelefoneAtendente", "Atendente_CPF", p.cpf, p.telefones);
            if (novaSenha != null && !novaSenha.isBlank()) UsuarioDao.trocarSenha(c, p.cpf, novaSenha);
            return null;
        });
    }

    @Override
    public void definirAtivo(String cpf, boolean ativo) throws SQLException {
        try (Connection c = Database.conectar(); PreparedStatement ps = c.prepareStatement("UPDATE Atendente SET Ativo = ? WHERE CPF = ?")) {
            ps.setInt(1, ativo ? 1 : 0);
            ps.setString(2, cpf);
            ps.executeUpdate();
        }
    }

    private static List<Pessoa> ler(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            List<Pessoa> lista = new ArrayList<>();
            while (rs.next()) {
                Pessoa p = new Pessoa(TipoPessoa.ATENDENTE);
                p.cpf = rs.getString("CPF");
                p.nome = rs.getString("Nome");
                p.dataNascimento = rs.getDate("DataNascimento").toLocalDate();
                p.genero = rs.getString("Genero");
                p.endereco = rs.getString("Endereco");
                p.ativo = rs.getInt("Ativo") == 1;
                p.telefones = rs.getString("Telefones");
                lista.add(p);
            }
            return lista;
        }
    }
}
