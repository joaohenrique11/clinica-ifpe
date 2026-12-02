package com.clinica.model;

import java.time.LocalDateTime;

public record Prescricao(int id, int consultaId, String medicamento, String dosagem, String posologia, LocalDateTime em) {}
