// Quanto o corpo mole pesa por tick no motor do jogo (o celular é umas 3 a 4 vezes mais lento que o servidor daqui).
import { Corpo, caixasEm } from "./mole.js";
import { Chao } from "./renasce.js";
export async function CENA(c) {
  const { d, say, esp } = c, o = { x: 10.5, y: 121, z: 0.5 }, chao = new Chao(d), cx = caixasEm(chao, o);
  for (const [nome, caido] of [["voando e quicando", false], ["caído, antes de dormir", true]]) {
    const corpo = new Corpo(90, { x: 1, z: 0 }, 0.62, 0.34); let pior = 0, soma = 0; const n = 60; if (caido) for (let k = 0; k < 12; k++) corpo.passo({ x: 2, y: 0, z: 0 }, false, cx);
    for (let k = 0; k < n; k++) { const a = Date.now(); for (let r = 0; r < 1; r++) corpo.passo({ x: 2, y: 0, z: 0 }, caido, cx), corpo.partes(); const b = Date.now() - a; soma += b; pior = Math.max(pior, b); if (k % 5 === 0) await esp(1); }
    say(`== ${nome}: ${(soma / n).toFixed(2)} ms por tick, pior ${pior} ms (um tick do jogo tem 50)`);
  }
}
