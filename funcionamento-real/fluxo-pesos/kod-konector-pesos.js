// K-O.D + konector ligando os 17 ao fluxo dos pesos, em tempo real entre paginas.
import { REPOS, iaPorId } from "./fluxo-pesos.js";
export const COMANDOS = ["K-indexar", "K-gerar-treino", "K-atualizar-pesos",
  "K-consultar-pesos", "K-registrar-uso", "K-combinacoes"];
export function paginasFluxoPesos() {
  return REPOS.map((repo) => ({
    repo, ia: iaPorId(repo).nome,
    pagina: "https://korvil-app.github.io/" + repo + "/funcionamento-real/fluxo-pesos/"
  }));
}
export function ligarKonector(aoReceber) {
  if (typeof BroadcastChannel === "undefined") return null;
  const canal = new BroadcastChannel("korvil-fluxo-pesos");
  canal.onmessage = (ev) => aoReceber && aoReceber(ev.data);
  return {
    enviar: (comando, dados = {}) => canal.postMessage({ comando, ...dados }),
    fechar: () => canal.close()
  };
}
