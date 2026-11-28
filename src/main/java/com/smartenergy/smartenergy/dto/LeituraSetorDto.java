package com.smartenergy.smartenergy.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * Leitura de um setor ja processada pelo Node-RED.
 */
public record LeituraSetorDto(
        @NotBlank String setor,
        @NotNull @PositiveOrZero Double potenciaKw,
        @NotNull @PositiveOrZero Double energiaKwh,
        @NotBlank @Pattern(regexp = "LIGADO|DESLIGADO", message = "deve ser LIGADO ou DESLIGADO") String status,
        @NotBlank String timestamp,
        Boolean alerta) {
}
