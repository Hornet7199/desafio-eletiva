// Dashboard SmartEnergy 4.0: consulta a API a cada 3 s e mostra so dados reais recebidos.
const INTERVALO_MS = 3000;
const SETORES = ["PRODUCAO", "REFRIGERACAO", "ILUMINACAO"];
const NOMES = { PRODUCAO: "Produção", REFRIGERACAO: "Refrigeração", ILUMINACAO: "Iluminação" };
const CORES = { PRODUCAO: "#2f80ed", REFRIGERACAO: "#00a3a3", ILUMINACAO: "#f2a900" };

let grafico;

function formatar(numero, casas) {
    if (numero === null || numero === undefined) return "--";
    return Number(numero).toLocaleString("pt-BR", { minimumFractionDigits: casas, maximumFractionDigits: casas });
}

function horaDe(timestamp) {
    // timestamp do emulador: 2026-11-28T10:30:00
    return timestamp ? timestamp.substring(11, 19) : "--";
}

function setConexao(ok, texto) {
    document.getElementById("indicador").className = "indicador " + (ok ? "ok" : "erro");
    document.getElementById("textoConexao").textContent = texto;
}

function criarGrafico() {
    if (typeof Chart === "undefined") {
        console.warn("Chart.js nao carregou (sem internet?). Grafico desativado.");
        return;
    }
    const ctx = document.getElementById("graficoConsumo");
    grafico = new Chart(ctx, {
        type: "line",
        data: {
            labels: [],
            datasets: SETORES.map(setor => ({
                label: NOMES[setor] + " (kW)",
                data: [],
                borderColor: CORES[setor],
                backgroundColor: CORES[setor],
                tension: 0.3,
                pointRadius: 2
            }))
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            animation: false,
            scales: { y: { beginAtZero: true, title: { display: true, text: "kW" } } }
        }
    });
}

function renderizarCards(resumo) {
    document.getElementById("potenciaTotal").textContent = formatar(resumo.potenciaTotalKw, 2);
    document.getElementById("energiaTotal").textContent = formatar(resumo.energiaTotalKwh, 3);
    document.getElementById("setoresLigados").textContent = resumo.setoresLigados + " de " + resumo.setores.length;
    document.getElementById("totalAlertas").textContent = resumo.totalAlertasAtivos;
    document.getElementById("ultimaAtualizacao").textContent = resumo.ultimaAtualizacao
        ? new Date(resumo.ultimaAtualizacao).toLocaleString("pt-BR")
        : "--";

    const porSetor = {};
    resumo.setores.forEach(s => porSetor[s.setor] = s);

    document.getElementById("cardsSetores").innerHTML = SETORES.map(nome => {
        const s = porSetor[nome];
        if (!s) {
            return `<article class="card setor desligado"><h2>${NOMES[nome]}</h2><p class="detalhe">Sem leituras ainda</p></article>`;
        }
        const desligado = s.status === "DESLIGADO";
        const classe = s.alerta ? "alerta" : (desligado ? "desligado" : "");
        const badge = s.alerta
            ? `<span class="badge alerta">ALERTA</span>`
            : `<span class="badge ${desligado ? "desligado" : ""}">${s.status}</span>`;
        return `
            <article class="card setor ${classe}">
                <h2>${NOMES[nome]} ${badge}</h2>
                <p class="valor">${formatar(s.potenciaKw, 2)} <small>kW</small></p>
                <p class="detalhe">Energia: <strong>${formatar(s.energiaKwh, 3)} kWh</strong></p>
                <p class="detalhe">Leitura: ${horaDe(s.timestamp)}</p>
            </article>`;
    }).join("");
}

function renderizarAlertas(alertas) {
    const painel = document.getElementById("painelAlertas");
    painel.classList.toggle("oculto", alertas.length === 0);
    document.getElementById("listaAlertas").innerHTML = alertas
        .map(a => `<li><strong>${NOMES[a.setor] || a.setor}</strong>: ${formatar(a.potenciaKw, 2)} kW (limite ${formatar(a.limiteKw, 1)} kW)</li>`)
        .join("");
}

function renderizarGrafico(historico) {
    if (!grafico) return;
    // Os tres setores publicam no mesmo ciclo; usamos o setor com mais leituras como eixo de tempo.
    const maior = SETORES.reduce((a, b) => (historico[b] || []).length > (historico[a] || []).length ? b : a);
    const tamanho = (historico[maior] || []).length;
    grafico.data.labels = (historico[maior] || []).map(l => horaDe(l.timestamp));
    grafico.data.datasets.forEach((dataset, i) => {
        const lista = historico[SETORES[i]] || [];
        const vazios = new Array(Math.max(0, tamanho - lista.length)).fill(null);
        dataset.data = vazios.concat(lista.map(l => l.potenciaKw));
    });
    grafico.update();
}

// Uma linha por horario; os 3 setores ficam fixos nas colunas.
function renderizarTabela(historico) {
    const porHorario = {};
    SETORES.forEach(setor => (historico[setor] || []).forEach(l => {
        (porHorario[l.timestamp] = porHorario[l.timestamp] || {})[setor] = l;
    }));
    const horarios = Object.keys(porHorario).sort().reverse().slice(0, 10);

    const corpo = document.getElementById("tabelaHistorico");
    if (horarios.length === 0) {
        corpo.innerHTML = `<tr><td colspan="11">Aguardando dados do Node-RED...</td></tr>`;
        return;
    }

    corpo.innerHTML = horarios.map(ts => {
        const linha = porHorario[ts];
        let total = 0;
        const colunas = SETORES.map(setor => {
            const l = linha[setor];
            if (!l) return `<td class="inicio-grupo">-</td><td>-</td><td>-</td>`;
            total += l.potenciaKw;
            const kw = l.alerta
                ? `<span class="celula-alerta">&#9888; ${formatar(l.potenciaKw, 2)}</span>`
                : formatar(l.potenciaKw, 2);
            const status = `<span class="badge ${l.status === "DESLIGADO" ? "desligado" : ""}">${l.status}</span>`;
            return `<td class="inicio-grupo">${kw}</td><td>${formatar(l.energiaKwh, 3)}</td><td>${status}</td>`;
        }).join("");
        return `<tr><td>${ts.replace("T", " ")}</td>${colunas}<td><strong>${formatar(total, 2)}</strong></td></tr>`;
    }).join("");
}

async function atualizar() {
    try {
        const [respResumo, respHistorico] = await Promise.all([
            fetch("api/leituras/resumo"),
            fetch("api/leituras/historico")
        ]);
        if (!respResumo.ok || !respHistorico.ok) throw new Error("HTTP " + respResumo.status);
        const resumo = await respResumo.json();
        const historico = await respHistorico.json();

        if (resumo.pacotesRecebidos === 0) {
            setConexao(false, "API online, aguardando dados do Node-RED");
        } else {
            setConexao(true, "Recebendo dados (" + resumo.pacotesRecebidos + " pacotes)");
        }
        renderizarCards(resumo);
        renderizarAlertas(resumo.alertasAtivos);
        renderizarGrafico(historico);
        renderizarTabela(historico);
    } catch (erro) {
        setConexao(false, "API indisponível");
        console.error(erro);
    }
}

criarGrafico();
atualizar();
setInterval(atualizar, INTERVALO_MS);
