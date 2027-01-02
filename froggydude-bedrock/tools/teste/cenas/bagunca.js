// Bagunça: começa uma cena sorteada, interrompe numa hora sorteada e confere que não sobra ninguém preso nem nada no mundo.
import { world, system, GameMode, ItemStack, InputPermissionCategory as Tecla } from "@minecraft/server";
export async function CENA(c) {
  const { p, d, say, esp } = c, sorteia = (l) => l[Math.floor(Math.random() * l.length)], nether = world.getDimension("nether"), cmd = (a) => { p.commandPermissionLevel = 2; p.runCommand("froggydude:froggydude " + a); };
  const golpe = (g) => () => d.runCommand("froggydude:golpe " + g), vida = (e, v) => e.getComponent("health").setCurrentValue(v);
  const comeca = { ...Object.fromEntries(["bite", "tongue_whip", "tongue_grab", "tongue_capture", "jump_pin", "high_jump", "sky_drop", "arm_rip"].map((g) => [g, golpe(g)])), cabeca: () => cmd("cabeca"), mole: () => cmd("mole"), golpefinal: () => cmd("golpefinal"), fase2: () => cmd("fase2"), renascer: () => cmd("renascer"), braco: () => cmd("braco"), entrada: () => cmd("entrada"), irritar: () => cmd("irritar"), ceu: () => cmd("ceu"), raiva2: () => cmd("raiva2"),
    isca: () => d.spawnItem(new ItemStack("beef", 2), { x: 5, y: 121.3, z: 2 }).addTag("froggydude_isca") };
  const corta = { nada() {}, some: () => c.sapo.remove(), mata: () => p.kill(), criativo: () => p.setGameMode(GameMode.Creative), longe: () => p.teleport({ x: -50.5, y: 121, z: 10.5 }), nether: () => p.teleport({ x: 0, y: 100, z: 0 }, { dimension: nether }), dano400: () => c.sapo.applyDamage(400, { cause: "entityAttack", damagingEntity: p }), morresapo: () => c.sapo.kill(), teleporta: () => c.sapo.teleport({ x: 40, y: 121, z: -20 }),
    agua: () => d.runCommand("fill -3 121 -3 10 122 6 water"), cabeca: () => cmd("cabeca"), mole: () => cmd("mole"), golpefinal: () => cmd("golpefinal"), renascer: () => cmd("renascer"), fase2: () => cmd("fase2"), remover: () => cmd("remover") };
  // onde: aberto, sala de 3 de altura, corredor de 1 por 2, piscina, ilha de 7 por 7 no abismo
  const limpaLugar = () => { d.runCommand("fill -8 121 -8 14 128 9 air"); d.runCommand("fill -8 120 -8 14 120 9 stone"); d.runCommand("fill -8 105 -8 14 119 9 stone"); };
  const lugares = { aberto() {}, sala: () => d.runCommand("fill -4 120 -4 9 124 5 stone hollow"), corredor: () => { d.runCommand("fill -4 121 -1 12 124 1 stone"); d.runCommand("fill -4 121 0 12 122 0 air"); }, piscina: () => d.runCommand("fill -5 118 -5 10 120 6 water"), ilha: () => { d.runCommand("fill -8 105 -8 14 120 9 air"); d.runCommand("fill -3 120 -3 6 120 3 stone"); } };
  const TECLAS = ["Movement", "Camera", "Jump", "Sneak", "Dismount"], nossas = () => [d, nether].flatMap((x) => { try { return x.getEntities().filter((e) => /^froggydude:(?!froggydude)/.test(e.typeId)).map((e) => e.typeId.slice(11)); } catch { return []; } });
  let n = 0, ruim = 0;
  for (;;) {
    const a = sorteia(Object.keys(comeca)), b = sorteia(Object.keys(corta)), hora = 2 + Math.floor(Math.random() * 110), lugar = sorteia(Object.keys(lugares)), nome = `[${lugar}] ${a} + ${b} no ${hora}`; n++;
    try {
      limpaLugar(); await esp(2); c.volta(); p.setGameMode(GameMode.Survival); await esp(3); lugares[lugar](); await esp(2); c.nasce(3.5 + Math.random() * 3); await esp(4); p.addTag("teste"); comeca[a](); await esp(hora); const pose = c.anim(); try { corta[b](); } catch (e) { if (c.sapo?.isValid) say(`corta ${nome}: ${e}`); }
      const SEGURA = /smash|pin_hold|tongue_capture|finisher|arm_rip|intro|head_grab|jump_pin/; let solta = 0, pior = 0, igual = 0, empaca = 0, bobo = 0, bobeira = 0, ult = "", foi = "", presaEm = "";
      if (/finisher/.test(c.anim()) && d.getEntities({ type: "froggydude:pedaco" }).length) { ruim++; say(`== RUIM ${nome}: pedaços do corpo mole no golpe final`); }
      for (let t = 0; t < 130; t++) {
        await esp(1); const x = c.anim(), trava = !p.inputPermissions.isPermissionCategoryEnabled(Tecla.Movement) && p.getComponent("health").currentValue > 0; solta = trava && !SEGURA.test(x) ? solta + 1 : 0; if (solta > pior) (pior = solta), (presaEm = x);
        igual = x === ult && !/idle|walk|run|tired|revive|smash|pin_hold|contort|finisher|rage2|sky_|-/.test(x) ? igual + 1 : 0; ult = x; if (c.sapo?.isValid && p.dimension.id === d.id) { const l = c.sapo.location, q = p.location; bobo = /crouch_idle|frenzy_idle/.test(x) && p.getGameMode() === GameMode.Survival && p.getComponent("health").currentValue > 0 && Math.hypot(l.x - q.x, l.y - q.y, l.z - q.z) < 2.6 ? bobo + 1 : 0; bobeira = Math.max(bobeira, bobo); } empaca = Math.max(empaca, igual);
      }
      if (c.sapo?.isValid && c.sapo.dimension.id === d.id && !/revive|finisher|head|ragdoll/.test(ult)) { const l = c.sapo.location, b = d.getBlock({ x: l.x, y: l.y + 1, z: l.z }); if (b && !b.isAir && !b.isLiquid) { ruim++; say(`== RUIM ${nome}: ele dentro de ${b.typeId} em ${ult} ${JSON.stringify(l)}`); } }
      { const l = p.location, b = p.dimension.id === d.id && p.getComponent("health").currentValue > 0 && d.getBlock({ x: l.x, y: l.y + 0.9, z: l.z }); if (b && !b.isAir && !b.isLiquid) { ruim++; say(`== RUIM ${nome}: jogador dentro de ${b.typeId} em ${ult} ${JSON.stringify(l)}`); } }
      if (bobeira > 60) { ruim++; say(`== RUIM ${nome}: ${bobeira} ticks parado colado nela`); }
      foi = ult; if (pior > 5) { ruim++; say(`== RUIM ${nome} (pose ${pose}): travado ${pior} ticks sem ninguém segurando, em ${presaEm}`); } if (empaca > 110) { ruim++; say(`== RUIM ${nome}: empacou em ${foi} ${empaca} ticks`); } for (const e of d.getEntities({ type: "froggydude:froggydude" })) e.remove(); await esp(12);
      const falta = TECLAS.filter((t) => !p.inputPermissions.isPermissionCategoryEnabled(Tecla[t])), sobra = nossas(), tags = p.getTags().filter((t) => /^froggydude/.test(t)), itens = [d.getEntities({ tags: ["froggydude_alvo"] }).length];
      if (falta.length || sobra.length || tags.length || itens[0]) { ruim++; say(`== RUIM ${nome} (pose ${pose} -> ${foi}): teclas ${falta} sobra ${sobra} marcas ${tags} alvo ${itens}`); for (const t of tags) p.removeTag(t); }
    } catch (e) { say(`== ERRO ${nome}: ${e} ${e.stack?.split("\n")[0]}`); }
    if (p.dimension.id !== d.id) p.teleport({ x: 0.5, y: 121, z: 0.5 }, { dimension: d });
    limpaLugar(); for (const e of d.getEntities({ type: "minecraft:item" })) e.remove(); if (n % 5 === 0) say(`== feitas ${n}, ruins ${ruim}`);
  }
}
