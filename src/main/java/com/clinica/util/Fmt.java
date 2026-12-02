package com.clinica.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Formatação de datas/horas no padrão brasileiro. */
public final class Fmt {
    public static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    public static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    public static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Fmt() {}

    public static String data(LocalDate d) { return d == null ? "" : DATA.format(d); }

    public static String hora(LocalTime t) { return t == null ? "" : HORA.format(t); }

    public static String dataHora(LocalDateTime d) { return d == null ? "" : DATA_HORA.format(d); }

    public static String nvl(String s) { return s == null ? "" : s; }
}
