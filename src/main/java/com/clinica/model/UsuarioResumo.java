package com.clinica.model;

/** Linha do histórico de usuários cadastrados (visão vw_usuarios). */
public record UsuarioResumo(String tipo, String id, String nome, String cpf, String especialidade, boolean ativo) {
    public String tipoRotulo() {
        return switch (tipo) {
            case "PACIENTE" -> "Paciente";
            case "MEDICO" -> "Médico";
            case "ATENDENTE" -> "Recepcionista";
            default -> tipo;
        };
    }
}
