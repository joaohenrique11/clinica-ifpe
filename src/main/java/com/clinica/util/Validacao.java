package com.clinica.util;

import java.util.ArrayList;
import java.util.List;

/** Validações e formatações de documentos. */
public final class Validacao {
    private Validacao() {}

    public static String digitos(String s) {
        return s == null ? "" : s.replaceAll("\\D", "");
    }

    /** Valida CPF pelos dígitos verificadores. */
    public static boolean cpfValido(String cpf) {
        String d = digitos(cpf);
        if (d.length() != 11 || d.chars().distinct().count() == 1) return false;
        return digito(d, 9) == d.charAt(9) - '0' && digito(d, 10) == d.charAt(10) - '0';
    }

    private static int digito(String d, int n) {
        int soma = 0;
        for (int i = 0; i < n; i++) soma += (d.charAt(i) - '0') * (n + 1 - i);
        int r = (soma * 10) % 11;
        return r == 10 ? 0 : r;
    }

    public static String formatarCpf(String cpf) {
        String d = digitos(cpf);
        if (d.length() != 11) return Fmt.nvl(cpf);
        return d.substring(0, 3) + "." + d.substring(3, 6) + "." + d.substring(6, 9) + "-" + d.substring(9);
    }

    /** CRM: letras/números, barra ou hífen, de 4 a 20 caracteres (ex.: 12345/PE). */
    public static boolean crmValido(String crm) {
        return crm != null && crm.trim().matches("[A-Za-z0-9/\\-]{4,20}");
    }

    /** CID-10: letra + 2 dígitos, opcionalmente ponto + 1-2 caracteres (ex.: J00, A09.0). */
    public static boolean cidValido(String cid) {
        return cid != null && cid.trim().matches("(?i)[A-Z][0-9]{2}(\\.[0-9A-Z]{1,2})?");
    }

    /** Separa vários telefones digitados com vírgula/ponto e vírgula. */
    public static List<String> listaTelefones(String telefones) {
        List<String> lista = new ArrayList<>();
        if (telefones == null) return lista;
        for (String t : telefones.split("[,;]")) {
            String limpo = t.trim();
            if (!limpo.isEmpty() && !lista.contains(limpo)) lista.add(limpo);
        }
        return lista;
    }

    /** Todos os telefones devem ter entre 8 e 13 dígitos. */
    public static boolean telefonesValidos(String telefones) {
        List<String> lista = listaTelefones(telefones);
        if (lista.isEmpty()) return false;
        for (String t : lista) {
            int n = digitos(t).length();
            if (n < 8 || n > 13 || t.length() > 25) return false;
        }
        return true;
    }
}
