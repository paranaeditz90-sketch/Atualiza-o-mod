// Como os golpes dele chegam (event/FroggyHits do Java): com armadura ele tira o mesmo que sem, e o escudo segura um golpe só, perde metade
// e voa da mão. A Resistência de poção continua valendo: ela não é armadura.
import { system, world, EquipmentSlot } from "@minecraft/server";
import { toca } from "./som.js";
import { chance, cl, ehJogador, rumo, tenta } from "./util.js";

const MAOS = [EquipmentSlot.Mainhand, EquipmentSlot.Offhand];
/** Ticks em que o jogo só deixa passar a diferença de um golpe mais forte que o último. */
const JANELA = 10;
/** id de quem apanhou -> { t, q }: o último golpe que entrou nela */
const ultimos = new Map();
const recente = (id) => {
  const u = ultimos.get(id);
  return u && system.currentTick - u.t < JANELA ? u : undefined;
};
/** Alguém (que não é ele) machucou: conta pra janela. */
export function anota(id, q) {
  if (!recente(id)) ultimos.set(id, { t: system.currentTick, q });
}
export const saiu = (id) => [ultimos, amarelos, antes].forEach((m) => m.delete(id));

export const resistencia = (a) => {
  const r = tenta(() => a.getEffect("resistance"));
  return r ? cl(1 - 0.2 * (r.amplifier + 1), 0, 1) : 1;
};
/**
 * O golpe `q` dele entrando (beforeEvents.entityHurt). O jogo mostra o dano já descontado da armadura e aceita outro no lugar. Dentro da
 * janela ele mostra só a diferença pro golpe de antes: pondo o dano cheio, contaria duas vezes. Devolve quanto entra.
 */
export function entra(ev, q) {
  const id = ev.hurtEntity.id, u = recente(id), quer = q - (u?.q ?? 0);
  if (ev.damage < quer - 0.01) ev.damage = quer;
  if (ultimos.size > 60) for (const [k, v] of ultimos) if (system.currentTick - v.t >= JANELA) ultimos.delete(k);
  ultimos.set(id, { t: u?.t ?? system.currentTick, q: Math.max(q, u?.q ?? 0) });
  return ev.damage;
}

// ---------------------------------------------------------------- os corações amarelos

/** O jogo não conta quanta absorção sobrou, então a conta é daqui: id do jogador -> quanto tem */
const amarelos = new Map(), antes = new Map();
const cheio = (ef) => 4 * (ef.amplifier + 1);
world.afterEvents.effectAdd.subscribe(({ entity, effect }) => /absorption/.test(effect.typeId) && ehJogador(entity) && amarelos.set(entity.id, cheio(effect)));
export function absorve(a) {
  const ef = ehJogador(a) && tenta(() => a.getEffect("absorption"));
  if (!ef) return amarelos.delete(a.id), 0;
  return amarelos.get(a.id) ?? cheio(ef);
}
/** Vai entrar dano num jogador: `tinha` = a vida antes dele. */
export const vaiDoer = (a, tinha) => absorve(a) > 0 && antes.set(a.id, tinha);
/** Entrou: o que não saiu da vida saiu dos amarelos. */
export function doeu(a, dano, ficou) {
  const tinha = antes.get(a.id);
  if (tinha === undefined) return;
  antes.delete(a.id);
  amarelos.set(a.id, Math.max(0, absorve(a) - Math.max(0, dano - (tinha - ficou))));
}

// ---------------------------------------------------------------- o escudo

const dur = (i) => i?.getComponent("minecraft:durability");
/** O escudo na mão dela (a do escudo levantado primeiro), ou nada. `costas` = ele não está na frente dela: aí o escudo não vale. */
export function escudoDe(a, sapo) {
  if (!ehJogador(a)) return;
  const eq = a.getComponent("minecraft:equippable");
  for (const mao of MAOS) {
    const item = tenta(() => eq.getEquipment(mao));
    if (item?.typeId !== "minecraft:shield") continue;
    const y = (a.getRotation().y * Math.PI) / 180, r = rumo(a.location, sapo.e.location);
    return { mao, item, gasto: dur(item)?.damage ?? 0, costas: -Math.sin(y) * r.x + Math.cos(y) * r.z < 0, colado: !!recente(a.id) };
  }
}
/** O golpe não entrou: foi o escudo? (levantado, ele gasta; com Inquebrável às vezes não gasta) */
export function segurou(a, esc) {
  const item = tenta(() => a.getComponent("minecraft:equippable").getEquipment(esc.mao)), gasto = dur(item)?.damage;
  return item?.typeId !== "minecraft:shield" || gasto > esc.gasto || (a.isSneaking && !esc.colado);
}

/** id do item -> até quando ninguém pega de volta */
const voando = new Map();
world.beforeEvents.entityItemPickup.subscribe((ev) => {
  const ate = voando.get(ev.item.id);
  if (ate === undefined) return;
  if (system.currentTick < ate) ev.cancel = true;
  else voando.delete(ev.item.id);
});
/** Arranca o escudo da mão e joga longe, gastando metade dele; o que já estava gasto arrebenta ali mesmo. */
export function arrancaEscudo(sapo, a, esc) {
  const max = dur(esc.item)?.maxDurability ?? 336, gasto = esc.gasto + Math.floor(max / 2), cabeca = a.getHeadLocation();
  a.getComponent("minecraft:equippable").setEquipment(esc.mao, undefined);
  if (gasto >= max) return toca(sapo.dim, a.location, "froggydude.escudo_quebra");
  const item = esc.item.clone();
  dur(item).damage = gasto;
  // um tapa de lado, um pouco pra trás dela e alto: cai a uns 20 blocos, como no Java; dá pra pegar depois de 2 segundos
  const r = rumo(sapo.e.location, a.location, { x: 1, y: 0, z: 0 }), lado = chance(0.5) ? 0.85 : -0.85;
  const e = sapo.dim.spawnItem(item, { x: a.location.x, y: cabeca.y - 0.3, z: a.location.z });
  for (const [k, ate] of voando) if (system.currentTick >= ate) voando.delete(k);
  voando.set(e.id, system.currentTick + 40);
  e.clearVelocity();
  e.applyImpulse({ x: r.x * 0.35 - r.z * lado, y: 0.55, z: r.z * 0.35 + r.x * lado });
  toca(sapo.dim, a.location, "froggydude.escudo_voa", { volume: 0.9 });
}
