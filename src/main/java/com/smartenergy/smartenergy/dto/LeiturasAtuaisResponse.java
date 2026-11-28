package com.smartenergy.smartenergy.dto;

import java.util.List;

public record LeiturasAtuaisResponse(
        List<LeituraSetorDto> leituras,
        double potenciaTotalKw,
        String ultimaAtualizacao) {
}
