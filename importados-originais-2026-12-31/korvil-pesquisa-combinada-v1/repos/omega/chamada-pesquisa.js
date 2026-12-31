// omega — chamada leve, sem duplicar o motor. Nicho: entrega e painel do dono.
export function pedirPesquisa(assunto) {
  return { comando: 'pesquisa-combinada', iaPedido: 'omega', nicho: 'entrega e painel do dono', assunto };
}
