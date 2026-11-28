package com.smartenergy.smartenergy.simulator;

import com.smartenergy.smartenergy.model.LeituraEnergia;
import com.smartenergy.smartenergy.mqtt.MqttPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * A cada intervalo (padrao 5 s) gera as leituras dos tres setores e publica cada uma no seu topico MQTT.
 */
@Component
@ConditionalOnProperty(name = "smartenergy.simulador.habilitado", havingValue = "true", matchIfMissing = true)
public class EmuladorScheduler {

    private static final Logger log = LoggerFactory.getLogger(EmuladorScheduler.class);

    private final SimuladorEnergia simulador;
    private final MqttPublisher publisher;

    public EmuladorScheduler(SimuladorEnergia simulador, MqttPublisher publisher) {
        this.simulador = simulador;
        this.publisher = publisher;
    }

    @Scheduled(initialDelay = 2000, fixedRateString = "${smartenergy.simulador.intervalo-ms:5000}")
    public void executarCiclo() {
        for (LeituraEnergia leitura : simulador.gerarLeituras()) {
            String json = leitura.toJson();
            boolean publicado = publisher.publicar(leitura.setor().getTopico(), json);
            log.info("{} {} -> {}", publicado ? "[PUBLICADO]" : "[NAO PUBLICADO]", leitura.setor().getTopico(), json);
        }
    }
}
