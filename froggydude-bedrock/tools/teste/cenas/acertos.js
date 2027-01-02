// Os acertos da 0.1.12: quem está embaixo solta com um golpe de 5; golpe absurdo derruba ele mole; no fim da fase 2 ele cansa 3 s e segue batendo.
export async function CENA(c) {
  const { p, d, say, esp, f } = c, bate = (q) => c.sapo.applyDamage(q, { cause: "entityAttack", damagingEntity: p });
  say(`== derrubada: ${await c.derrubado()}`); bate(3); await esp(3); const a = c.preso(); await esp(9); bate(6); await esp(3); say(`== golpe de 3: presa ${a}; golpe de 6: presa ${c.preso()}, pose ${c.anim()}`);
  await c.limpa(3); c.volta(); c.nasce(16); await esp(12); bate(260); await esp(4); say(`== golpe de 260: pose ${c.anim()}, vida ${f(c.sapo.getComponent("health").currentValue)}`);
  await c.limpa(3); c.volta(); await esp(5); p.setGameMode("Creative"); c.nasce(-10); c.sapo.addTag("froggydude_fome"); d.spawnEntity("minecraft:pig", { x: -7, y: 121, z: 0.5 }); let com = "", de = "-"; for (let t = 0; t < 420; t++) { const q = c.anim(); if (q !== de) (com += ` ${t}:${q}(${c.sapo.getProperty("froggydude:ritmo").toFixed(2)})`), (de = q); await esp(1); } say(`== comendo um porco:${com}`);
}
