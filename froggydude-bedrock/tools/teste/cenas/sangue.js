// Todo mundo sangra (GoreEvents), ele vai se sujando, a boca fica da cor do que comeu, a água lava.
export async function CENA(c) {
  const { p, d, say, esp } = c, skin = () => c.sapo.getProperty("froggydude:skin"), boca = () => c.sapo.getProperty("froggydude:boca"), grau = () => Math.floor((skin() % 8) / 2);
  // bater num porco, num zumbi e num esqueleto (só não pode dar erro no log: partícula o servidor não conta)
  for (const t of ["pig", "zombie", "skeleton", "bee"]) { const e = d.spawnEntity("minecraft:" + t, { x: 2.5, y: 121, z: 0.5 }); await esp(3); const v = e.getComponent("health"); e.applyDamage(3, { cause: "entityAttack", damagingEntity: p }); await esp(12); e.applyDamage(100, { cause: "entityAttack", damagingEntity: p }); await esp(5); say(`== bati no ${t}: ${v.isValid ? v.currentValue : "morto"}`); }
  await c.limpa(5);
  say(`== marreta: ${await c.derrubado()}`); c.volta();
  for (let k = 0; k < 6 && c.anim() !== "smash"; k++) { await c.derrubado(); }
  if (c.anim() === "smash") { const de = grau(); let t = 0; while (c.anim() === "smash" && t++ < 150) { if (t % 10 === 0) p.getComponent("health").resetToMaxValue(); await esp(1); } say(`== depois da marreta: sangue nele ${de} -> ${grau()} (tem que subir), vida dele ${c.sapo.getComponent("health").currentValue}`); }
  await c.limpa(5); c.volta(); p.setGameMode("Creative"); c.nasce(-20); c.sapo.addTag("froggydude_fome"); d.spawnEntity("minecraft:zombie", { x: -14.5, y: 121, z: 0.5 });
  say(`== caçou um zumbi: ${await c.espera("feed_mob", 300)}`); await esp(30); say(`== comeu: boca ${boca()} (4 a 6 = sangue podre), sangue nele ${grau()} (era 0)`); c.sapo.removeTag("froggydude_fome");
  for (let i = 0; i < 200 && c.anim() !== "idle" && c.anim() !== "walk"; i++) await esp(1);
  d.runCommand("weather rain 6000"); await esp(150); say(`== 7 s na chuva: sangue nele ${grau()} (tem que ser 0)`); d.runCommand("weather clear"); await esp(5); p.setGameMode("Survival"); await c.limpa(5);
}
