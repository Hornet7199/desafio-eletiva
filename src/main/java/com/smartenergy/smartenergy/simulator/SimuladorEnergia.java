package com.smartenergy.smartenergy.simulator;

import com.smartenergy.smartenergy.model.LeituraEnergia;
import com.smartenergy.smartenergy.model.Setor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Mantem os tres setores simulados e gera uma leitura de cada um por ciclo.
 */
@Component
public class SimuladorEnergia {

    private static final DateTimeFormatter FORMATO_TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private final Map<Setor, SetorSimulado> setores = new EnumMap<>(Setor.class);
    private final Random random;
    private final ZoneId fusoHorario;

    @Autowired
    public SimuladorEnergia(@Value("${smartenergy.simulador.fuso-horario:America/Sao_Paulo}") String fusoHorario) {
        this(new Random(), ZoneId.of(fusoHorario));
    }

    SimuladorEnergia(Random random, ZoneId fusoHorario) {
        this.random = random;
        this.fusoHorario = fusoHorario;
        for (Setor setor : Setor.values()) {
            setores.put(setor, new SetorSimulado(setor));
        }
    }

    public synchronized List<LeituraEnergia> gerarLeituras() {
        return gerarLeituras(Instant.now());
    }

    synchronized List<LeituraEnergia> gerarLeituras(Instant agora) {
        String timestamp = LocalDateTime.ofInstant(agora, fusoHorario).format(FORMATO_TIMESTAMP);
        List<LeituraEnergia> leituras = new ArrayList<>();
        for (SetorSimulado setor : setores.values()) {
            setor.atualizar(agora, random);
            leituras.add(new LeituraEnergia(setor.getSetor(), setor.getPotenciaKw(),
                    setor.getEnergiaKwh(), setor.getStatus(), timestamp));
        }
        return leituras;
    }

    public synchronized void ligar(Setor setor) {
        setores.get(setor).ligar();
    }

    public synchronized void desligar(Setor setor) {
        setores.get(setor).desligar();
    }

    /** Estado atual do controle manual: true = desligado manualmente. */
    public synchronized Map<String, Boolean> estadoManual() {
        Map<String, Boolean> estado = new LinkedHashMap<>();
        setores.forEach((setor, simulado) -> estado.put(setor.name(), simulado.isDesligadoManual()));
        return estado;
    }
}
