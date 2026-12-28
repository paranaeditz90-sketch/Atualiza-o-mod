// Liga tudo: um FroggyDude por mundo, os eventos e os comandos.
import { world, system, Difficulty } from "@minecraft/server";
import { Sapo } from "./sapo.js";
import { registra } from "./comandos.js";
import { confere } from "./presa.js";
import { toca } from "./som.js";
import { tenta } from "./util.js";

export const TIPO = "froggydude:froggydude";
/** id da entidade -> o cérebro dela */
export const sapos = new Map();

function adota(e) {
  if (e.typeId !== TIPO || sapos.has(e.id)) return;
  // um por mundo: o novo fica, o que já existia some
  for (const [id, s] of sapos) {
    s.acaba();
    tenta(() => s.e.remove());
    sapos.delete(id);
  }
  sapos.set(e.id, new Sapo(e));
}
system.beforeEvents.startup.subscribe((ev) => registra(ev.customCommandRegistry, sapos));

world.afterEvents.entitySpawn.subscribe((ev) => {
  if (tenta(() => ev.entity.typeId === "froggydude:gancho" && ev.cause === "Loaded")) tenta(() => ev.entity.remove());
  else tenta(() => adota(ev.entity));
});
world.afterEvents.entityLoad.subscribe((ev) => {
  if (tenta(() => ev.entity.typeId) === "froggydude:gancho") tenta(() => ev.entity.remove());
  else tenta(() => adota(ev.entity));
});

world.beforeEvents.entityHurt.subscribe((ev) => {
  const bateu = ev.damageSource.damagingEntity;
  if (bateu && tenta(() => bateu.typeId) === TIPO) {
    // o golpe automático do jogo só serve pra ele correr atrás: quem machuca é o cérebro
    const s = sapos.get(bateu.id);
    if (!s || !s.batendo) ev.cancel = true;
    return;
  }
  const s = sapos.get(ev.hurtEntity.id);
  if (!s) return;
  const q = s.antesDoDano(ev.damageSource, ev.damage);
  if (q <= 0) ev.cancel = true;
  else ev.damage = q;
});
world.afterEvents.entityHurt.subscribe((ev) => {
  const s = sapos.get(tenta(() => ev.hurtEntity.id));
  if (s) tenta(() => s.apanhou(ev.damageSource, ev.damage));
});
world.afterEvents.entityDie.subscribe((ev) => {
  const e = ev.deadEntity;
  const s = sapos.get(e.id);
  if (s) {
    s.acaba();
    tenta(() => toca(e.dimension, e.location, "froggydude.death"));
    sapos.delete(e.id);
    return;
  }
  for (const o of sapos.values()) if (o.alvo?.id === e.id && o.estado !== "FEAST") tenta(() => o.matou(e));
});

system.runInterval(() => {
  const agora = system.currentTick;
  for (const [id, s] of sapos) {
    if (!tenta(() => s.e.isValid, false)) {
      s.acaba();
      sapos.delete(id);
      continue;
    }
    if (agora % 40 === 0 && world.getDifficulty() === Difficulty.Peaceful) {
      s.acaba();
      s.e.remove();
      continue;
    }
    try {
      s.tick();
    } catch (err) {
      console.error(`[FroggyDude] ${s.estado} t=${s.t}: ${err}\n${err?.stack ?? ""}`);
      tenta(() => {
        s.acaba();
        s.muda("IDLE");
      });
    }
  }
  if (agora % 10 === 0) confere();
}, 1);

// já estava no mundo quando o script ligou
system.run(() => {
  for (const d of ["overworld", "nether", "the_end"]) for (const e of tenta(() => world.getDimension(d).getEntities({ type: TIPO }), []) ?? []) adota(e);
});
