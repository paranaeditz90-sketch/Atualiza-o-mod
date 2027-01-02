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
  globalThis.ANTES = d.getEntities().filter((e) => /^froggydude:/.test(e.typeId)).map((e) => `${e.typeId.slice(11)}${e.typeId.endsWith("froggydude") ? ` pose ${NOME[e.getProperty("froggydude:anim")]} pecas ${e.getProperty("froggydude:pecas")} vida ${e.getComponent("health").currentValue} y ${f(e.location.y)}` : ""}`).join(", ") || "nenhuma entidade nossa";
  d.runCommand("kill @e[type=!player]"); await esp(5);
  const p = spawnSimulatedPlayer({ dimension: d, x: 0.5, y: 121, z: 0.5 }, "Falso", GameMode.Survival);
  p.commandPermissionLevel = 2; p.runCommand("froggydude:ia alto"); await esp(2); p.commandPermissionLevel = 0; // a IA fica salva no mundo: toda cena começa no padrão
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
  const nasce = (x, z = 0.5) => { for (const e of d.getEntities({ type: "froggydude:froggydude" })) e.remove(); sapo = d.spawnEntity("froggydude:froggydude", { x, y: 121, z }); const q = p.location; sapo.setRotation({ x: 0, y: (Math.atan2(x - q.x, q.z - z) * 180) / Math.PI }); }; // (já olhando pra ela: de costas ele ia pelo cheiro)
  const volta = () => { try { if (p.getComponent("health").currentValue <= 0 || morto) { p.respawn(); morto = false; } p.teleport({ x: 0.5, y: 121, z: 0.5 }); cura(); } catch (e) { say("volta " + e); } };
  for (let i = 0; i < 40; i++) { if ([-40, 0.5, 20, 45].every((x) => { try { return !!d.getBlock({ x, y: 120, z: 3 }); } catch { return false; } })) break; await esp(5); }
  // o que outra cena deixou (piscina, abismo, parede), agora que o mapa carregou: o mundo de teste fica salvo
  for (let x = -64; x < 80; x += 16) { d.runCommand(`fill ${x} 116 -32 ${x + 15} 120 31 stone`); d.runCommand(`fill ${x} 121 -32 ${x + 15} 135 31 air`); }
  // ajudas das cenas
  const anim = () => { try { return NOME[sapo.getProperty("froggydude:anim")]; } catch { return "-"; } };
  const limpa = async (n = 25) => { for (let i = 0; i < n; i++) { for (const e of d.getEntities({ excludeTypes: ["minecraft:player"] })) e.remove(); await esp(1); } };
  const espera = async (qual, n = 90) => { const l = [qual].flat(); for (let i = 0; i < n && !l.includes(anim()); i++) await esp(1); return l.includes(anim()); };
  /** Deixa o jogador derrubado (marreta ou comendo): o bote baixo, até pegar. */
  const derrubado = async () => { for (let k = 0; k < 5; k++) { volta(); nasce(13); await esp(2); d.runCommand("froggydude:golpe jump_pin"); if (await espera(["smash", "pin_hold"], 90)) return anim(); } return "NUNCA PEGOU"; };
  // o renascer, gravado tick a tick ("[R] {...}"): tools/teste/renasce.py confere a física e tools/ver desenha a prévia
  const NUM = ["x", "y", "z", "qx", "qy", "qz", "qw"], COR = ["ex", "ey", "ez", "th", "sp", "gx", "gy", "gz", "fr", "wv", "lf"], le = (e, l) => l.map((k) => +e.getProperty("froggydude:" + k).toFixed(4));
  const restos = () => d.getEntities({ families: ["froggydude_cena"] }).length, vs = () => sapo.getComponent("health").currentValue.toFixed(0);
  const filma = async (nome, meio) => {
    let t = 0, pecas = null, de = "-", troca = "";
    for (; t < 900; t++) {
      const a = anim();
      if (a !== de) (troca += ` ${t}:${a}`), (de = a);
      if (t > 5 && !a.startsWith("revive")) break;
      pecas ??= d.getEntities({ type: "froggydude:pedaco" }).sort((x, y) => x.getProperty("froggydude:parte") - y.getProperty("froggydude:parte"));
      const corda = d.getEntities({ type: "froggydude:corda" })[0], l = sapo.location;
      const vivas = pecas.filter((e) => e.isValid);
      console.warn("[R] " + JSON.stringify({ n: nome, t, a, s: [l.x, l.y, l.z, sapo.getRotation().y].map((v) => +v.toFixed(3)), o: vivas[0] ? [vivas[0].location.x, vivas[0].location.y, vivas[0].location.z].map((v) => +v.toFixed(3)) : null, p: vivas.map((e) => le(e, NUM)), c: corda ? le(corda, COR) : null, ve: sapo.getProperty("froggydude:pecas") }));
      if (meio && (await meio(t))) return;
      await esp(1);
    }
    say(`== ${nome}: acabou no tick ${t}, vida ${vs()}, pose ${anim()}, restos ${restos()}; poses${troca}`);
  };
  const novo = async (x = 0.5) => { await limpa(6); volta(); p.teleport({ x: x + 14, y: 121, z: 0.5 }); nasce(x); await esp(10); };
  await CENA({ filma, novo, restos, vs, d, p, esp, say, nasce, volta, cura, get sapo() { return sapo; }, f, anim, limpa, espera, derrubado, vida: () => p.getComponent("health").currentValue, preso: () => p.hasTag("froggydude_preso") });
  say("FIM");
});
