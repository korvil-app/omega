// Pesos de memoria do Alfa: gerados do entendimento, atualizados com o uso.
import { gerarPesosMemoria, selarPesos } from "./fluxo-pesos.js";
export { gerarPesosMemoria, selarPesos };
if (typeof process !== "undefined" && process.argv[1] && process.argv[1].endsWith("pesos-memoria.js")) {
  const fs = await import("node:fs");
  const indice = JSON.parse(fs.readFileSync(process.argv[2] || "indice-korvil.json", "utf8"));
  const pesos = await selarPesos(gerarPesosMemoria(indice, [], null));
  fs.writeFileSync("pesos-memoria-alfa.json", JSON.stringify(pesos, null, 2));
  console.log("pesos versao " + pesos.versao + " hash " + pesos.hash);
}
