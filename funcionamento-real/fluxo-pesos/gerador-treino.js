// Gerador de dados de treino para o K-TP, a partir do indice e do uso.
import { gerarTreino, treinoParaJsonl } from "./fluxo-pesos.js";
export { gerarTreino, treinoParaJsonl };
if (typeof process !== "undefined" && process.argv[1] && process.argv[1].endsWith("gerador-treino.js")) {
  const fs = await import("node:fs");
  const indice = JSON.parse(fs.readFileSync(process.argv[2] || "indice-korvil.json", "utf8"));
  const exemplos = gerarTreino(indice, []);
  fs.writeFileSync("treino-korvil.jsonl", treinoParaJsonl(exemplos));
  console.log(exemplos.length + " exemplos em treino-korvil.jsonl");
}
