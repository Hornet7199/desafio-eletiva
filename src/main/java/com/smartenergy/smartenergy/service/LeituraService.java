package com.smartenergy.smartenergy.service;

import com.smartenergy.smartenergy.dto.AlertaDto;
import com.smartenergy.smartenergy.dto.LeituraProcessadaRequest;
import com.smartenergy.smartenergy.dto.LeituraSetorDto;
import com.smartenergy.smartenergy.dto.LeiturasAtuaisResponse;
import com.smartenergy.smartenergy.dto.ResumoResponse;
import com.smartenergy.smartenergy.model.Setor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Guarda em MEMORIA os dados recebidos do Node-RED.
 *
 * - Ultima leitura de cada setor.
 * - Historico das ultimas 30 leituras de cada setor (as mais antigas saem).
 * - Alertas ativos e potencia total do ultimo processamento.
 *
 * Atencao: nao ha banco de dados. Ao reiniciar a aplicacao, tudo volta a zero.
 * Os metodos sao synchronized porque o Node-RED escreve e o dashboard le ao mesmo tempo.
 */
@Service
public class LeituraService {

    public static final int LIMITE_HISTORICO_POR_SETOR = 30;

    private final Map<Setor, LeituraSetorDto> atuais = new EnumMap<>(Setor.class);
    private final Map<Setor, Deque<LeituraSetorDto>> historico = new EnumMap<>(Setor.class);
    private List<AlertaDto> alertasAtivos = List.of();
    private double potenciaTotalKw;
    private String ultimaAtualizacao;
    private long pacotesRecebidos;

    public synchronized void registrar(LeituraProcessadaRequest requisicao) {
        // Valida todos os setores antes de alterar qualquer dado
        List<Setor> setores = new ArrayList<>();
        for (LeituraSetorDto leitura : requisicao.leituras()) {
            setores.add(Setor.deTexto(leitura.setor()));
        }

        for (int i = 0; i < setores.size(); i++) {
            Setor setor = setores.get(i);
            LeituraSetorDto leitura = requisicao.leituras().get(i);
            atuais.put(setor, leitura);
            adicionarAoHistorico(setor, leitura);
        }

        alertasAtivos = requisicao.alertas() == null ? List.of() : List.copyOf(requisicao.alertas());
        potenciaTotalKw = requisicao.potenciaTotalKw();
        ultimaAtualizacao = requisicao.processadoEm() != null
                ? requisicao.processadoEm()
                : LocalDateTime.now().toString();
        pacotesRecebidos++;
    }

    /**
     * O Node-RED envia sempre a ultima leitura dos 3 setores. Por isso so entra no historico
     * a leitura com timestamp diferente da ultima guardada (evita repetir a mesma leitura).
     */
    private void adicionarAoHistorico(Setor setor, LeituraSetorDto leitura) {
        Deque<LeituraSetorDto> fila = historico.computeIfAbsent(setor, s -> new ArrayDeque<>());
        if (!fila.isEmpty() && fila.peekLast().timestamp().equals(leitura.timestamp())) {
            return;
        }
        fila.addLast(leitura);
        while (fila.size() > LIMITE_HISTORICO_POR_SETOR) {
            fila.removeFirst();
        }
    }

    public synchronized LeiturasAtuaisResponse buscarAtuais() {
        return new LeiturasAtuaisResponse(List.copyOf(atuais.values()), potenciaTotalKw, ultimaAtualizacao);
    }

    public synchronized Map<String, List<LeituraSetorDto>> buscarHistorico(String filtroSetor) {
        Map<String, List<LeituraSetorDto>> resultado = new LinkedHashMap<>();
        if (filtroSetor != null && !filtroSetor.isBlank()) {
            Setor setor = Setor.deTexto(filtroSetor);
            resultado.put(setor.name(), List.copyOf(historico.getOrDefault(setor, new ArrayDeque<>())));
            return resultado;
        }
        for (Setor setor : Setor.values()) {
            resultado.put(setor.name(), List.copyOf(historico.getOrDefault(setor, new ArrayDeque<>())));
        }
        return resultado;
    }

    public synchronized ResumoResponse buscarResumo() {
        double energiaTotal = 0;
        int ligados = 0;
        for (LeituraSetorDto leitura : atuais.values()) {
            energiaTotal += leitura.energiaKwh();
            if ("LIGADO".equals(leitura.status())) {
                ligados++;
            }
        }
        energiaTotal = Math.round(energiaTotal * 1000) / 1000.0;
        return new ResumoResponse(
                potenciaTotalKw,
                energiaTotal,
                ligados,
                atuais.size() - ligados,
                List.copyOf(atuais.values()),
                alertasAtivos,
                alertasAtivos.size(),
                ultimaAtualizacao,
                pacotesRecebidos);
    }
}
