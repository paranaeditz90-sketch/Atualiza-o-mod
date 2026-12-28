// Sangue: o jato na ferida e a poça no chão.
import { MolangVariableMap } from "@minecraft/server";
import { altura, ehJogador, plano, soma, sub, tenta, vezes } from "./util.js";

const SEM = /(skeleton|iron_golem|snow_golem|blaze|shulker|vex|allay|armor_stand|boat|minecart|breeze|slime|magma)/;
export const sangra = (e) => !SEM.test(e.typeId);

export function jato(dim, onde, dir, n, forca) {
  const m = new MolangVariableMap();
  m.setFloat("variable.n", Math.min(70, Math.round(n)));
  m.setFloat("variable.forca", forca);
  m.setFloat("variable.dx", dir.x);
  m.setFloat("variable.dy", dir.y);
  m.setFloat("variable.dz", dir.z);
  tenta(() => dim.spawnParticle("froggydude:sangue", onde, m));
}
export function poca(dim, onde, raio) {
  const chao = tenta(() => dim.getBlockBelow({ x: onde.x, y: onde.y + 0.5, z: onde.z }, { maxDistance: 6, includePassableBlocks: false }));
  if (!chao) return;
  const m = new MolangVariableMap();
  m.setFloat("variable.raio", raio);
  tenta(() => dim.spawnParticle("froggydude:poca", { x: onde.x, y: chao.y + 1.01 + Math.random() * 0.02, z: onde.z }, m));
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
