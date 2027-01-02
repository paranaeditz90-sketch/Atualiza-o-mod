// Sangue na tela (client/gore/ScreenBlood): os respingos escorrem devagar e somem, e com 1 coração ou menos a tela vai ficando vermelha.
// Quem desenha é o ui/hud_screen.json (tools/tela.py); daqui vai só o que mostrar, num título de códigos de cor que não aparece.
import { world } from "@minecraft/server";
import { TELA } from "./gerado.js";
import { indiceGore } from "./ajustes.js";
import { chance, cl, inteiro, tenta, vida, vivo } from "./util.js";

const MEDIO = 2, EXTREMO = 4;
/** No máximo 14 de uma vez, como no Java; daqui pra baixo (1 coração) a tela avermelha. */
const MAX = 14, POUCA = 2;
/** id do jogador -> { l: respingos [{ i, idade, vida }], v: o vermelho (0 a 1), segura, foi: o último título, em: quando } */
const telas = new Map();
/** Quem está numa cena filmada de fora: sangue "na lente" não faz sentido. */
const fora = new Set();

const tela = (p) => telas.get(p.id) ?? telas.set(p.id, { l: [], v: 0, segura: 0, foi: "", em: 0 }).get(p.id);
const pode = (p) => indiceGore(p) >= MEDIO && !fora.has(p.id);

/** Respingo: forca = o dano do golpe; lado = 1 puxa pra direita (a mão da arma), 0 qualquer lugar. */
export function respinga(p, forca, lado = 0) {
  const g = indiceGore(p);
  if (!pode(p) || (g === MEDIO && forca < 6)) return; // no Médio só golpe grande
  const { l } = tela(p), n = cl(Math.round((0.5 + forca / 5) * (g === EXTREMO ? 1.25 : 1)), 1, 4);
  for (let k = 0; k < n; k++) {
    if (l.length >= MAX) l.shift();
    const quer = cl(0.155 + forca * 0.015 + (Math.random() - 0.5) * 0.09, 0.09, 0.36), direita = lado > 0 && chance(0.6);
    // entre os lugares vagos, um do tamanho do golpe (sorteia 3 e fica com o mais parecido)
    let vagos = TELA.lugares.map((_, i) => i).filter((i) => !l.some((r) => r.i === i));
    const deste = vagos.filter((i) => TELA.lugares[i][1] > 0.6);
    if (direita && deste.length) vagos = deste;
    const i = [0, 1, 2].map(() => vagos[inteiro(vagos.length)]).sort((a, b) => Math.abs(TELA.lugares[a][2] - quer) - Math.abs(TELA.lugares[b][2] - quer))[0];
    l.push({ i, idade: 0, vida: (g === MEDIO ? 100 : g === EXTREMO ? 360 : 180) + inteiro(60) });
  }
}
/** Esmagado embaixo dele: o vermelho soma a cada soco, mas só com 1 coração ou menos. */
export function avermelha(p, quanto) {
  if (!pode(p) || vida(p) > POUCA) return;
  const t = tela(p), g = indiceGore(p);
  t.v = Math.min(g === EXTREMO ? 1 : 0.85, t.v + quanto * (g === EXTREMO ? 1.4 : g === MEDIO ? 0.5 : 1));
  t.segura = 40;
}
/** (teste) Enche a tela agora. */
export function mostra(p) {
  for (let k = 0; k < 4; k++) respinga(p, 3 + k * 2, k % 2);
  const t = tela(p);
  t.v = 0.35;
  t.segura = 100;
}
/** A adrenalina (client/EscapeClient): as bordas pulsam por `dura` ticks, uma batida a cada `cada`. Não é sangue: aparece em qualquer nível. */
export const pulsa = (p, agora, dura, cada) => void (tela(p).pulso = { em: agora, ate: agora + dura, cada });
/** A força da batida agora (0 a 1): sobe rápido, solta devagar, e some no fim. */
function batida(t, p, agora) {
  const u = t.pulso;
  if (!u || agora >= u.ate || fora.has(p.id) || vida(p) <= 0) return (t.pulso = undefined), 0;
  const f = ((agora - u.em) % u.cada) / u.cada;
  return (f < 0.25 ? f / 0.25 : 1 - (f - 0.25) / 0.75) * Math.min(1, (u.ate - agora) / 12);
}
/** A raiva do céu (client/SkyRageClient): ele na cara dela, e a tela enche de vermelho em `dura` ticks. Em qualquer nível, como lá. */
export const tinge = (p, dura) => void (tela(p).enche = { t: 0, dura, ate: dura + 50 });
/** Começou (ou acabou) uma cena com a câmera de fora: limpa e não respinga nada até ela acabar. */
export function filmando(p, sim) {
  if (sim) fora.add(p.id);
  else fora.delete(p.id);
  limpa(p);
}
export function limpa(p) {
  const t = telas.get(p.id);
  if (t) (t.l = []), (t.v = t.segura = 0), (t.enche = undefined);
}
export const saiu = (id) => (telas.delete(id), fora.delete(id));

/** O passo do desenho: escorrendo (1 a 4) e, nos últimos 2 segundos e meio, sumindo (5 e 6). */
const passo = (r) => {
  const falta = r.vida - r.idade;
  return falta < 17 ? 6 : falta < 34 ? 5 : r.idade < 10 ? 1 : r.idade < 30 ? 2 : r.idade < 55 ? 3 : 4;
};
const PULA = 2;
/** A cada 2 ticks, todo mundo. `chuva(p)` = está tomando chuva? */
export function pinta(agora, chuva) {
  if (agora % PULA) return;
  for (const p of world.getAllPlayers()) {
    const v = vida(p), baixa = v > 0 && v <= POUCA && pode(p);
    if (!baixa && !telas.has(p.id)) continue;
    const t = tela(p), g = indiceGore(p), agua = tenta(() => p.isInWater && /water/.test(p.dimension.getBlock(p.getHeadLocation())?.typeId ?? ""), false);
    if (g < MEDIO && !t.enche) limpa(p);
    // quase morrendo: o vermelho sobe aos poucos, mais forte quanto menos vida sobra; com mais de 1 coração vai sumindo
    const alvo = baixa ? 0.3 + 0.6 * (1 - v / POUCA) : 0;
    if (t.v < alvo) (t.v = Math.min(alvo, t.v + 0.015 * PULA)), (t.segura = Math.max(t.segura, 10));
    else if (t.segura > 0) t.segura -= PULA;
    else t.v *= (v > POUCA ? 0.95 : g === EXTREMO ? 0.997 : 0.985) ** PULA;
    if (agua) t.v *= 0.9 ** PULA;
    if (t.v < 0.03) t.v = 0;
    const c = t.enche;
    if (c && (c.t += PULA) < c.ate) t.v = Math.max(t.v, Math.min(1, c.t / c.dura));
    else if (c) (t.enche = undefined), (t.v = Math.min(t.v, 0.3));
    const anda = PULA * (agua ? 12 : t.l.length && chuva(p) ? 2 : 1); // a água lava, a chuva ajuda
    for (const r of t.l) r.idade += anda;
    t.l = t.l.filter((r) => r.idade < r.vida);
    manda(p, t, agora);
  }
}
function manda(p, t, agora) {
  const v = t.v > 0 ? `§v§${cl(Math.round(t.v * TELA.vermelhos) - 1, 0, TELA.vermelhos - 1)}` : "";
  const b = Math.round(batida(t, p, agora) * TELA.pulsos), u = b > 0 ? `§u§${b - 1}` : "";
  const texto = v + u + t.l.map((r) => `§${TELA.lugares[r.i][0]}§${passo(r)}`).join("");
  // só quando muda (e de vez em quando, pro título não vencer com a tela ainda suja)
  if (texto === t.foi && !(texto && agora - t.em >= 40)) {
    if (!texto && t.foi === "" && !t.pulso && vivo(p)) telas.delete(p.id);
    return;
  }
  t.foi = texto;
  t.em = agora;
  tenta(() => p.onScreenDisplay.setTitle(TELA.marca + texto, { fadeInDuration: 0, stayDuration: texto ? 60 : 1, fadeOutDuration: 0 }));
}
