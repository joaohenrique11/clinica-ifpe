package com.clinica.model;

import java.time.LocalDate;

/**
 * Objeto de transferência para paciente, médico ou recepcionista.
 * Campos específicos ficam nulos quando não se aplicam ao tipo.
 */
public class Pessoa {
    public TipoPessoa tipo;
    public String cpf;
    public String nome;
    public LocalDate dataNascimento;
    public String telefones;          // separados por vírgula
    public String endereco;
    public String genero;
    public String alergias;           // paciente
    public String assistenciaEspecial; // paciente
    public String especialidade;      // médico
    public String crm;                // médico
    public boolean ativo = true;

    public Pessoa(TipoPessoa tipo) { this.tipo = tipo; }

    /** Identificador de negócio: CRM para médicos, CPF para os demais. */
    public String id() { return tipo == TipoPessoa.MEDICO ? crm : cpf; }

    public String situacao() { return ativo ? "Ativo" : "Inativo"; }
}
