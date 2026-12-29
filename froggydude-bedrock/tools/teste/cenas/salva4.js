// Reabriu depois da salva3: nenhum pedaço solto, e ele inteiro, andando, com metade da vida. O main.js do teste mata tudo que não é jogador ao
// abrir, então quem confere é o relato de antes disso (globalThis.ANTES).
export async function CENA(c) { c.say("== reabriu: " + (globalThis.ANTES ?? "nada carregou")); }
