package com.smartenergy.smartenergy.dto;

import java.util.List;

public record ResumoResponse(
        double potenciaTotalKw,
        double energiaTotalKwh,
        int setoresLigados,
        int setoresDesligados,
        List<LeituraSetorDto> setores,
        List<AlertaDto> alertasAtivos,
        int totalAlertasAtivos,
        String ultimaAtualizacao,
        long pacotesRecebidos) {
}
