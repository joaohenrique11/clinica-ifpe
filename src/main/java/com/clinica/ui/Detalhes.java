package com.clinica.ui;

import com.clinica.model.Consulta;
import com.clinica.model.Pessoa;
import com.clinica.model.TipoPessoa;
import com.clinica.util.Fmt;
import com.clinica.util.Validacao;
import java.util.LinkedHashMap;
import java.util.Map;

/** Monta os dados exibidos nas janelas de detalhes. */
final class Detalhes {
    private Detalhes() {}

    static Map<String, String> consulta(Consulta c) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Nº da consulta", String.valueOf(c.id()));
        m.put("Status", c.statusRotulo());
        m.put("Data", Fmt.data(c.data()));
        m.put("Horário", Fmt.hora(c.inicio()) + " – " + Fmt.hora(c.fim()));
        m.put("Paciente", c.pacienteNome() + " (CPF " + Validacao.formatarCpf(c.pacienteCpf()) + ")");
        m.put("Médico", c.medicoNome() + " (CRM " + c.medicoCrm() + ")");
        m.put("Especialidade", c.especialidade());
        m.put("Recepcionista", c.atendenteNome());
        m.put("Consultório", c.consultorioSala());
        m.put("Queixa principal", c.motivo());
        m.put("Finalizada em", Fmt.dataHora(c.finalizadaEm()));
        m.put("Assinatura eletrônica", c.assinatura());
        return m;
    }

    static Map<String, String> pessoa(Pessoa p) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Tipo", p.tipo.rotulo());
        m.put("Nome", p.nome);
        m.put("CPF", Validacao.formatarCpf(p.cpf));
        if (p.tipo == TipoPessoa.MEDICO) {
            m.put("CRM", p.crm);
            m.put("Especialidade", p.especialidade);
        }
        m.put("Data de nascimento", Fmt.data(p.dataNascimento));
        m.put("Gênero", p.genero);
        m.put("Telefone(s)", p.telefones);
        m.put("Endereço", p.endereco);
        if (p.tipo == TipoPessoa.PACIENTE) {
            m.put("Alergias graves", p.alergias);
            m.put("Assistência especial", p.assistenciaEspecial);
        } else {
            m.put("Situação", p.situacao());
        }
        return m;
    }
}
