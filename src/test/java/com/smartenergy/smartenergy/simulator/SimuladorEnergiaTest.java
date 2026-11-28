package com.smartenergy.smartenergy.simulator;

import com.smartenergy.smartenergy.model.LeituraEnergia;
import com.smartenergy.smartenergy.model.Setor;
import com.smartenergy.smartenergy.model.StatusSetor;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimuladorEnergiaTest {

    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final double TOLERANCIA = 1e-9;

    @Test
    void geraUmaLeituraPorSetorComTimestampReal() {
        SimuladorEnergia simulador = new SimuladorEnergia(new Random(1), FUSO);
        Instant agora = Instant.parse("2026-11-28T13:30:00Z");

        List<LeituraEnergia> leituras = simulador.gerarLeituras(agora);

        assertEquals(3, leituras.size());
        leituras.forEach(l -> assertEquals("2026-11-28T10:30:00", l.timestamp()));
    }

    @Test
    void energiaAcumuladaSegueAFormulaPotenciaVezesTempo() {
        SimuladorEnergia simulador = new SimuladorEnergia(new Random(42), FUSO);
        Instant instante = Instant.parse("2026-11-28T10:00:00Z");
        Map<Setor, Double> energiaAnterior = new EnumMap<>(Setor.class);

        for (LeituraEnergia l : simulador.gerarLeituras(instante)) {
            assertEquals(0.0, l.energiaKwh(), TOLERANCIA, "primeira leitura ainda nao acumula energia");
            energiaAnterior.put(l.setor(), l.energiaKwh());
        }

        for (int ciclo = 0; ciclo < 500; ciclo++) {
            instante = instante.plusSeconds(5);
            for (LeituraEnergia l : simulador.gerarLeituras(instante)) {
                double esperado = energiaAnterior.get(l.setor()) + l.potenciaKw() * 5 / 3600.0;
                assertEquals(esperado, l.energiaKwh(), TOLERANCIA);
                energiaAnterior.put(l.setor(), l.energiaKwh());
            }
        }
    }

    @Test
    void potenciaFicaNaFaixaEVariaComPicosEDesligamentos() {
        SimuladorEnergia simulador = new SimuladorEnergia(new Random(7), FUSO);
        Instant instante = Instant.parse("2026-11-28T10:00:00Z");
        int desligados = 0;
        int picos = 0;

        for (int ciclo = 0; ciclo < 2000; ciclo++) {
            instante = instante.plusSeconds(5);
            for (LeituraEnergia l : simulador.gerarLeituras(instante)) {
                Setor s = l.setor();
                if (l.status() == StatusSetor.DESLIGADO) {
                    assertEquals(0.0, l.potenciaKw(), "setor desligado deve ter potencia zero");
                    desligados++;
                } else {
                    assertTrue(l.potenciaKw() >= s.getPotenciaMinKw() - TOLERANCIA, s + " abaixo do minimo");
                    assertTrue(l.potenciaKw() <= s.getPotenciaMaxKw() * 1.2 + TOLERANCIA, s + " pico alto demais");
                    if (l.potenciaKw() > s.getPotenciaMaxKw()) {
                        picos++;
                    }
                }
            }
        }
        assertTrue(desligados > 0, "deve haver momentos com setor desligado");
        assertTrue(picos > 0, "deve haver picos acima do limite");
    }

    @Test
    void setorDesligadoManualmenteNaoAcumulaEnergia() {
        SimuladorEnergia simulador = new SimuladorEnergia(new Random(3), FUSO);
        Instant instante = Instant.parse("2026-11-28T10:00:00Z");
        simulador.gerarLeituras(instante);
        simulador.desligar(Setor.ILUMINACAO);

        double energiaAntes = -1;
        for (int ciclo = 0; ciclo < 20; ciclo++) {
            instante = instante.plusSeconds(5);
            LeituraEnergia iluminacao = simulador.gerarLeituras(instante).stream()
                    .filter(l -> l.setor() == Setor.ILUMINACAO).findFirst().orElseThrow();
            assertEquals(StatusSetor.DESLIGADO, iluminacao.status());
            assertEquals(0.0, iluminacao.potenciaKw());
            if (energiaAntes >= 0) {
                assertEquals(energiaAntes, iluminacao.energiaKwh(), TOLERANCIA);
            }
            energiaAntes = iluminacao.energiaKwh();
        }

        simulador.ligar(Setor.ILUMINACAO);
        LeituraEnergia religado = simulador.gerarLeituras(instante.plusSeconds(5)).stream()
                .filter(l -> l.setor() == Setor.ILUMINACAO).findFirst().orElseThrow();
        assertTrue(religado.potenciaKw() > 0);
    }

    @Test
    void jsonTemOsCamposEsperados() {
        LeituraEnergia leitura = new LeituraEnergia(Setor.PRODUCAO, 5.2, 12.5, StatusSetor.LIGADO, "2026-11-28T10:30:00");
        assertEquals("{\"setor\":\"PRODUCAO\",\"potenciaKw\":5.20,\"energiaKwh\":12.500,"
                + "\"status\":\"LIGADO\",\"timestamp\":\"2026-11-28T10:30:00\"}", leitura.toJson());
    }
}
