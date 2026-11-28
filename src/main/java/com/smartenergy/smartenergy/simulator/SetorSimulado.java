package com.smartenergy.smartenergy.simulator;

import com.smartenergy.smartenergy.model.Setor;
import com.smartenergy.smartenergy.model.StatusSetor;

import java.time.Duration;
import java.time.Instant;
import java.util.Random;

/**
 * Estado de um setor dentro do emulador.
 *
 * Comportamento a cada ciclo:
 *  - Ligado: a potencia varia um pouco em torno da media (passeio aleatorio) e fica dentro da faixa.
 *  - De vez em quando ocorre um pico acima do maximo (5% a 20%), que dura 1 ou 2 ciclos.
 *  - De vez em quando o setor desliga sozinho por 3 a 8 ciclos (potencia = 0).
 *  - Energia: energiaKwh += potenciaKw * segundosDecorridos / 3600.
 */
public class SetorSimulado {

    static final double CHANCE_DESLIGAR = 0.02;
    static final double CHANCE_PICO = 0.05;
    static final double PICO_MAXIMO = 0.20;

    private final Setor setor;
    private double potenciaKw;
    private double energiaKwh;
    private boolean ligado = true;
    private boolean desligadoManual;
    private int ciclosDesligado;
    private int ciclosPico;
    private Instant ultimaLeitura;

    public SetorSimulado(Setor setor) {
        this.setor = setor;
        this.potenciaKw = setor.getPotenciaMediaKw();
    }

    /** Executa um ciclo da simulacao no instante informado. */
    public void atualizar(Instant agora, Random random) {
        atualizarEstado(random);
        atualizarPotencia(random);
        acumularEnergia(agora);
    }

    private void atualizarEstado(Random random) {
        if (desligadoManual) {
            ligado = false;
            return;
        }
        if (ligado) {
            if (random.nextDouble() < CHANCE_DESLIGAR) {
                ligado = false;
                ciclosDesligado = 3 + random.nextInt(6);
                ciclosPico = 0;
            }
        } else {
            ciclosDesligado--;
            if (ciclosDesligado <= 0) {
                ligado = true;
                potenciaKw = setor.getPotenciaMinKw();
            }
        }
    }

    private void atualizarPotencia(Random random) {
        if (!ligado) {
            potenciaKw = 0;
            return;
        }
        double min = setor.getPotenciaMinKw();
        double max = setor.getPotenciaMaxKw();

        if (ciclosPico > 0) {
            ciclosPico--;
            potenciaKw = max * (1.05 + random.nextDouble() * (PICO_MAXIMO - 0.05));
            return;
        }
        if (random.nextDouble() < CHANCE_PICO) {
            ciclosPico = random.nextInt(2);
            potenciaKw = max * (1.05 + random.nextDouble() * (PICO_MAXIMO - 0.05));
            return;
        }

        // Volta para a faixa normal depois de um pico
        double atual = Math.min(Math.max(potenciaKw, min), max);
        double faixa = max - min;
        double variacao = random.nextGaussian() * faixa * 0.08;
        double retornoParaMedia = (setor.getPotenciaMediaKw() - atual) * 0.1;
        potenciaKw = Math.min(Math.max(atual + variacao + retornoParaMedia, min), max);
    }

    private void acumularEnergia(Instant agora) {
        if (ultimaLeitura != null) {
            double segundos = Duration.between(ultimaLeitura, agora).toMillis() / 1000.0;
            if (segundos > 0) {
                energiaKwh += potenciaKw * segundos / 3600.0;
            }
        }
        ultimaLeitura = agora;
    }

    /** Liga o setor manualmente e devolve o controle para a simulacao automatica. */
    public void ligar() {
        desligadoManual = false;
        if (!ligado) {
            ligado = true;
            ciclosDesligado = 0;
            potenciaKw = setor.getPotenciaMinKw();
        }
    }

    /** Desliga o setor e o mantem desligado ate ligar() ser chamado. */
    public void desligar() {
        desligadoManual = true;
        ligado = false;
        potenciaKw = 0;
    }

    public Setor getSetor() {
        return setor;
    }

    public double getPotenciaKw() {
        return potenciaKw;
    }

    public double getEnergiaKwh() {
        return energiaKwh;
    }

    public StatusSetor getStatus() {
        return ligado ? StatusSetor.LIGADO : StatusSetor.DESLIGADO;
    }

    public boolean isDesligadoManual() {
        return desligadoManual;
    }
}
