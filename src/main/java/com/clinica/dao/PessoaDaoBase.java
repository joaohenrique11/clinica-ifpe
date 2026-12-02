package com.clinica.dao;

import com.clinica.util.Validacao;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/** Utilitários compartilhados pelos DAOs de pessoas. */
abstract class PessoaDaoBase implements PessoaDao {

    /** Substitui todos os telefones da pessoa pelos informados (separados por vírgula). */
    protected static void gravarTelefones(Connection c, String tabela, String colunaId, String id, String telefones)
            throws SQLException {
        try (PreparedStatement del = c.prepareStatement("DELETE FROM " + tabela + " WHERE " + colunaId + " = ?")) {
            del.setString(1, id);
            del.executeUpdate();
        }
        try (PreparedStatement ins = c.prepareStatement(
                "INSERT INTO " + tabela + " (" + colunaId + ", NumeroTelefone) VALUES (?, ?)")) {
            for (String t : Validacao.listaTelefones(telefones)) {
                ins.setString(1, id);
                ins.setString(2, t);
                ins.addBatch();
            }
            ins.executeBatch();
        }
    }

    protected static String like(String termo) {
        return "%" + (termo == null ? "" : termo.trim()) + "%";
    }

    /** Termo numérico para busca em CPF (ignora pontuação quando há dígitos). */
    protected static String likeDocumento(String termo) {
        String d = Validacao.digitos(termo);
        return d.isEmpty() ? like(termo) : "%" + d + "%";
    }

    @Override
    public void definirAtivo(String id, boolean ativo) throws SQLException {
        throw new UnsupportedOperationException("Este cadastro não possui inativação.");
    }
}
