// Barriga cheia (45 s sem caçar quem devorou), a resistência dele, e ele longe da simulação.
export async function CENA(c) {
  await c.limpa(); const vs = () => c.sapo.getComponent("health").currentValue;
  c.volta(); c.p.teleport({ x: -50, y: 121, z: 20 }); c.nasce(20.5); await c.esp(5);
  const bate = async (n, d) => { const a = vs(); c.p.runCommand("clear @s"); if (n) c.p.runCommand(`give @s ${n}`); await c.esp(12); c.sapo.applyDamage(d, { cause: "entityAttack", damagingEntity: c.p }); return `${(a - vs()).toFixed(1)}`; };
  c.say(`== resistência: mão ${await bate("", 10)} | machado ${await bate("netherite_axe", 40)} | espada 40 ${await bate("netherite_sword", 40)} | golpe de 300 ${await bate("netherite_sword", 300)} | de matar 900 ${await bate("mace", 900)} | de novo 900 ${await bate("mace", 900)}`);
  await c.limpa(3); c.volta(); c.nasce(4.5); await c.esp(3); c.p.runCommand("froggydude:froggydude golpefinal"); await c.esp(245);
  c.volta(); await c.esp(5); c.p.teleport({ x: c.sapo.location.x + 6, y: 121, z: c.sapo.location.z }); let cacou = -1; for (let i = 0; i < 200; i++) { await c.esp(1); if (c.p.hasTag("froggydude_alvo")) { cacou = i; break; } }
  c.say(`== barriga cheia: 10 s do lado dele, caçou ${cacou < 0 ? "NÃO (certo)" : "SIM em " + cacou}`);
}
