// V10: a isca de carne (reto e com parede no meio), a adrenalina e o irritado do nada.
import { world, ItemStack } from "@minecraft/server";
export async function CENA(c) {
  const { p, d, say, esp } = c, h = p.getComponent("health"), carne = () => c.sapo.getProperty("froggydude:carne"); await c.limpa(3); p.commandPermissionLevel = 2;
  const isca = async (nome, tipo, n, x, z, alvoX, antes) => {
    await c.limpa(3); c.volta(); p.teleport({ x: alvoX, y: 121, z: 0.5 }); if (antes) await antes(); c.nasce(0.5); c.sapo.addTag("froggydude_calmo");
    let viuCaca = await c.espera(["run", "crouch_idle"], 60); const i = tipo && d.spawnItem(new ItemStack(tipo, n), { x, y: 121.2, z }); i?.clearVelocity(); if (tipo && nome !== "carne de ninguém") i.addTag("froggydude_isca");
    let t = 0, de = "-", troca = "", comeu = -1, fim = -1, maxCarne = 0; for (; t < 260; t++) { const a = c.anim(); c.cura(); maxCarne = Math.max(maxCarne, carne()); if (a !== de) (troca += ` ${t}:${a}`), (de = a); if (comeu < 0 && a === "weapon_eat") comeu = t; if (comeu >= 0 && fim < 0 && !["weapon_eat", "feed"].includes(a)) { fim = t; break; } if (comeu < 0 && ["bite", "smash", "pin_hold"].includes(a)) break; await esp(1); }
    say(`== ${nome}: caçando ${viuCaca}, começou a comer no tick ${comeu}, parou de comer em ${fim} (${fim - comeu} ticks), carne na boca ${maxCarne}, no chão ${i?.isValid ?? "-"}, guias sobrando ${d.getEntities({ type: "froggydude:isca" }).length}, alvo de novo ${p.hasTag("froggydude_alvo")};${troca}`);
  };
  await isca("3 bifes ao lado", "beef", 3, 4.5, 6.5, 14.5); await isca("1 porco assado", "cooked_porkchop", 1, 4.5, -5.5, 14.5); await isca("pão não é isca", undefined, 0, 0, 0, 12.5);
  await isca("carne de ninguém", "beef", 3, 4.5, 6.5, 12.5);
  // um buraco sem fundo no meio do caminho: vê a carne do outro lado e tem que dar a volta
  await isca("do outro lado de um buraco", "chicken", 2, 9.5, 0.5, 24.5, async () => { d.runCommand("fill 4 100 -4 7 120 4 air"); await esp(3); }); d.runCommand("fill 4 100 -4 7 120 4 stone");
  // largando de verdade
  await c.limpa(3); c.volta(); d.runCommand("replaceitem entity @a slot.weapon.mainhand 0 mutton 2"); await esp(3); p.dropSelectedItem(); await esp(3); say(`== largou carneiro: marcado ${d.getEntities({ type: "minecraft:item" })[0]?.hasTag("froggydude_isca")}`);
  await c.limpa(3); d.runCommand("replaceitem entity @a slot.weapon.mainhand 0 bread 2"); await esp(3); p.dropSelectedItem(); await esp(3); say(`== largou pão: marcado ${d.getEntities({ type: "minecraft:item" })[0]?.hasTag("froggydude_isca")}`); d.runCommand("clear @a");
  // apanhou mastigando: cospe
  await c.limpa(3); c.volta(); p.teleport({ x: 14.5, y: 121, z: 0.5 }); c.nasce(0.5); c.sapo.addTag("froggydude_calmo"); await c.espera(["run", "crouch_idle"], 60); const i = d.spawnItem(new ItemStack("rabbit", 4), { x: 5, y: 121.2, z: 0.5 }); i.addTag("froggydude_isca"); await c.espera("weapon_eat", 90); await esp(6); c.sapo.applyDamage(5, { cause: "entityAttack", damagingEntity: p }); await esp(2);
  const s = d.getEntities({ type: "minecraft:item" })[0]; say(`== apanhou mastigando: carne na boca ${carne()}, cuspiu ${s?.getComponent("item").itemStack.typeId} x${s?.getComponent("item").itemStack.amount}, isca de novo ${s?.hasTag("froggydude_isca")}`);
}
