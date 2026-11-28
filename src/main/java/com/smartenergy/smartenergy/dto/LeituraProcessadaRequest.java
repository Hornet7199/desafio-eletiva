package com.smartenergy.smartenergy.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.util.List;

/**
 * Corpo do POST /api/leituras enviado pelo Node-RED.
 */
public record LeituraProcessadaRequest(
        @NotEmpty List<@Valid @NotNull LeituraSetorDto> leituras,
        @NotNull @PositiveOrZero Double potenciaTotalKw,
        List<AlertaDto> alertas,
        String processadoEm) {
}
