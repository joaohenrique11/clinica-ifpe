package com.clinica.dao;

import com.clinica.model.Pessoa;
import java.sql.SQLException;
import java.util.List;

/** Operações comuns de cadastro para paciente, médico e recepcionista. */
public interface PessoaDao {
    List<Pessoa> buscar(String termo, boolean incluirInativos) throws SQLException;

    Pessoa buscarPorId(String id) throws SQLException;

    /** @param senha senha de acesso (ignorada para pacientes) */
    void inserir(Pessoa p, String senha) throws SQLException;

    /** @param novaSenha opcional; se vazia mantém a senha atual (ignorada para pacientes) */
    void atualizar(Pessoa p, String novaSenha) throws SQLException;

    /** Inativa ou reativa o perfil (apenas médicos e recepcionistas). */
    void definirAtivo(String id, boolean ativo) throws SQLException;
}
