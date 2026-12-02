package com.clinica.dao;

import com.clinica.model.TipoUsuario;
import com.clinica.model.UsuarioLogado;
import com.clinica.model.UsuarioResumo;
import com.clinica.util.Senha;
import com.clinica.util.Validacao;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Autenticação e consulta de usuários cadastrados. */
public class UsuarioDao {

    /** Falha de login com mensagem apropriada para o usuário. */
    public static class AutenticacaoException extends Exception {
        public AutenticacaoException(String msg) { super(msg); }
    }

    public UsuarioLogado autenticar(String cpfDigitado, String senha) throws SQLException, AutenticacaoException {
        String cpf = Validacao.digitos(cpfDigitado);
        String tipoStr;
        String hash;
        try (Connection c = Database.conectar();
             PreparedStatement ps = c.prepareStatement("SELECT Tipo, SenhaHash FROM Usuario WHERE CPF = ?")) {
            ps.setString(1, cpf);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new AutenticacaoException("CPF ou senha inválidos.");
                tipoStr = rs.getString("Tipo");
                hash = rs.getString("SenhaHash");
            }
            if (!Senha.confere(senha, hash)) throw new AutenticacaoException("CPF ou senha inválidos.");

            TipoUsuario tipo = TipoUsuario.valueOf(tipoStr);
            String sql = tipo == TipoUsuario.MEDICO
                    ? "SELECT Nome, Ativo, CRM, Especialidade FROM Medico WHERE CPF = ?"
                    : "SELECT Nome, Ativo, NULL AS CRM, NULL AS Especialidade FROM Atendente WHERE CPF = ?";
            try (PreparedStatement ps2 = c.prepareStatement(sql)) {
                ps2.setString(1, cpf);
                try (ResultSet rs = ps2.executeQuery()) {
                    if (!rs.next()) throw new AutenticacaoException("Cadastro não encontrado para este usuário.");
                    if (rs.getInt("Ativo") != 1) {
                        throw new AutenticacaoException("Este perfil está inativo. Procure a recepção da clínica.");
                    }
                    return new UsuarioLogado(cpf, rs.getString("Nome"), tipo, rs.getString("CRM"), rs.getString("Especialidade"));
                }
            }
        }
    }

    /** Cadastra credenciais dentro de uma transação existente. */
    static void criarCredencial(Connection c, String cpf, TipoUsuario tipo, String senha) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO Usuario (CPF, Tipo, SenhaHash) VALUES (?, ?, ?)")) {
            ps.setString(1, cpf);
            ps.setString(2, tipo.name());
            ps.setString(3, Senha.gerarHash(senha));
            ps.executeUpdate();
        }
    }

    static void trocarSenha(Connection c, String cpf, String novaSenha) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE Usuario SET SenhaHash = ? WHERE CPF = ?")) {
            ps.setString(1, Senha.gerarHash(novaSenha));
            ps.setString(2, cpf);
            ps.executeUpdate();
        }
    }

    /**
     * Histórico de usuários cadastrados.
     *
     * @param nome         trecho do nome (opcional)
     * @param tipo         PACIENTE, ATENDENTE, MEDICO ou null para todos
     * @param especialidade especialidade exata (médicos) ou null
     * @param id           trecho do id (CPF ou CRM) (opcional)
     */
    public List<UsuarioResumo> buscar(String nome, String tipo, String especialidade, String id) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT Tipo, IdUsuario, Nome, CPF, Especialidade, Ativo FROM vw_usuarios WHERE 1 = 1");
        List<String> params = new ArrayList<>();
        if (nome != null && !nome.isBlank()) {
            sql.append(" AND Nome LIKE ?");
            params.add("%" + nome.trim() + "%");
        }
        if (tipo != null && !tipo.isBlank()) {
            sql.append(" AND Tipo = ?");
            params.add(tipo);
        }
        if (especialidade != null && !especialidade.isBlank()) {
            sql.append(" AND Especialidade = ?");
            params.add(especialidade);
        }
        if (id != null && !id.isBlank()) {
            String d = Validacao.digitos(id);
            sql.append(" AND (IdUsuario LIKE ? OR CPF LIKE ?)");
            params.add("%" + id.trim() + "%");
            params.add("%" + (d.isEmpty() ? id.trim() : d) + "%");
        }
        sql.append(" ORDER BY Nome LIMIT 300");
        try (Connection c = Database.conectar(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setString(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                List<UsuarioResumo> lista = new ArrayList<>();
                while (rs.next()) {
                    lista.add(new UsuarioResumo(rs.getString("Tipo"), rs.getString("IdUsuario"), rs.getString("Nome"),
                            rs.getString("CPF"), rs.getString("Especialidade"), rs.getInt("Ativo") == 1));
                }
                return lista;
            }
        }
    }
}
