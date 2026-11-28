package com.smartenergy.smartenergy.model;

/**
 * Setores monitorados da industria, com a faixa normal de potencia e o topico MQTT de cada um.
 */
public enum Setor {

    PRODUCAO(4.0, 6.0, "industria/energia/producao"),
    REFRIGERACAO(2.0, 4.0, "industria/energia/refrigeracao"),
    ILUMINACAO(0.5, 1.5, "industria/energia/iluminacao");

    private final double potenciaMinKw;
    private final double potenciaMaxKw;
    private final String topico;

    Setor(double potenciaMinKw, double potenciaMaxKw, String topico) {
        this.potenciaMinKw = potenciaMinKw;
        this.potenciaMaxKw = potenciaMaxKw;
        this.topico = topico;
    }

    public double getPotenciaMinKw() {
        return potenciaMinKw;
    }

    public double getPotenciaMaxKw() {
        return potenciaMaxKw;
    }

    public double getPotenciaMediaKw() {
        return (potenciaMinKw + potenciaMaxKw) / 2;
    }

    public String getTopico() {
        return topico;
    }

    /** Converte texto (ex.: "producao") para o enum. Lanca IllegalArgumentException se nao existir. */
    public static Setor deTexto(String texto) {
        if (texto == null) {
            throw new IllegalArgumentException("Setor nao informado");
        }
        try {
            return Setor.valueOf(texto.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Setor desconhecido: " + texto);
        }
    }
}
