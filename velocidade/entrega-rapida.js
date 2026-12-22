// Entrega rápida — omega. resultado pronto sem demora, sem reinstalar.
// Compactado por fora, extenso por dentro, tudo ligado pelo konector.
(function (global) {
  "use strict";
  var modo = { ia: "omega", nome: "Entrega rápida", descricao: "resultado pronto sem demora, sem reinstalar",
    passos: ["gerar final", "entregar", "atualizar sozinho"], ligaCom: ["sok", "kai"] };
  function executar(entrada) {
    return { modo: modo, entrada: entrada || {}, feito: true };
  }
  var api = { modo: modo, executar: executar };
  if (typeof module !== "undefined" && module.exports) module.exports = api;
  global.KorvilParte = global.KorvilParte || {};
  global.KorvilParte["omega/entrega-rapida"] = api;
})(typeof window !== "undefined" ? window : globalThis);
