// Caça aos bugs 2: parede nas costas dele, cavalo, sapo morto no meio da cena, fogo e lava, teto baixo na língua.
import { InputPermissionCategory as Tecla } from "@minecraft/server";
export async function CENA(c) {
  const { limpa, espera, vida } = c, anda = () => c.p.inputPermissions.isPermissionCategoryEnabled(Tecla.Movement);
  await limpa();
  // 1. a vítima num corredor de 1 bloco, com parede 1 bloco atrás de onde ele vai ficar
  c.volta(); await c.esp(5); c.nasce(8.8); await c.esp(3); c.d.runCommand("fill 2 121 0 2 124 0 stone"); await c.esp(2);
  c.d.runCommand("fill 2 121 0 2 124 0 air"); c.d.runCommand("froggydude:golpe jump_pin"); await espera("jump_pin", 60); await c.esp(6); c.d.runCommand("fill 2 121 0 2 124 0 stone"); let pior = 0, v0 = c.sapo.getComponent("health").currentValue;
  for (let i = 0; i < 40; i++) { await c.esp(1); const l = c.sapo.location; const b = c.d.getBlock({ x: Math.floor(l.x), y: 122, z: Math.floor(l.z) }); if (!b.isAir) pior++; }
  c.say(`== 1 parede no lugar dele: ${pior} ticks dentro do bloco, pose ${c.anim()}, vida ${v0} -> ${c.sapo.getComponent("health").currentValue.toFixed(1)}`); c.d.runCommand("fill 2 121 0 2 124 0 air"); await limpa();
  // 2. o golpe final com ela a cavalo
  c.volta(); await c.esp(5); const cav = c.d.spawnEntity("minecraft:boat", { x: 0.5, y: 121, z: 0.5 }); await c.esp(3); cav.getComponent("minecraft:rideable").addRider(c.p); await c.esp(5);
  const montou = !!c.p.getComponent("minecraft:riding"); c.nasce(4.5); await c.esp(3); c.p.runCommand("froggydude:froggydude golpefinal"); await c.esp(20);
  c.say(`== 2 montada (${montou}): pose ${c.anim()} ainda montada ${!!c.p.getComponent("minecraft:riding")} dela ${c.p.location.x.toFixed(2)},${c.p.location.y.toFixed(2)} sapo ${c.sapo.location.x.toFixed(2)},${c.sapo.location.y.toFixed(2)}`);
  // 3. matam ele no meio: antes de arrancar (ela vive) e depois (ela morre)
  c.sapo.kill(); await c.esp(10); c.say(`== 3a sapo morto antes de arrancar: vida dela ${vida()} anda ${anda()} preso ${c.p.hasTag("froggydude_preso")}`); await limpa();
  c.volta(); await c.esp(5); c.nasce(4.5); await c.esp(3); c.p.runCommand("froggydude:froggydude golpefinal"); await c.esp(45); c.sapo.kill(); await c.esp(10);
  c.say(`== 3b sapo morto depois do braço: vida dela ${vida()} anda ${anda()} preso ${c.p.hasTag("froggydude_preso")}`); await limpa();
  // 4. fogo e lava
  c.volta(); c.p.teleport({ x: -30, y: 121, z: 0.5 }); await c.esp(5); c.nasce(10.5); await c.esp(5); v0 = c.sapo.getComponent("health").currentValue; c.d.runCommand("fill 8 121 -2 13 121 3 lava"); await c.esp(50);
  c.say(`== 4 na lava 2,5 s: vida ${v0} -> ${c.sapo.isValid ? c.sapo.getComponent("health").currentValue.toFixed(1) : "sumiu"}`); c.d.runCommand("fill 0 121 -12 22 121 12 air");
}
