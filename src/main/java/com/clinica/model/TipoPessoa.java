package com.clinica.model;

public enum TipoPessoa {
    PACIENTE("Paciente"), MEDICO("Médico"), ATENDENTE("Recepcionista");

    private final String rotulo;

    TipoPessoa(String rotulo) { this.rotulo = rotulo; }

    public String rotulo() { return rotulo; }
}
