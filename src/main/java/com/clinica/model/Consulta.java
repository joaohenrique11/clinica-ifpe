package com.clinica.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record Consulta(
        int id,
        Integer consultorioId,
        String consultorioSala,
        String pacienteCpf,
        String pacienteNome,
        String medicoCrm,
        String medicoNome,
        String especialidade,
        String atendenteCpf,
        String atendenteNome,
        String status,
        String motivo,
        LocalDate data,
        LocalTime inicio,
        LocalTime fim,
        LocalDateTime finalizadaEm,
        String assinatura) {

    public static final String AGENDADA = "AGENDADA";
    public static final String CANCELADA = "CANCELADA";
    public static final String FINALIZADA = "FINALIZADA";

    public String statusRotulo() {
        return switch (status) {
            case AGENDADA -> "Agendada";
            case CANCELADA -> "Cancelada";
            case FINALIZADA -> "Finalizada";
            default -> status;
        };
    }
}
