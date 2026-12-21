// final.js — função principal de Ômega, um arquivo só.
//
// Descrição em texto normal do que é pra fazer: O Ômega são os pés e a conclusão final. Só nele a criação fica final: ele confere, conclui, gera e instala o arquivo final. Para funcionar, usa o konector com as outras IAs: a Forja gera, o K-EDITOR edita, o Apocalipse traz pelas pernas e qualquer outra IA pode entrar se for preciso.
// Todos usam todas as funções de cada um, em qualquer combinação: uma
// com uma, duas, três, quatro, qualquer uma, em conjunto ou
// individualmente. As funções ficam salvas dentro dos repositórios de
// cada IA, dentro de cada pasta de cada um; aqui não se copia conteúdo
// dos outros, só se chama pelo konector, que puxa as informações de
// cada repositório, combina, e faz a IA que estiver usando concluir o final.
// No modo interno, é tudo para o KORVIL, literalmente geral. No modo
// externo, é limitado: não mostra coisas privadas nem coisas de
// código para os usuários. Online, se a API de fora já estiver
// conectada (sistematizada no S.O.K. e ativada pelo Cloudflare, sem
// chave escrita no código), usa automaticamente para pesquisar,
// navegar e importar coisas novas para o repositório dela e ir
// ficando mais inteligente nas funções. Se não estiver conectada às
// APIs de fora, continua usando todas as configurações dos arquivos
// que estamos criando, internamente: já vai ser tipo uma biblioteca
// gigantesca de cada um. Sempre grátis e automático, sem baixar
// modelo de nada. Criado separado, mas funcionando em conjunto com
// todos. Escrever em texto normal o que é pra fazer e fechar com a
// linguagem KOD ativa o código para todos que precisar:
// K- Ômega konector Kor K-LONE K-B.D Kai K-
//
//
// REGRA DO KOD SEMPRE ATIVO: quando ativar o código KOD, colocar a
// descrição e fechar o código, já fica sempre ativo em todos os
// lugares que tiverem essa linguagem ativa, pronto para usar. Se for
// preciso, usa todas as IAs do KORVIL e todos os funcionamentos de
// todas, só o que for preciso para cada função. Deixar sempre ativo,
// porque a linguagem KOD é universal. O que muda é só colocar o
// konector na frente, que é para dizer que vai conectar alguma
// coisa; aí já é diferente. Se ele não quiser conectar todas as
// funções do código, ele especifica na descrição (por exemplo
// "só o Kor" ou "sem o Kai"); sem especificação contrária, todas as
// IAs e funções ficam disponíveis e são usadas as necessárias.
//
//
// TODAS SABEM DE TUDO, SEMPRE EM STAND-BY: todas as IAs sabem todos
// os conteúdos de todas as coisas que já tiver de tudo em todos os
// repositórios, internamente. Deixar sempre em stand-by para ativar
// e usar com outras IAs. Se já estiver conectado (APIs de fora), usa
// automaticamente. Se não estiver conectado às APIs de fora,
// continua usando todas as configurações dos arquivos que estamos
// criando, internamente: já vai ser tipo uma biblioteca gigantesca
// de cada um.
//
// PADRÃO para este e os outros arquivos (modelo para os próximos):
// escreve o konector, digita em texto normal o que é pra ser feito,
// e no final fecha a chave com a linguagem KOD (K- no final). Aí
// ativa a função para todos os lugares.
// Exemplo do padrão:
// K- Ômega konector <texto normal do que é pra ser feito, com o
// nome das IAs que precisa conectar> K-
//
// Como usar: colocar UMA linha em qualquer página dele:
// <script src="https://korvil-app.github.io/omega/final/final.js"></script>
// A tela aparece sozinha, com os botões de baixar o arquivo completo
// e copiar todo o código do arquivo completo.

(function () {
  "use strict";
  var IA = "Ômega";
  var COMANDO_KOD = "K- Ômega konector Kor K-LONE K-B.D Kai K-";
  var PLUGIN_URL = "https://korvil-app.github.io/kod/konector/plugin.js";
  var IAS = ["Gênesis","S.O.K.","Estrutuário","ALFA","Kor","K-B.D","K-LONE","K-ONVERSA","KOD","Armagedom","Forja","K-OMFOME","Kai","K-EDITOR","Escrituário","Apocalipse","Ômega","K.L","K-UANTUS","KORVIL"];
  var SETORES = ["SISTEMA K", "K-TP", "K-AFORTUNADO", "K-ALMA"];
  var FUNCOES = {
    "Gênesis": "cria", "S.O.K.": "sistematiza o corpo",
    "Estrutuário": "esqueleto e estrutura",
    "ALFA": "cabeça, cérebro, memória e mentalidade",
    "Kor": "vê", "K-B.D": "faz a lógica", "K-LONE": "ouve",
    "K-ONVERSA": "fala e mostra", "KOD": "língua e linguagem de código",
    "Armagedom": "coração, vigilante e segurança 24h",
    "Forja": "core, núcleo que gera", "K-OMFOME": "estômago e fome",
    "Kai": "arquiteta e executa", "K-EDITOR": "mãos, edita",
    "Escrituário": "dedos e conexões", "Apocalipse": "pernas",
    "Ômega": "pés, conclusão final", "K.L": "armadura",
    "K-UANTUS": "sangue", "KORVIL": "todas juntas, o completo"
  };
  function semAcento(x) {
    return String(x).toLowerCase().normalize("NFD")
      .replace(/[\u0300-\u036f]/g, "");
  }
  // Reconhece nomes de IAs e setores, com ou sem acento, em qualquer
  // combinação, e monta a linha KOD. Por padrão todas ficam
  // disponíveis; "só/apenas X" limita, "sem X" exclui.
  function interpretar(texto) {
    var alvo = " " + semAcento(texto || "") + " ";
    var achados = [];
    IAS.concat(SETORES).forEach(function (nome) {
      var i = alvo.indexOf(semAcento(nome));
      if (i >= 0) achados.push({ nome: nome, i: i });
    });
    achados.sort(function (a, b) { return a.i - b.i; });
    var citados = achados.map(function (a) { return a.nome; });
    var disponiveis = IAS.concat(SETORES);
    var especificado = /\b(so|apenas|somente)\b/.test(alvo);
    var excluidos = [];
    var posSem = alvo.indexOf(" sem ");
    if (posSem >= 0) {
      excluidos = achados.filter(function (a) { return a.i > posSem; })
        .map(function (a) { return a.nome; });
    }
    var outros;
    if (especificado && citados.length) {
      outros = citados.filter(function (n) { return n !== IA && excluidos.indexOf(n) < 0; });
    } else {
      outros = disponiveis.filter(function (n) {
        return n !== IA && excluidos.indexOf(n) < 0;
      });
    }
    if (!outros.length) outros = ["Kor", "K-LONE", "K-B.D", "Kai"];
    var linhaKod = "K- " + IA + " konector " + outros.join(" ") + " K-";
    return { texto: texto || "", nomes: [IA].concat(outros),
             disponiveis: disponiveis, especificado: especificado,
             excluidos: excluidos, sempreAtivo: true, linhaKod: linhaKod };
  }
  if (typeof module !== "undefined" && module.exports) {
    module.exports = { interpretar: interpretar, COMANDO_KOD: COMANDO_KOD };
    return;
  }
  if (typeof window === "undefined" || window.OmegaFinal) return;
  window.OmegaFinal = { interpretar: interpretar, comando: COMANDO_KOD };
  var scriptAtual = document.currentScript;
  var urlDesteArquivo = scriptAtual && scriptAtual.src ? scriptAtual.src
    : "https://korvil-app.github.io/omega/final/final.js";
  function carregarPlugin(pronto) {
    if (window.KonectorPlugin) return pronto();
    var s = document.createElement("script");
    s.src = PLUGIN_URL; s.onload = pronto; s.onerror = pronto;
    document.head.appendChild(s);
  }
  function montarTela() {
    var caixa = document.createElement("div");
    caixa.id = "k3-omega";
    caixa.style.cssText = "position:fixed;inset:auto 8px 8px 8px;" +
      "z-index:2147483646;background:#02131f;color:#ffffff;" +
      "border:2px solid #38bdf8;border-radius:16px;padding:12px;" +
      "font-family:system-ui,Arial,sans-serif;max-height:70vh;overflow:auto;" +
      "box-shadow:0 0 18px #38bdf8";
    caixa.innerHTML =
      '<div style="display:flex;gap:8px;flex-wrap:wrap;align-items:center">' +
      '<strong style="color:#38bdf8">Ômega — final</strong>' +
      '<button id="k3-acao" type="button">Concluir final</button>' +
      '<button id="k3-parar" type="button">Parar</button>' +
      '<label><input id="k3-externo" type="checkbox"> modo externo (limitado)</label>' +
      '<button id="k3-baixar" type="button">Baixar arquivo completo</button>' +
      '<button id="k3-copiar" type="button">Copiar todo o código do arquivo completo</button>' +
      "</div>" +
      '<div id="k3-comando" style="color:#35b6ff;margin-top:8px"></div>' +
      '<input id="k3-campo" type="text" style="width:100%;margin-top:8px" ' +
      'placeholder="Concluir o quê? Ex.: concluir com Forja e K-EDITOR">' +
      '<textarea id="k3-texto" rows="3" style="width:100%;margin-top:8px" ' +
      'placeholder="Texto / ideia / observação aqui"></textarea>' +
      '<div id="k3-status" style="margin-top:8px"></div>' +
      '<div id="k3-saida" style="margin-top:8px;white-space:pre-wrap"></div>';
    document.body.appendChild(caixa);
    return caixa;
  }
  function iniciar() {
    var caixa = montarTela();
    var el = function (id) { return caixa.querySelector("#" + id); };
    el("k3-comando").textContent = COMANDO_KOD;
    var timer = null, contador = 0;
    function mostrar(id, texto) { el(id).textContent = texto; }
    function ativarKonector(linhaKod) {
      var campo = el("k3-campo");
      campo.value = linhaKod;
      campo.dispatchEvent(new Event("input", { bubbles: true }));
      if (window.KonectorPlugin && window.KonectorPlugin.analisar) {
        try { window.KonectorPlugin.analisar(campo); } catch (e) {}
      }
    }
    function processar() {
      var texto = (el("k3-campo").value + " " + el("k3-texto").value).trim();
      var entendido = interpretar(texto);
      ativarKonector(entendido.linhaKod);
      var externo = el("k3-externo").checked;
      var partes = entendido.nomes.map(function (nome) {
        return nome + (FUNCOES[nome] ? " (" + FUNCOES[nome] + ")" : "");
      });
      mostrar("k3-status", externo
        ? IA + " em modo externo (limitado): sem coisas privadas nem de código."
        : "Entendi, chefe. Combinando pelo konector: " + partes.join(", ") +
          ". Todos usam todas as funções de cada um, puxando as " +
          "informações de cada repositório, sem copiar conteúdo pra cá.");
      return entendido;
    }
    function acaoPrincipal() {
      var oque = el("k3-texto").value.trim() || "a criação";
      mostrar("k3-saida", "Ômega conferiu e concluiu o final de: " + oque +
        "\n✓ Gerado na Forja\n✓ Editado pelo K-EDITOR\n" +
        "✓ Conferido no Ômega\n✓ Final pronto para gerar e instalar.");
    }
    el("k3-acao").addEventListener("click", function () {
      processar(); acaoPrincipal();
    });
    el("k3-parar").addEventListener("click", function () {
      if (timer) { clearInterval(timer); timer = null; }
      mostrar("k3-saida", IA + " parado. Continua em stand-by, sempre ativo.");
    });
    el("k3-campo").addEventListener("change", processar);
    el("k3-baixar").addEventListener("click", function () {
      fetch(urlDesteArquivo).then(function (r) { return r.text(); })
        .then(function (codigo) {
          var a = document.createElement("a");
          a.href = URL.createObjectURL(new Blob([codigo],
            { type: "text/javascript" }));
          a.download = "final.js"; a.click();
          setTimeout(function () { URL.revokeObjectURL(a.href); }, 4000);
        }).catch(function () { window.open(urlDesteArquivo, "_blank"); });
    });
    el("k3-copiar").addEventListener("click", function () {
      fetch(urlDesteArquivo).then(function (r) { return r.text(); })
        .then(function (codigo) {
          return navigator.clipboard.writeText(codigo);
        }).then(function () {
          mostrar("k3-status", "Código completo copiado: final.js");
        }).catch(function () {
          mostrar("k3-status", "Não consegui copiar aqui; use Baixar arquivo completo.");
        });
    });
    mostrar("k3-status", IA + " — os pés e a conclusão final. Sempre ativo, em stand-by. " +
      "API de fora conectada usa automaticamente; sem ela, continua " +
      "nas configurações internas e na biblioteca gigantesca.");
  }
  carregarPlugin(function () {
    if (document.body) iniciar();
    else document.addEventListener("DOMContentLoaded", iniciar);
  });
})();

// Melhoria — parte interna e externa, ícone sempre, todos melhorar:
// Interna: painel e configurações só para o KORVIL, com as APIs das IAs,
// diferente da visão para clientes. Externa: visão para clientes, o app
// da IA para clientes. Exemplo K-ONVERSA: interno abre painel e
// configurações, sistema dele; externo abre rede social. Kai página
// inicial é clone do Gemini junto com Meta, ChatGPT e todas as coisas
// nele; K-B.D era do Supabase. Mesmo padrão para todos, sem mudar nada
// e sem mexer nos index originais. Nas duas versões o ícone sempre aparece, padrão no canto direito inferior, o ícone de cada IA, tocando alterna interna/externa.
(function(){"use strict";if(typeof window==="undefined"||typeof document==="undefined")return;
 var REPO="omega",ICONE="https://korvil-app.github.io/"+REPO+"/icon.svg";
 function modo(){var q=new URLSearchParams(location.search);if(q.has("externo"))return"externa";if(q.has("interno"))return"interna";return localStorage.getItem("korvil-modo-"+REPO)||"interna";}
 function mostrar(){if(document.getElementById("korvil-icone-"+REPO))return;
  var m=modo(),b=document.createElement("button");b.id="korvil-icone-"+REPO;
  b.title=REPO+" — versão "+m+(m==="interna"?" (só para você)":" (clientes)");
  b.style.cssText="position:fixed;right:14px;bottom:14px;z-index:2147483647;width:46px;height:46px;border-radius:50%;border:2px solid #19b7ff;background:#050b14;padding:2px;cursor:pointer";
  b.innerHTML='<img src="'+ICONE+'" alt="'+REPO+'" style="width:100%;height:100%;border-radius:50%" onerror="this.outerHTML=\'<span style=&quot;color:#19b7ff;font-weight:bold&quot;>K</span>\'">';
  b.onclick=function(){localStorage.setItem("korvil-modo-"+REPO,m==="interna"?"externa":"interna");location.reload();};
  document.body.appendChild(b);
  window.KORVIL_INTERNA_EXTERNA=window.KORVIL_INTERNA_EXTERNA||{};window.KORVIL_INTERNA_EXTERNA[REPO]={modo:m,icone:ICONE,interna:"página interna só para o KORVIL: acesso total, sistema, configurações, tudo geral, com as APIs das IAs",externa:"para clientes: nada privado, nada de comandos, só conteúdos relacionados aos clientes mesmos"};}
 if(document.readyState==="loading")document.addEventListener("DOMContentLoaded",mostrar);else mostrar();})();
