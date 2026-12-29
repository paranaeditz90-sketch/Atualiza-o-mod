// Sem o braço esquerdo (player/ArmLoss e client/ArmlessRendering do Java): 3 corações a menos, a mão esquerda ocupada pelo toco e o ombro
// sangrando sem parar. O sangramento sozinho não mata: para em 3 corações. O braço só volta quando a pessoa morre.
import { EquipmentSlot, EntityDamageCause, GameMode, ItemLockMode, ItemStack, world } from "@minecraft/server";
import { gore } from "./ajustes.js";
import { naCena } from "./golpe_final.js";
import { presa } from "./presa.js";
import { jato, jorra, poca } from "./sangue.js";
import { toca } from "./som.js";
import { ehJogador, soma, tenta, vezes, vida, vivo } from "./util.js";

const MARCA = "froggydude:sem_braco", TOCO = "froggydude:toco";
/** A vida máxima do Bedrock não muda por script: ela fica com 20, mas nunca passa de 14. */
export const VIDA = 14;
const PISO = 6, DANO = 160, ESGUICHO = 24;
/** O desenho sem o braço vai por dois controladores, um de cada vez: enquanto um recomeça, o outro segura (e quem chega depois recebe). */
const MAO = ["froggydude_braco_a", "froggydude_braco_b"], REFAZ = 40;

/** id -> { p, t, ve: quem está vendo sem o braço } */
const sem = new Map();
export const semBraco = (p) => sem.has(p?.id);
export const daPraArrancar = (p) => ehJogador(p) && vivo(p) && !semBraco(p) && [GameMode.Survival, GameMode.Adventure].includes(tenta(() => p.getGameMode()));

/** Pra fora do lado esquerdo, e onde ficava o ombro: em pé, agachado ou deitado de costas embaixo dele. */
function lado(p) {
  const y = (tenta(() => p.getRotation().y, 0) * Math.PI) / 180;
  return { x: Math.cos(y), y: 0, z: Math.sin(y) };
}
export function ombro(p) {
  const l = lado(p), deitada = presa(p);
  const onde = soma(p.location, vezes(l, 0.36));
  if (deitada) return soma(onde, { x: -l.z * 0.2, y: 0.25, z: l.x * 0.2 });
  return soma(onde, { x: 0, y: tenta(() => p.isSneaking) ? 1.05 : 1.32, z: 0 });
}

function tocoNaMao(p) {
  const e = tenta(() => p.getComponent("minecraft:equippable")), tinha = tenta(() => e.getEquipment(EquipmentSlot.Offhand));
  if (!e || tinha?.typeId === TOCO) return;
  const i = new ItemStack(TOCO, 1);
  i.lockMode = ItemLockMode.slot;
  i.keepOnDeath = true; // senão o toco caía no chão junto com as coisas dela
  e.setEquipment(EquipmentSlot.Offhand, i);
  if (!tinha) return;
  const sobra = tenta(() => p.getComponent("minecraft:inventory").container.addItem(tinha), tinha);
  if (sobra) tenta(() => p.dimension.spawnItem(sobra, p.location));
}
function tiraToco(p) {
  const e = tenta(() => p.getComponent("minecraft:equippable"));
  if (tenta(() => e.getEquipment(EquipmentSlot.Offhand)?.typeId) === TOCO) tenta(() => e.setEquipment(EquipmentSlot.Offhand));
}
const veste = (p, qual, mao, players) => players.length && tenta(() => p.playAnimation("animation.froggydude." + qual, { controller: mao, blendOutTime: 0, ...(qual === "sem_braco" ? { stopExpression: "q.life_time<0" } : {}), players }));

/** Quem desligou o gore vê o braço no lugar. */
function desenha(s) {
  const todos = world.getAllPlayers(), ve = todos.filter((q) => gore(q).corta);
  veste(s.p, "sem_braco", MAO[(s.vez = 1 - (s.vez ?? 0))], ve);
  const volta = todos.filter((q) => s.ve?.has(q.id) && !gore(q).corta);
  for (const m of MAO) veste(s.p, "vitima_solta", m, volta);
  s.ve = new Set(ve.map((q) => q.id));
}
const aperta = (p) => vida(p) > VIDA && tenta(() => p.getComponent("minecraft:health").setCurrentValue(VIDA));
function guarda(p) {
  const s = { p, t: 0 };
  sem.set(p.id, s);
  aperta(p); // antes da mordida que vem junto: ela tira do que sobrou
  desenha(s);
  tocoNaMao(p);
}

/** Arranca agora. O rasgo, o jato e a poça são daqui (ArmLoss.removeArm); o resto é de quem arrancou. */
export function arranca(p) {
  if (!daPraArrancar(p)) return false;
  tenta(() => p.setDynamicProperty(MARCA, true));
  const onde = ombro(p);
  guarda(p);
  jato(p.dimension, onde, soma(lado(p), { x: 0, y: 0.8, z: 0 }), 55, 8.4);
  jato(p.dimension, onde, { x: 0, y: -1, z: 0 }, 12, 1.6);
  poca(p.dimension, p.location, 1.2);
  toca(p.dimension, onde, "froggydude.rip", { volume: 1, pitch: 0.9 });
  return true;
}
/** Morreu: nasce inteira. */
export function devolve(p) {
  const s = sem.get(p.id);
  sem.delete(p.id);
  tenta(() => p.setDynamicProperty(MARCA));
  tiraToco(p);
  if (s) for (const m of MAO) veste(p, "vitima_solta", m, world.getAllPlayers());
}
/** Entrou no mundo (ou o script religou): a marca vai com o jogador. */
export function confere(p) {
  if (!tenta(() => p.getDynamicProperty(MARCA))) return devolve(p);
  guarda(p);
}
export const saiu = (id) => sem.delete(id);

/** Todo tick do mundo. */
export function sangraTodos() {
  for (const s of sem.values()) {
    const p = s.p, t = ++s.t;
    if (!tenta(() => p.isValid, false)) {
      sem.delete(p.id);
      continue;
    }
    if (t % REFAZ === 0) tenta(() => desenha(s));
    if (!vivo(p)) continue;
    if (t % 10 === 0) tenta(() => tocoNaMao(p));
    aperta(p);
    if (naCena(p.id)) continue; // no golpe final quem sangra é o corpo deitado
    tenta(() => pinga(p, t));
  }
}
function pinga(p, t) {
  const dim = p.dimension;
  if (t % 4 && t % 30 && t % DANO) return;
  const l = lado(p), onde = ombro(p);
  if (t % 4 === 0) jato(dim, soma(onde, { x: 0, y: -0.1, z: 0 }), { x: 0, y: -1, z: 0 }, 1, 0.8);
  // esguicho pra fora do ombro no ritmo do coração, e a poça que vai ficando pra trás
  if (t % ESGUICHO === 0) jorra(dim, soma(onde, vezes(l, 0.25)), soma(l, { x: 0, y: 0.4, z: 0 }), 4, 9);
  if (t % 30 === 0 && p.isOnGround) poca(dim, soma(onde, vezes(l, 0.15)), 0.3);
  if (t % DANO === 0 && vida(p) > PISO + 0.5) tenta(() => p.applyDamage(1, { cause: EntityDamageCause.magic }));
}

/**
 * A cura não passa do que sobrou. (Aqui dentro a vida já vem com a cura somada, como no dano.) O jogo cobra a comida mesmo da cura que não
 * entrou: devolve, porque no Java quem está com a vida cheia não gasta.
 */
export function limitaCura(ev, depois) {
  const p = ev.healedEntity;
  if (!sem.has(p.id)) return;
  const cabe = VIDA - (vida(p) - ev.healing);
  if (cabe >= ev.healing) return;
  if (cabe > 0) return void (ev.healing = cabe);
  ev.cancel = true;
  const c = ["hunger", "saturation", "exhaustion"].map((n) => tenta(() => p.getComponent("minecraft:player." + n))), tinha = c.map((x) => tenta(() => x.currentValue));
  depois(() => c.forEach((x, i) => tinha[i] !== undefined && tenta(() => x.setCurrentValue(tinha[i]))));
}
