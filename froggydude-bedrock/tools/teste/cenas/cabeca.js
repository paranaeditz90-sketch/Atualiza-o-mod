// A cutscene da cabeça: não se solta (só a cabeça sai), 2 golpes de espada, 3 socos, segurar o botão não vale, e ele morrendo no meio.
import { ItemStack } from "@minecraft/server";
export const conta = async (c, n, faz) => { let de = "-", troca = ""; for (let t = 0; t < n; t++) { const a = c.anim(); if (a !== de) (troca += ` ${t}:${a}`), (de = a); if (await faz?.(t, a)) break; await c.esp(1); } return troca; };
export async function CENA(c) {
  const { p, d, say, esp } = c, pecas = () => d.getEntities({ type: "froggydude:pedaco" }).length, dele = () => Math.hypot(c.sapo.location.x - p.location.x, c.sapo.location.z - p.location.z).toFixed(1), v = () => c.vida().toFixed(1), vs = () => c.sapo.getComponent("health").currentValue.toFixed(1);
  const pede = async () => { p.commandPermissionLevel = 2; p.runCommand("froggydude:froggydude cabeca"); return c.espera("head_grab", 40); };
  c.nasce(12); await esp(2); say(`== agarrou: ${await pede()} a ${dele()} blocos, presa ${c.preso()}`);
  say(`== sem fazer nada:${await conta(c, 220, (t) => c.vida() <= 0)} | vida ${v()} presa ${c.preso()}`); await esp(5); c.volta(); await esp(5);
  p.setItem(new ItemStack("minecraft:diamond_sword", 1), 0, true); c.nasce(12); await esp(2); await pede(); await esp(30); const antes = vs(); p.attack(); await esp(14); /* o jogador falso só bate a cada 10 ticks */ say(`== 1 golpe de espada: ainda preso ${c.preso()}, ele perdeu ${(antes - vs()).toFixed(1)}`); p.attack(); await esp(3);
  const vi = pecas(); say(`== 2 golpes: solta ${!c.preso()}, pose ${c.anim()}, ${vi} partes no ar, gore ${c.sapo.getProperty("froggydude:pecas")}`);
  say(`== o corpo mole:${await conta(c, 260, (t, a) => { if (t === 25) say(`== caiu a ${dele()} blocos`); return t > 40 && !/revive_lie|ragdoll/.test(a); })} | partes no fim ${pecas()}, pecas ${c.sapo.getProperty("froggydude:pecas")}, vida dela ${v()}`);
  await c.limpa(3); c.volta(); p.getComponent("inventory").container.setItem(0); c.nasce(12); await esp(2); await pede(); await esp(10); for (let k = 0; k < 3; k++) { p.attack(); await esp(14); } say(`== 3 socos: solta ${!c.preso()}, pose ${c.anim()}`);
  await esp(20); p.teleport({ x: c.sapo.location.x + 1.2, y: 121, z: c.sapo.location.z }); await esp(2); p.lookAtLocation({ x: c.sapo.location.x, y: 121.6, z: c.sapo.location.z }); await esp(2); c.sapo.applyDamage(3, { cause: "entityAttack", damagingEntity: p }); say(`== soco nele caído, levanta na hora:${await conta(c, 70, (t, a) => t > 30 && !/revive_lie|ragdoll/.test(a))}`);
  await c.limpa(3); c.volta(); c.nasce(12); await esp(2); await pede(); await esp(25); p.runCommand("froggydude:froggydude renascer"); await esp(4); say(`== se despedaçou no meio: solta ${!c.preso()}, pose ${c.anim()}`); await c.limpa(5);
}
