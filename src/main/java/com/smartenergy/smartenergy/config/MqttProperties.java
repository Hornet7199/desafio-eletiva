package com.smartenergy.smartenergy.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuracoes de conexao com o broker EMQX, lidas do application.properties / variaveis de ambiente.
 */
@ConfigurationProperties(prefix = "smartenergy.mqtt")
public record MqttProperties(
        String host,
        int port,
        String clientId,
        String username,
        String password,
        int qos) {

    public String brokerUrl() {
        return "tcp://" + host + ":" + port;
    }

    public boolean temCredenciais() {
        return username != null && !username.isBlank();
    }
}
