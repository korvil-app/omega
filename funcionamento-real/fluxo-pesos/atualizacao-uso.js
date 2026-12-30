// Atualizacao continua pelo uso: cada ideia, uso e correcao atualiza tudo sozinho.
import { atualizarComUso, selarPesos } from "./fluxo-pesos.js";
export { atualizarComUso, selarPesos };
export async function registrarUso(estado, texto, tipo = "uso") {
  const novo = atualizarComUso(estado, { tipo, texto, sucesso: tipo === "uso" });
  novo.pesos = await selarPesos(novo.pesos);
  return novo;
}
