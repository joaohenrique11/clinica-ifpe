package com.clinica.model;

import java.time.LocalDate;
import java.util.List;

/** Filtros do histórico de consultas. Campos nulos/vazios são ignorados. */
public record FiltroConsulta(
        String textoGeral,
        Integer id,
        String medico,
        List<String> especialidades,
        List<String> atendentes,
        List<String> pacientes,
        LocalDate de,
        LocalDate ate) {}
