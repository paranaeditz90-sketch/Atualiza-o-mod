// O cheiro que cada jogador deixa por onde passa (brain/Scent do Java): uma marca a cada 1,5 bloco, que dura 1 minuto. Agachada, metade;
// na chuva, metade; na água não fica nada.
import { system, world } from "@minecraft/server";
import { ceu, dist, tenta, vida } from "./util.js";

const DURA = 1200, MAXIMO = 240, PASSO = 1.5, PARADA = 100;
/** id do jogador -> as marcas dele, da mais velha pra mais nova: { dim, pos, em, dura } */
const trilhas = new Map();

/** Quanto do cheiro ainda resta (1 = acabou de passar). */
export const forca = (m, agora = system.currentTick) => Math.max(0, 1 - (agora - m.em) / m.dura);
/** A cada 10 ticks (main.js). `chovendo` = as dimensões com chuva. */
export function marca(chovendo) {
  const agora = system.currentTick;
  for (const p of world.getAllPlayers()) {
    const m = tenta(() => p.getGameMode());
    if ((m !== "Survival" && m !== "Adventure") || vida(p) <= 0 || p.isInWater) continue;
    const t = trilhas.get(p.id) ?? [], u = t[t.length - 1], dim = p.dimension.id, pos = { ...p.location };
    if (u && u.dim === dim && dist(u.pos, pos) < PASSO && agora - u.em < PARADA) continue;
    let dura = p.isSneaking ? DURA / 2 : DURA;
    if (chovendo.has(dim) && ceu(p.dimension, pos)) dura /= 2;
    t.push({ dim, pos, em: agora, dura });
    while (t.length > MAXIMO) t.shift();
    trilhas.set(p.id, t);
  }
}
export const esquece = (id) => trilhas.delete(id);

const quais = (so) => (so ? (trilhas.has(so) ? [[so, trilhas.get(so)]] : []) : [...trilhas]);
/** A marca mais nova a até `longe` daqui (de uma pessoa só, se disser qual): { id, m }. */
export function maisNova(dim, nariz, longe, so) {
  const agora = system.currentTick;
  let melhor = null;
  for (const [id, t] of quais(so)) {
    for (let i = t.length - 1; i >= 0 && forca(t[i], agora) > 0; i--) {
      const m = t[i];
      if (m.dim !== dim || dist(m.pos, nariz) > longe) continue;
      if (!melhor || m.em > melhor.m.em) melhor = { id, m };
      break;
    }
  }
  return melhor;
}
/** A marca mais perto daqui. */
export function maisPerto(dim, nariz, longe, so) {
  const agora = system.currentTick;
  let melhor = null, d0 = longe;
  for (const [id, t] of quais(so)) for (const m of t) {
    if (forca(m, agora) <= 0 || m.dim !== dim) continue;
    const d = dist(m.pos, nariz);
    if (d <= d0) (d0 = d), (melhor = { id, m });
  }
  return melhor;
}
/** Onde o rastro dessa pessoa termina. */
export function ponta(id) {
  const t = trilhas.get(id), m = t?.[t.length - 1];
  return m && forca(m) > 0 ? m : null;
}
