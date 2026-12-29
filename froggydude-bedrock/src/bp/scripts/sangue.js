// Sangue: o jato na ferida, o jorro e a poça no chão. Cada jogador vê na quantidade que escolheu (client/ClientBloodFx do Java).
import { MolangVariableMap } from "@minecraft/server";
import { gore } from "./ajustes.js";
import { altura, ehJogador, plano, soma, sub, tenta, vezes } from "./util.js";

const SEM = /(skeleton|iron_golem|snow_golem|blaze|shulker|vex|allay|armor_stand|boat|minecart|breeze|slime|magma)/;
export const sangra = (e) => !SEM.test(e.typeId);

const quemVe = (dim, onde) => tenta(() => dim.getPlayers({ location: onde, maxDistance: 64 }), []) ?? [];
function solta(p, nome, onde, v) {
  const m = new MolangVariableMap();
  for (const k in v) m.setFloat("variable." + k, v[k]);
  tenta(() => p.spawnParticle(nome, onde, m));
}
/** n = quantas gotas no Pesado (o padrão); forca em blocos por segundo (a do Java x 20); tamanho 1 = a gota normal. */
export function jato(dim, onde, dir, n, forca, tamanho = 1) {
  for (const p of quemVe(dim, onde)) {
    const g = gore(p), q = Math.min(g.jorra ? 120 : 70, Math.round(n * g.quanto));
    if (q <= 0) continue;
    solta(p, "froggydude:sangue", onde, { n: q, forca, tam: tamanho, dx: dir.x, dy: dir.y, dz: dir.z });
    // no Extremo o golpe forte também jorra um instante (ClientBloodFx.spray)
    if (g.jorra && n >= 28 && forca >= 5) jorro(p, onde, dir, forca * 0.9, 5 + n / 16);
  }
}
const jorro = (p, onde, dir, forca, ticks) => solta(p, "froggydude:jorro", onde, { dura: ticks / 20, forca, dx: dir.x, dy: dir.y, dz: dir.z });
/** O toco jorrando (BloodFx.streamAt): contínuo no Extremo; nos outros, o mesmo jato em gotas. */
export function jorra(dim, onde, dir, forca, ticks) {
  for (const p of quemVe(dim, onde)) {
    const g = gore(p), n = Math.min(70, Math.round(ticks * 0.9 * g.quanto));
    if (g.jorra) jorro(p, onde, dir, forca, ticks);
    else if (n > 0) solta(p, "froggydude:sangue", onde, { n, forca: forca * 1.4, tam: 1, dx: dir.x, dy: dir.y, dz: dir.z });
  }
}
export function poca(dim, onde, raio) {
  const ve = quemVe(dim, onde).filter((p) => gore(p).poca);
  const chao = ve.length && tenta(() => dim.getBlockBelow({ x: onde.x, y: onde.y + 0.5, z: onde.z }, { maxDistance: 6, includePassableBlocks: false }));
  if (!chao) return;
  const em = { x: onde.x, y: chao.y + 1.01 + Math.random() * 0.02, z: onde.z };
  // no Extremo a poça é maior e dura o triplo
  for (const p of ve) solta(p, "froggydude:poca", em, gore(p).jorra ? { raio: Math.min(2.8, raio * 1.35), vida: 135 } : { raio, vida: 45 });
}
/** FroggydudeEntity.spawnBlood: no jogador, o jato sai mais perto do sapo e por cima dele, pra não tapar a vista. */
export function fere(sapo, alvo, quanto) {
  if (!sangra(alvo)) return;
  const de = soma(alvo.location, { x: 0, y: altura(alvo) * 0.5, z: 0 });
  const ate = soma(sapo.e.location, { x: 0, y: 0.88, z: 0 });
  const jog = ehJogador(alvo);
  const onde = soma(de, vezes(sub(ate, de), jog ? 0.8 : 0.55));
  const d = jog ? sub(ate, de) : sub(de, ate);
  const l = Math.max(1e-3, plano(d));
  jato(sapo.dim, onde, { x: d.x / l, y: 1.4, z: d.z / l }, quanto * (jog ? 2 : 3), 2.4 + quanto * 0.18);
  if (sapo.idade % 3 === 0 || quanto > 4) poca(sapo.dim, alvo.location, 0.35 + quanto * 0.05);
}
