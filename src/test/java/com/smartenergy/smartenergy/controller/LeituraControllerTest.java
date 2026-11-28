package com.smartenergy.smartenergy.controller;

import com.smartenergy.smartenergy.service.LeituraService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LeituraControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void configurar() {
        mockMvc = MockMvcBuilders.standaloneSetup(new LeituraController(new LeituraService()))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    private String pacote(String timestampProducao, double potenciaProducao) {
        return """
                {
                  "leituras": [
                    {"setor":"PRODUCAO","potenciaKw":%s,"energiaKwh":1.2,"status":"LIGADO","timestamp":"%s","alerta":%s},
                    {"setor":"ILUMINACAO","potenciaKw":0,"energiaKwh":0.3,"status":"DESLIGADO","timestamp":"2026-11-28T10:00:00","alerta":false}
                  ],
                  "potenciaTotalKw": %s,
                  "alertas": %s,
                  "processadoEm": "2026-11-28T13:00:05.000Z"
                }
                """.formatted(potenciaProducao, timestampProducao, potenciaProducao > 6,
                potenciaProducao,
                potenciaProducao > 6
                        ? "[{\"setor\":\"PRODUCAO\",\"tipo\":\"CONSUMO_ACIMA_DO_LIMITE\",\"potenciaKw\":"
                          + potenciaProducao + ",\"limiteKw\":6,\"mensagem\":\"teste\"}]"
                        : "[]");
    }

    @Test
    void recebeLeiturasEDisponibilizaNosGets() throws Exception {
        mockMvc.perform(post("/api/leituras").contentType(MediaType.APPLICATION_JSON)
                        .content(pacote("2026-11-28T10:00:00", 5.1)))
                .andExpect(status().isAccepted());
        // Mesmo timestamp de ILUMINACAO: nao duplica no historico
        mockMvc.perform(post("/api/leituras").contentType(MediaType.APPLICATION_JSON)
                        .content(pacote("2026-11-28T10:00:05", 6.8)))
                .andExpect(status().isAccepted());

        mockMvc.perform(get("/api/leituras/atuais"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leituras.length()").value(2))
                .andExpect(jsonPath("$.potenciaTotalKw").value(6.8));

        mockMvc.perform(get("/api/leituras/historico"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.PRODUCAO.length()").value(2))
                .andExpect(jsonPath("$.ILUMINACAO.length()").value(1))
                .andExpect(jsonPath("$.REFRIGERACAO.length()").value(0));

        mockMvc.perform(get("/api/leituras/resumo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.setoresLigados").value(1))
                .andExpect(jsonPath("$.setoresDesligados").value(1))
                .andExpect(jsonPath("$.totalAlertasAtivos").value(1))
                .andExpect(jsonPath("$.alertasAtivos[0].setor").value("PRODUCAO"))
                .andExpect(jsonPath("$.energiaTotalKwh").value(1.5))
                .andExpect(jsonPath("$.pacotesRecebidos").value(2));
    }

    @Test
    void historicoGuardaNoMaximo30LeiturasPorSetor() throws Exception {
        for (int i = 0; i < 40; i++) {
            String ts = "2026-11-28T10:%02d:00".formatted(i);
            mockMvc.perform(post("/api/leituras").contentType(MediaType.APPLICATION_JSON)
                            .content(pacote(ts, 5.0)))
                    .andExpect(status().isAccepted());
        }
        mockMvc.perform(get("/api/leituras/historico").param("setor", "producao"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.PRODUCAO.length()").value(30))
                .andExpect(jsonPath("$.PRODUCAO[0].timestamp").value("2026-11-28T10:10:00"));
    }

    @Test
    void rejeitaDadosInvalidos() throws Exception {
        mockMvc.perform(post("/api/leituras").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"leituras\":[],\"potenciaTotalKw\":1}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/leituras").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"leituras\":[{\"setor\":\"PRODUCAO\",\"potenciaKw\":-1,\"energiaKwh\":1,"
                                + "\"status\":\"LIGADO\",\"timestamp\":\"x\"}],\"potenciaTotalKw\":1}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/leituras").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"leituras\":[{\"setor\":\"CALDEIRA\",\"potenciaKw\":1,\"energiaKwh\":1,"
                                + "\"status\":\"LIGADO\",\"timestamp\":\"x\"}],\"potenciaTotalKw\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").value("Setor desconhecido: CALDEIRA"));

        mockMvc.perform(post("/api/leituras").contentType(MediaType.APPLICATION_JSON).content("nao e json"))
                .andExpect(status().isBadRequest());
    }
}
