package com.clinica.model;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.Locale;

/** Faixa de atendimento semanal de um médico. diaSemana: 1 = segunda ... 7 = domingo. */
public record AgendaItem(int id, String crm, int diaSemana, LocalTime inicio, LocalTime fim) {
    public String nomeDia() {
        String n = DayOfWeek.of(diaSemana).getDisplayName(TextStyle.FULL, Locale.forLanguageTag("pt-BR"));
        return Character.toUpperCase(n.charAt(0)) + n.substring(1);
    }
}
