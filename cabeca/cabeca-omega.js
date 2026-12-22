// Cabeca completa de omega (pes, conclusao), igual a do alfa.
// Dono de cerebro/memoria/mentalidade: alfa. Aqui so ponte pelo konector,
// sem duplicar a memoria. Compactado por fora, extenso por dentro.
(function (global) {
  "use strict";
  var cabeca = { ia: "omega", parte: "pes, conclusao", dono: "alfa", pastas: ["pensamento", "raciocinio", "cerebro", "memoria", "mentalidade", "biblioteca", "prompts-mestres", "conhecimento", "entendimento", "neuronios", "atencao", "decisao", "emocao", "consciencia", "imaginacao", "aprendizado", "linguagem", "percepcao", "intencao", "dados"] };
  function ponte(pasta) { return "K- alfa konector omega " + pasta + " K-"; }
  var api = { cabeca: cabeca, ponte: ponte };
  if (typeof module !== "undefined" && module.exports) module.exports = api;
  global.KorvilCabecaIA = api;
})(typeof window !== "undefined" ? window : globalThis);
