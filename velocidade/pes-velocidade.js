// Pés e velocidade — omega. omega pés: velocidade e conclusão final, entregar rápido.
// Compactado por fora, extenso por dentro, tudo ligado pelo konector.
(function (global) {
  "use strict";
  var modo = { ia: "omega", nome: "Pés e velocidade", descricao: "omega pés: velocidade e conclusão final, entregar rápido",
    passos: ["concluir", "entregar", "instalar final"], ligaCom: ["apocalipse", "forja"] };
  function executar(entrada) {
    return { modo: modo, entrada: entrada || {}, feito: true };
  }
  var api = { modo: modo, executar: executar };
  if (typeof module !== "undefined" && module.exports) module.exports = api;
  global.KorvilParte = global.KorvilParte || {};
  global.KorvilParte["omega/pes-velocidade"] = api;
})(typeof window !== "undefined" ? window : globalThis);
