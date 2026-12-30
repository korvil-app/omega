// Indexador automatico dos 17 repositorios (arvore + conteudo de texto).
import { indexarRepositorios, construirIndice, REPOS } from "./fluxo-pesos.js";
export { indexarRepositorios, construirIndice, REPOS };
if (typeof process !== "undefined" && process.argv[1] && process.argv[1].endsWith("indexador-repositorios.js")) {
  const indice = await indexarRepositorios({ token: process.env.GITHUB_TOKEN || "" });
  console.log(JSON.stringify(indice.resumo, null, 2));
  if (process.argv.includes("--salvar")) {
    const fs = await import("node:fs");
    fs.writeFileSync("indice-korvil.json", JSON.stringify(indice, null, 2));
    console.log("indice-korvil.json salvo");
  }
}
