// Teste do fluxo dos pesos: indice, treino, pesos, uso e combinacoes.
import assert from "node:assert";
import { construirIndice, gerarTreino, treinoParaJsonl, gerarPesosMemoria,
  atualizarComUso, gerarCombinacoes, donoDaIdeia } from "./fluxo-pesos.js";

const arvores = {
  alfa: [
    { path: "laboratorio/renderizador.html", type: "blob", size: 71984, sha: "a1" },
    { path: "funcionamento-real/index.html", type: "blob", size: 9000, sha: "a2" }
  ],
  kor: [{ path: "camera/frente-traseira.js", type: "blob", size: 3000, sha: "b1" }],
  konversa: [{ path: "voz/pronuncia.md", type: "blob", size: 2000, sha: "c1" }]
};
const conteudos = {
  "kor/camera/frente-traseira.js": "function ligarDuasCameras() { return true; }",
  "alfa/laboratorio/renderizador.html": "<title>Renderizador ALFA</title>"
};
const indice = construirIndice(arvores, conteudos);
assert.equal(indice.resumo.repositorios, 17);
assert.equal(indice.resumo.arquivos, 4);
assert.ok(indice.funcoes.some((f) => f.nome === "ligarDuasCameras"));
assert.equal(donoDaIdeia("quero falar por voz com microfone").dona, "konversa");
assert.equal(donoDaIdeia("camera da frente e de tras").dona, "kor");

const treino = gerarTreino(indice, [
  { tipo: "correcao", texto: "nunca apagar versao antiga" },
  { tipo: "uso", texto: "camera frente e tras juntas funcionaram", sucesso: true }
]);
assert.ok(treino.length > 50);
for (const linha of treinoParaJsonl(treino).trim().split("\n")) {
  const item = JSON.parse(linha);
  assert.ok(item.messages.some((m) => m.role === "user"));
  assert.ok(item.messages.some((m) => m.role === "assistant"));
}

const pesos1 = gerarPesosMemoria(indice, [], null);
assert.equal(pesos1.versao, 1);
const estado = atualizarComUso({ indice, eventos: [], pesos: pesos1 },
  { tipo: "uso", texto: "voz respondendo ao vivo funcionou", sucesso: true });
assert.equal(estado.pesos.versao, 2);
assert.ok(estado.eventos.length === 1);
assert.ok(Object.keys(estado.pesos.pesos).length > 17);

const combos = gerarCombinacoes("falar com camera ligada e criar app", 32);
assert.equal(combos.totalPossivel, 65536);
assert.ok(combos.combinacoes.length > 1);
console.log("teste-fluxo-pesos ok:", indice.resumo, "treino", treino.length,
  "pesos v" + estado.pesos.versao, "combinacoes", combos.totalPossivel);
