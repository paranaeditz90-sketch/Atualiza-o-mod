import { world, system, GameMode } from "@minecraft/server";
import { spawnSimulatedPlayer } from "@minecraft/server-gametest";
import { ANIM } from "./gerado.js";
import { CENA } from "./cena.js";
const NOME = Object.fromEntries(Object.entries(ANIM).map(([a, b]) => [b, a]));
const say = (m) => console.warn("[T] " + m);
const f = (n) => n.toFixed(2);
world.afterEvents.worldLoad.subscribe(async () => {
  const d = world.getDimension("overworld");
  const esp = (n) => new Promise((r) => system.runTimeout(r, n));
  d.runCommand("tickingarea remove_all");
  d.runCommand("tickingarea add -64 0 -40 80 0 40 pista true");
  d.runCommand("gamerule domobspawning false"); d.runCommand("gamerule dodaylightcycle false"); d.runCommand("time set day");
  d.runCommand("difficulty normal"); d.runCommand("gamerule sendcommandfeedback false"); d.runCommand("gamerule naturalregeneration false");
  await esp(60);
  for (let x = -64; x < 80; x += 32) { d.runCommand(`fill ${x} 120 -32 ${x + 31} 120 31 stone`); d.runCommand(`fill ${x} 121 -32 ${x + 31} 128 31 air`); }
  await esp(20);
  d.runCommand("kill @e[type=!player]");
  const p = spawnSimulatedPlayer({ dimension: d, x: 0.5, y: 121, z: 0.5 }, "Falso", GameMode.Survival);
  say("jogador " + JSON.stringify(p.location));
  await esp(20);
  let sapo, morto = false;
  world.afterEvents.entityHurt.subscribe((e) => { try { say(`t${system.currentTick} DANO ${e.hurtEntity.typeId} -${f(e.damage)} de ${e.damageSource.damagingEntity?.typeId ?? "-"} (${e.damageSource.cause}) vida ${f(e.hurtEntity.getComponent("health").currentValue)}`); } catch {} });
  world.afterEvents.entityDie.subscribe((e) => { if (e.deadEntity.typeId === "minecraft:player") morto = true; say(`t${system.currentTick} MORREU ${e.deadEntity.typeId}`); });
  const cura = () => { try { p.getComponent("health").resetToMaxValue(); } catch {} };
  let ult = "";
  system.runInterval(() => {
    try {
      if (!sapo?.isValid) return;
      const a = NOME[sapo.getProperty("froggydude:anim")], l = sapo.location, v = sapo.getVelocity(), q = p.location;
      if (a !== ult || system.currentTick % 10 === 0) say(`t${system.currentTick} ${a} sapo ${f(l.x)},${f(l.y)},${f(l.z)} v ${f(Math.hypot(v.x, v.z))}/${f(v.y)} dist ${f(Math.hypot(l.x - q.x, l.z - q.z))} jog ${f(q.x)},${f(q.y)},${f(q.z)} lingua ${f(sapo.getProperty("froggydude:lingua"))} preso ${p.hasTag("froggydude_preso")} skin ${sapo.getProperty("froggydude:skin")}`);
      ult = a;
    } catch (e) { say("obs: " + e); }
  }, 1);
  const nasce = (x, z = 0.5) => { for (const e of d.getEntities({ type: "froggydude:froggydude" })) e.remove(); sapo = d.spawnEntity("froggydude:froggydude", { x, y: 121, z }); };
  const volta = () => { try { if (p.getComponent("health").currentValue <= 0 || morto) { p.respawn(); morto = false; } p.teleport({ x: 0.5, y: 121, z: 0.5 }); cura(); } catch (e) { say("volta " + e); } };
  for (let i = 0; i < 40; i++) { if ([-40, 0.5, 20, 45].every((x) => { try { return !!d.getBlock({ x, y: 120, z: 3 }); } catch { return false; } })) break; await esp(5); }
  await CENA({ d, p, esp, say, nasce, volta, cura, get sapo() { return sapo; }, f });
  say("FIM");
});
