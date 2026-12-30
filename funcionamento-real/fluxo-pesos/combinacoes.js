// Todas ao mesmo tempo: dona + milhares de combinacoes das outras IAs.
import { gerarCombinacoes, donoDaIdeia } from "./fluxo-pesos.js";
export { gerarCombinacoes, donoDaIdeia };
if (typeof process !== "undefined" && process.argv[1] && process.argv[1].endsWith("combinacoes.js")) {
  const ideia = process.argv.slice(2).join(" ") || "evoluir o cerebro do Alfa";
  console.log(JSON.stringify(gerarCombinacoes(ideia, 16), null, 2));
}
