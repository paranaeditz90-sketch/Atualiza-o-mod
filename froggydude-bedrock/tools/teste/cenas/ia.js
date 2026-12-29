// Os níveis de IA: quanto leva pra alcançar quem foge de lado, de quanto em quanto tempo ataca, quanto dano dá, e o ziguezague contra o arco.
import { ItemStack } from "@minecraft/server";
export async function CENA(c) {
  const nivel = (n) => c.p.runCommand("froggydude:ia " + n).successCount;
  const d2 = () => Math.hypot(c.sapo.location.x - c.p.location.x, c.sapo.location.z - c.p.location.z);
  c.p.commandPermissionLevel = 2; // dono do mundo: só ele muda a IA
  for (const n of ["min", "medio", "alto", "extra", "max"]) {
    nivel(n); await c.limpa(3); c.volta(); c.p.teleport({ x: 16, y: 121, z: -26 }); await c.esp(4); c.nasce(0.5, -26); await c.esp(2);
    c.p.isSprinting = true; c.p.move(0, 1, 1); // foge de lado (z cresce)
    let t = 0, v = 0, antes = null, lado = 0; for (; t < 150 && d2() > 2.7; t++) { c.d.runCommand("froggydude:golpe bite"); if (c.anim() === "bite") break; await c.esp(1); const l = c.sapo.location; if (antes && t > 20 && /^run|crouch/.test(c.anim())) v = Math.max(v, Math.hypot(l.x - antes.x, l.z - antes.z)); antes = { ...l }; if (t === 25) lado = (l.z + 26) / Math.max(0.01, l.x - 0.5); }
    c.p.stopMoving(); c.p.isSprinting = false;
    c.say(`== ${n}: alcançou quem fugia de lado em ${t} ticks (dist ${d2().toFixed(1)}), maior velocidade ${v.toFixed(2)}, rumo no tick 25 ${lado.toFixed(2)}`);
  }
  // miram o arco nele: do Extra pra cima ele vem em ziguezague
  for (const n of ["alto", "max"]) {
    nivel(n); await c.limpa(3); c.volta(); c.p.teleport({ x: 24, y: 121, z: 0.5 }); c.p.setItem(new ItemStack("bow"), 0, true); c.d.runCommand("give @a arrow 5"); await c.esp(4); c.nasce(0.5); await c.esp(8);
    c.p.lookAtEntity(c.sapo); await c.esp(3); c.p.useItemInSlot(0); let zs = []; for (let i = 0; i < 40 && d2() > 5; i++) { await c.esp(1); c.p.lookAtEntity(c.sapo); zs.push(c.sapo.location.z); }
    c.p.stopUsingItem(); c.say(`== ${n}: com o arco apontado, andou de lado ${(Math.max(...zs) - Math.min(...zs)).toFixed(2)} blocos em ${zs.length} ticks`);
  }
  nivel("alto");
}
