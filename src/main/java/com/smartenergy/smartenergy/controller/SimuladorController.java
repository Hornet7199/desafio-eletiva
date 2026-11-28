package com.smartenergy.smartenergy.controller;

import com.smartenergy.smartenergy.model.Setor;
import com.smartenergy.smartenergy.simulator.SimuladorEnergia;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Controle simples do emulador para a demonstracao: ligar ou desligar um setor.
 *  POST /api/simulador/setores/ILUMINACAO/desligar
 *  POST /api/simulador/setores/ILUMINACAO/ligar
 */
@RestController
@RequestMapping("/api/simulador/setores")
public class SimuladorController {

    private final SimuladorEnergia simulador;

    public SimuladorController(SimuladorEnergia simulador) {
        this.simulador = simulador;
    }

    @GetMapping
    public Map<String, Boolean> desligadosManualmente() {
        return simulador.estadoManual();
    }

    @PostMapping("/{setor}/ligar")
    public Map<String, String> ligar(@PathVariable String setor) {
        Setor alvo = Setor.deTexto(setor);
        simulador.ligar(alvo);
        return Map.of("setor", alvo.name(), "comando", "LIGAR");
    }

    @PostMapping("/{setor}/desligar")
    public Map<String, String> desligar(@PathVariable String setor) {
        Setor alvo = Setor.deTexto(setor);
        simulador.desligar(alvo);
        return Map.of("setor", alvo.name(), "comando", "DESLIGAR");
    }
}
