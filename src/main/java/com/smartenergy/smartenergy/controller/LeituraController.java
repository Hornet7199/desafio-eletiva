package com.smartenergy.smartenergy.controller;

import com.smartenergy.smartenergy.dto.LeituraProcessadaRequest;
import com.smartenergy.smartenergy.dto.LeituraSetorDto;
import com.smartenergy.smartenergy.dto.LeiturasAtuaisResponse;
import com.smartenergy.smartenergy.dto.ResumoResponse;
import com.smartenergy.smartenergy.service.LeituraService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/leituras")
public class LeituraController {

    private final LeituraService leituraService;

    public LeituraController(LeituraService leituraService) {
        this.leituraService = leituraService;
    }

    /** Recebe os dados processados pelo Node-RED. */
    @PostMapping
    public ResponseEntity<Map<String, Object>> receber(@Valid @RequestBody LeituraProcessadaRequest requisicao) {
        leituraService.registrar(requisicao);
        return ResponseEntity.accepted().body(Map.of(
                "mensagem", "Leituras registradas",
                "quantidade", requisicao.leituras().size()));
    }

    @GetMapping("/atuais")
    public LeiturasAtuaisResponse atuais() {
        return leituraService.buscarAtuais();
    }

    /** Historico recente. Opcional: ?setor=PRODUCAO */
    @GetMapping("/historico")
    public Map<String, List<LeituraSetorDto>> historico(@RequestParam(required = false) String setor) {
        return leituraService.buscarHistorico(setor);
    }

    @GetMapping("/resumo")
    public ResumoResponse resumo() {
        return leituraService.buscarResumo();
    }
}
