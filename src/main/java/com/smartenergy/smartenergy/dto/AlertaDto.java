package com.smartenergy.smartenergy.dto;

/**
 * Situacao de consumo anormal identificada pelo Function Node do Node-RED.
 */
public record AlertaDto(
        String setor,
        String tipo,
        Double potenciaKw,
        Double limiteKw,
        String mensagem) {
}
