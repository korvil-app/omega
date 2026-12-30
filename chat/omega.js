// Ômega — refina/organiza a resposta final (parte do Chat Ao Vivo, sem API)
window.KORVIL_CHAT_PARTS=window.KORVIL_CHAT_PARTS||{};
window.KORVIL_CHAT_PARTS['Ômega']={nome:'Ômega',funcao:'refina/organiza a resposta final',
refinar(t){return t?t.replace(/\s+/g,' ').trim():t}
};
