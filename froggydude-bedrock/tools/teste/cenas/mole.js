// O tiro: ele voa longe mole, a conversa ("I love pain", "shoot me"), atirar nele caído dá raiva, e o fim da raiva é o bote na cabeça.
import { ItemStack } from "@minecraft/server";
export async function CENA(c) {
  const { p, d, say, esp } = c, pecas = () => d.getEntities({ type: "froggydude:pedaco" }).length, conta = async (n, faz) => { let de = "-", troca = ""; for (let t = 0; t < n; t++) { const a = c.anim(); if (a !== de) (troca += ` ${t}:${a}`), (de = a); if (faz?.(t, a)) break; await esp(1); } return troca; };
  p.setItem(new ItemStack("minecraft:bow", 1), 0, true); p.getComponent("inventory").container.setItem(5, new ItemStack("minecraft:arrow", 30)); p.commandPermissionLevel = 2;
  c.nasce(4); await esp(3); const x0 = c.sapo.location.x; p.runCommand("froggydude:froggydude mole"); await esp(2); say(`== voando com ${pecas()} partes`); await esp(40); const l = c.sapo.location; say(`== caiu a ${Math.abs(l.x - x0).toFixed(1)} blocos (Java: uns 11), pose ${c.anim()}`);
  p.teleport({ x: l.x - 5, y: 121, z: l.z }); await esp(150); say(`== 7 s perto dele com o arco: ainda caído ${c.anim() === "revive_lie"}`);
  let n = 0; for (let k = 0; k < 2; k++) { const e = c.sapo.location, f = d.spawnEntity("minecraft:arrow", { x: e.x, y: e.y + 2.6, z: e.z }), q = f.getComponent("projectile"); q.owner = p; q.shoot({ x: 0, y: -2, z: 0 }); n++; await esp(12); }
  say(`== ${n} flechas nele caído:${await conta(420, (t, a) => a === "head_grab")} | presa ${c.preso()}, partes ${pecas()}`);
  await esp(20); p.useItemInSlot(0); await esp(22); p.stopUsingItem(); await esp(3); say(`== atirou deitada: solta ${!c.preso()}, pose ${c.anim()}`); await esp(30); say(`== voou ${Math.hypot(c.sapo.location.x - p.location.x, c.sapo.location.z - p.location.z).toFixed(1)} blocos`); await c.limpa(5);
}
