package com.clinica.model;

public record UsuarioLogado(String cpf, String nome, TipoUsuario tipo, String crm, String especialidade) {
    public boolean isMedico() { return tipo == TipoUsuario.MEDICO; }

    public boolean isAtendente() { return tipo == TipoUsuario.ATENDENTE; }

    public String rotuloTipo() { return isMedico() ? "Médico" : "Recepcionista"; }
}
