// Níveis de IA parado na frente dele: golpes em 15 s e o dano da mordida; o Mín não quebra porta de ferro; o Real chega de mansinho.
export async function CENA(c) {
  const nivel = (n) => c.p.runCommand("froggydude:ia " + n).successCount; let danos = [];
  const { world } = await import("@minecraft/server"); world.afterEvents.entityHurt.subscribe((e) => e.hurtEntity.typeId === "minecraft:player" && danos.push(+e.damage.toFixed(1)));
  nivel("max"); // sem ser o dono: não pode mudar nada (continua no Alto)
  for (const n of ["sem permissão", "min", "alto", "max"]) {
    if (n !== "min" || (c.p.commandPermissionLevel = 2)) n.length < 6 && nivel(n); await c.limpa(3); c.volta(); c.nasce(2.6); await c.esp(2); danos = []; let m = 0, de = ""; for (let i = 0; i < 160; i++) { c.d.runCommand("froggydude:golpe bite"); await c.esp(1); c.cura(); const a = c.anim(); if (a === "bite" && de !== "bite") m++; de = a; }
    c.say(`== ${n}: ${m} mordidas em 8 s, dano de cada ${[...new Set(danos)].slice(0, 4)}`);
  }
  for (const n of ["min", "alto"]) { // porta de ferro num corredor
    nivel(n); await c.limpa(3); c.volta(); c.d.runCommand("fill 4 121 -3 4 124 4 stone"); c.d.runCommand("setblock 4 121 0 air"); c.d.runCommand("setblock 4 122 0 air"); c.d.runCommand('setblock 4 121 0 iron_door ["minecraft:cardinal_direction"="east"]');
    c.p.teleport({ x: -3.5, y: 121, z: 0.5 }); c.nasce(8.5); await c.esp(100); const b = c.d.getBlock({ x: 4, y: 121, z: 0 }); c.say(`== ${n}: porta de ferro depois de 5 s: ${b.typeId}, sapo em x ${c.sapo.location.x.toFixed(1)}`); c.d.runCommand("fill 4 121 -3 4 124 4 air");
  }
  nivel("alto");
}
