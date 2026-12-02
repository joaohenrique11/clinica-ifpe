package com.clinica.model;

import java.time.LocalDateTime;

public record Exame(int id, int consultaId, String tipo, String descricao, LocalDateTime em) {}
