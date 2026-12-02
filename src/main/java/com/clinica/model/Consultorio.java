package com.clinica.model;

public record Consultorio(int id, String sala) {
    @Override
    public String toString() { return sala; }
}
