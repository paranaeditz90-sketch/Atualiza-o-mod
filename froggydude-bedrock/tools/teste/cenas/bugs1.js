// Caça aos bugs 1: gente presa, dano com armadura, alvo que morre longe, barco.
import { GameMode, InputPermissionCategory as Tecla, system } from "@minecraft/server";
export async function CENA(c) {
  const { limpa, espera, vida } = c, anda = () => c.p.inputPermissions.isPermissionCategoryEnabled(Tecla.Movement);
  await limpa();
  // 1. vira criativo no meio da marreta
  const pegou = await c.derrubado();
  await c.esp(8); const cena = c.anim(); c.p.setGameMode(GameMode.Creative); await c.esp(40);
  c.say(`== 1 criativo no meio (${pegou} -> ${cena}): anda ${anda()} preso ${c.p.hasTag("froggydude_preso")} pose ${c.anim()}`);
  c.p.setGameMode(GameMode.Survival); await limpa();
  // 2. armadura: quanto o "antes do dano" diz e quanto entra
  c.volta(); await c.esp(8);
  for (const [s, i] of [["head", "netherite_helmet"], ["chest", "netherite_chestplate"], ["legs", "netherite_leggings"], ["feet", "netherite_boots"]]) c.d.runCommand(`replaceitem entity @a slot.armor.${s} 0 ${i}`);
  await c.esp(5); c.p.getComponent("health").setCurrentValue(7); c.nasce(2.6); await c.esp(2); c.d.runCommand("froggydude:golpe bite"); await espera("bite"); await c.esp(12);
  c.say(`== 2 netherite inteira, 7 de vida, mordida de 8: vida ${vida().toFixed(2)} pose ${c.anim()}`);
  c.d.runCommand("replaceitem entity @a slot.armor.head 0 air"); for (const s of ["chest", "legs", "feet"]) c.d.runCommand(`replaceitem entity @a slot.armor.${s} 0 air`); await limpa();
  // 3. o alvo morre de outra coisa, longe dele
  c.volta(); await c.esp(8); c.nasce(30.5); await c.esp(25); c.p.kill(); await c.esp(6);
  c.say(`== 3 o alvo morreu sozinho a 30 blocos: pose ${c.anim()} (feed_mob = banquete no ar)`); await limpa();
  // 4. barco
  c.volta(); await c.esp(8); c.p.teleport({ x: -30, y: 121, z: 0.5 }); c.nasce(10.5); c.d.spawnEntity("minecraft:boat", { x: 9.2, y: 121, z: 0.5 }); c.d.spawnEntity("minecraft:minecart", { x: 7, y: 121, z: 0.5 }); await c.esp(60);
  const r = c.sapo.getComponent("minecraft:riding")?.entityRidingOn; c.say(`== 4 barco: em cima de ${r?.typeId ?? "nada"} x ${c.sapo.location.x.toFixed(1)} barcos ${c.d.getEntities().filter((e) => /boat|minecart/.test(e.typeId)).length}`);
}
