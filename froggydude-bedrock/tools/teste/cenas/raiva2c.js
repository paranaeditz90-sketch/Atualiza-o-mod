// Apanhar enche a raiva até a raiva 2 (com TROCA='s/PRIMEIRA = 2400/PRIMEIRA = 100/')
export async function CENA(c) {
  const { p, say, esp } = c; let t;
  await c.limpa(3); c.volta(); p.setGameMode("Creative"); c.nasce(14); await esp(5); for (let i = 0; i < 12; i++) { c.sapo.applyDamage(40, { cause: "entityAttack", damagingEntity: p }); await esp(11); c.sapo.getComponent("health").resetToMaxValue(); } p.setGameMode("Survival"); p.teleport({ x: -14.5, y: 121, z: 0.5 }); t = 0; for (; t < 300 && c.anim() !== "rage2"; t++) { c.cura(); await esp(1); }
  say(`== 12 pancadas de 40: raiva 2 ${c.anim() === "rage2"} depois de ${t} ticks`);
}
