export async function CENA(c) {
  const p = c.p, d = c.d, vs = () => c.sapo.getComponent("health").currentValue.toFixed(1), at = () => `${c.f(c.sapo.location.x)},${c.f(c.sapo.location.z)}`;
  c.volta(); await c.esp(10);
  c.say("== fase 2 pela vida");
  c.nasce(20); await c.esp(20); c.sapo.getComponent("health").setCurrentValue(270); await c.esp(12); c.say("comecou em " + at()); await c.esp(150); c.say("acabou de se contorcer em " + at()); await c.esp(20);
  c.cura();
  let v0 = vs();
  const f = d.spawnEntity("minecraft:arrow", { x: c.sapo.location.x + 2.5, y: c.sapo.location.y + 1, z: c.sapo.location.z }); f.getComponent("projectile").owner = p; f.getComponent("projectile").shoot({ x: -2.5, y: 0, z: 0 });
  await c.esp(8); c.say(`flecha na fase 2: vida do sapo ${v0} -> ${vs()}`); c.cura();
  v0 = vs(); c.sapo.applyDamage(10, { cause: "entityAttack", damagingEntity: p }); await c.esp(12); c.say(`espadada de 10: vida do sapo ${v0} -> ${vs()}`);
  await c.esp(120); c.cura();
  c.sapo.kill(); await c.esp(30); c.say("morto: teclas=" + [1, 2, 6].map((k) => p.inputPermissions.isPermissionCategoryEnabled(k)).join() + " alvo=" + p.hasTag("froggydude_alvo") + " preso=" + p.hasTag("froggydude_preso"));
  c.say("== jogador no criativo e um porco: ele ignora o jogador e, com fome, caca o porco");
  p.setGameMode("Creative"); c.nasce(20); await c.esp(2); d.spawnEntity("minecraft:pig", { x: 27, y: 121, z: 3 }); await c.esp(40);
  c.say("== fuga: jogador correndo em volta");
  p.setGameMode("Survival"); c.volta(); c.nasce(18);
  for (let i = 0; i < 14; i++) { try { p.moveToLocation({ x: [30, 30, -30, -30][i % 4], y: 121, z: [-20, 20, 20, -20][i % 4] }, { speed: 1 }); } catch (e) { c.say("" + e); } await c.esp(18); if (i % 3 === 2) c.cura(); }
}
