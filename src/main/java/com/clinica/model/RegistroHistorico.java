package com.clinica.model;

import java.time.LocalDateTime;

/** Linha do histórico cronológico do paciente (evolução, receita ou exame). */
public record RegistroHistorico(LocalDateTime em, String tipo, String medico, String detalhe, int consultaId) {}
