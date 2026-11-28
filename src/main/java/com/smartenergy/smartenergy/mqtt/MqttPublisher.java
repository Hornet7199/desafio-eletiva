package com.smartenergy.smartenergy.mqtt;

import com.smartenergy.smartenergy.config.MqttProperties;
import jakarta.annotation.PreDestroy;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * Publica mensagens no EMQX usando MQTT 3.1.1 e QoS 1.
 *
 * Reconexao:
 *  - Enquanto a primeira conexao nao acontece (EMQX ainda subindo), tenta de novo a cada 5 s.
 *  - Depois da primeira conexao, o proprio Paho reconecta sozinho se a conexao cair (automaticReconnect).
 *  - Se estiver desconectado, a leitura nao e publicada e o motivo aparece no log. A aplicacao nao para.
 */
@Component
public class MqttPublisher implements MqttCallbackExtended {

    private static final Logger log = LoggerFactory.getLogger(MqttPublisher.class);

    private final MqttProperties propriedades;
    private final MqttClient cliente;
    private volatile boolean jaConectou;

    public MqttPublisher(MqttProperties propriedades) throws MqttException {
        this.propriedades = propriedades;
        this.cliente = new MqttClient(propriedades.brokerUrl(), propriedades.clientId(), new MemoryPersistence());
        this.cliente.setCallback(this);
    }

    @Scheduled(initialDelay = 0, fixedDelayString = "${smartenergy.mqtt.intervalo-reconexao-ms:5000}")
    public void conectarSeNecessario() {
        if (jaConectou || cliente.isConnected()) {
            return;
        }
        try {
            log.info("Conectando ao broker MQTT {} ...", propriedades.brokerUrl());
            cliente.connect(criarOpcoes());
        } catch (MqttException e) {
            log.warn("EMQX indisponivel em {} ({}). Nova tentativa em instantes.",
                    propriedades.brokerUrl(), e.getMessage());
        }
    }

    private MqttConnectOptions criarOpcoes() {
        MqttConnectOptions opcoes = new MqttConnectOptions();
        opcoes.setMqttVersion(MqttConnectOptions.MQTT_VERSION_3_1_1);
        opcoes.setAutomaticReconnect(true);
        opcoes.setCleanSession(true);
        opcoes.setConnectionTimeout(10);
        opcoes.setKeepAliveInterval(30);
        opcoes.setMaxReconnectDelay(30_000);
        if (propriedades.temCredenciais()) {
            opcoes.setUserName(propriedades.username());
            String senha = propriedades.password() == null ? "" : propriedades.password();
            opcoes.setPassword(senha.toCharArray());
        }
        return opcoes;
    }

    /** Publica o payload no topico. Retorna false se nao foi possivel publicar. */
    public boolean publicar(String topico, String payload) {
        if (!cliente.isConnected()) {
            return false;
        }
        try {
            MqttMessage mensagem = new MqttMessage(payload.getBytes(StandardCharsets.UTF_8));
            mensagem.setQos(propriedades.qos());
            mensagem.setRetained(false);
            cliente.publish(topico, mensagem);
            return true;
        } catch (MqttException e) {
            log.warn("Falha ao publicar em {}: {}", topico, e.getMessage());
            return false;
        }
    }

    public boolean isConectado() {
        return cliente.isConnected();
    }

    @Override
    public void connectComplete(boolean reconexao, String serverURI) {
        jaConectou = true;
        log.info("{} ao broker MQTT {}", reconexao ? "Reconectado" : "Conectado", serverURI);
    }

    @Override
    public void connectionLost(Throwable causa) {
        log.warn("Conexao MQTT perdida ({}). Reconectando automaticamente...",
                causa == null ? "sem detalhe" : causa.getMessage());
    }

    @Override
    public void messageArrived(String topic, MqttMessage message) {
        // A aplicacao apenas publica; nao assina topicos.
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken token) {
        // QoS 1: o EMQX confirmou o recebimento (PUBACK).
    }

    @PreDestroy
    public void encerrar() {
        try {
            if (cliente.isConnected()) {
                cliente.disconnect();
            }
            cliente.close();
        } catch (MqttException e) {
            log.debug("Erro ao encerrar cliente MQTT: {}", e.getMessage());
        }
    }
}
