package com.smartenergy.smartenergy.model;

import java.util.Locale;

/**
 * Leitura gerada pelo emulador e publicada no MQTT.
 *
 * @param timestamp momento real da leitura, formato yyyy-MM-dd'T'HH:mm:ss
 */
public record LeituraEnergia(
        Setor setor,
        double potenciaKw,
        double energiaKwh,
        StatusSetor status,
        String timestamp) {

    /** Monta o JSON publicado no topico do setor. Locale.US garante ponto como separador decimal. */
    public String toJson() {
        return String.format(Locale.US,
                "{\"setor\":\"%s\",\"potenciaKw\":%.2f,\"energiaKwh\":%.3f,\"status\":\"%s\",\"timestamp\":\"%s\"}",
                setor.name(), potenciaKw, energiaKwh, status.name(), timestamp);
    }
}
