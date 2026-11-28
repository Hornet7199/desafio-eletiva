# SmartEnergy 4.0

Monitoramento simulado do consumo de energia de três setores de uma indústria.

```text
Emulador Java -> MQTT (QoS 1) -> EMQX -> Node-RED (Function JS) -> POST /api/leituras -> Spring Boot -> Dashboard
```

## Componentes

| Container | Imagem | Função | Porta no host |
|---|---|---|---|
| `emqx` | `emqx/emqx:5.8.6` | Broker MQTT | 18083 (painel, só 127.0.0.1) |
| `smartenergy` | build local (Java 21, Spring Boot 4.2) | Emulador + API + dashboard | 8080 |
| `nodered` | `nodered/node-red:4.0` | Recebe, valida, processa e envia para a API | 1880 (editor, só 127.0.0.1) |

A porta MQTT 1883 não é publicada. Só os containers da rede `rede-smartenergy` falam com o broker.

## Como rodar

```bash
cp .env.example .env        # depois troque EMQX_DASHBOARD_PASSWORD
docker compose up -d --build
docker compose ps
docker compose logs -f
```

- Dashboard: http://localhost:8080
- Node-RED: http://localhost:1880
- Painel EMQX: http://localhost:18083 (usuário e senha do `.env`)

Se a porta 8080 já estiver em uso, mude `APP_PORT` no `.env`.

Parar: `docker compose down`. Apagar também os dados do EMQX: `docker compose down -v`.

## Tópicos e payload

| Setor | Tópico | Faixa normal |
|---|---|---|
| PRODUCAO | `industria/energia/producao` | 4 a 6 kW |
| REFRIGERACAO | `industria/energia/refrigeracao` | 2 a 4 kW |
| ILUMINACAO | `industria/energia/iluminacao` | 0,5 a 1,5 kW |

```json
{"setor":"PRODUCAO","potenciaKw":5.20,"energiaKwh":12.500,"status":"LIGADO","timestamp":"2026-11-28T10:30:00"}
```

## Emulador (`simulator/SetorSimulado.java`)

A cada 5 s, para cada setor:

- **Ligado:** a potência anda em passos pequenos em torno da média e fica dentro da faixa.
- **Pico (5% de chance):** 5% a 20% acima do máximo, por 1 ou 2 ciclos. É o que gera os alertas.
- **Desligamento (2% de chance):** fica desligado por 3 a 8 ciclos, com potência 0.
- **Energia:** `energiaKwh += potenciaKw * segundosDecorridos / 3600`. Desligado, não acumula.

Controle manual para a demonstração:

```bash
curl -X POST http://localhost:8080/api/simulador/setores/ILUMINACAO/desligar
curl -X POST http://localhost:8080/api/simulador/setores/ILUMINACAO/ligar
```

## Node-RED (`node-red/data/flows.json`)

`mqtt in` (3 tópicos) -> `json` -> **Function "Validar e processar leituras"** -> `http request` (POST na API).

O Function Node:

1. Valida tópico, setor, `potenciaKw`, `energiaKwh`, `status` e `timestamp`.
2. Descarta leituras inválidas (saída 2, aparece no debug).
3. Guarda a última leitura válida de cada setor no contexto do fluxo.
4. Soma a potência total instantânea.
5. **Regra de alerta:** setor LIGADO com potência acima do máximo da faixa gera `CONSUMO_ACIMA_DO_LIMITE`.

Os endereços vêm de variáveis de ambiente: `${MQTT_HOST}`, `${MQTT_PORT}` e `${SMARTENERGY_API_URL}`.

## API REST

| Método | Rota | Retorno |
|---|---|---|
| POST | `/api/leituras` | Recebe os dados do Node-RED (202) ou erro de validação (400) |
| GET | `/api/leituras/atuais` | Última leitura de cada setor e potência total |
| GET | `/api/leituras/historico` | Últimas 30 leituras por setor (`?setor=PRODUCAO` opcional) |
| GET | `/api/leituras/resumo` | Totais, setores ligados, alertas ativos, última atualização |

**Armazenamento em memória:** não há banco de dados. Ao reiniciar o container `smartenergy`, o histórico e a energia acumulada voltam a zero.

## Reconexão

- Spring: até a primeira conexão, tenta a cada 5 s. Depois, o Paho reconecta sozinho. Sem conexão, a leitura não é publicada e o log mostra `[NAO PUBLICADO]`.
- Node-RED: o nó `mqtt-broker` reconecta sozinho.
- A app sobe mesmo com o EMQX fora do ar.

## Testes

```bash
docker build -t smartenergy-teste .   # roda os 9 testes JUnit no build
```

Ver as mensagens no broker:

```bash
docker run --rm --network smartenergy_rede-smartenergy eclipse-mosquitto:2 \
  mosquitto_sub -h emqx -t 'industria/energia/#' -q 1 -v
```

## Segurança

- Senhas só no `.env` (fora do Git). O `.env.example` não tem senha real.
- 1883 só na rede interna. 1880 e 18083 presos em 127.0.0.1.
- Na EC2, acesse o Node-RED e o EMQX por túnel SSH:
  `ssh -i chave.pem -L 1880:localhost:1880 -L 18083:localhost:18083 ec2-user@IP`
- O container da app roda com usuário sem privilégios.
