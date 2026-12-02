package com.clinica.model;

import java.time.LocalDateTime;

public record Evolucao(int id, int consultaId, String anotacoes, String cid, LocalDateTime em) {}
