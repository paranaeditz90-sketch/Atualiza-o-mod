// O "I see you" do nível Real, por dentro: distância e pose a cada 10 ticks, com ela de costas; depois ela vira no meio.
export async function CENA(c) {
  c.p.commandPermissionLevel = 2; c.p.runCommand("froggydude:ia real");
  for (const vira of [false, true]) {
    await c.limpa(3); c.volta(); c.p.teleport({ x: 0.5, y: 121, z: 0.5 }, { rotation: { x: 0, y: 90 } }); await c.esp(3); c.nasce(20); const l = [];
    for (let t = 0; t < 260; t++) { await c.esp(1); if (vira && t === 110) c.p.teleport(c.p.location, { rotation: { x: 0, y: -90 } }); if (t % 10 === 0) l.push(`${t}:${c.anim()} ${(c.sapo.location.x - c.p.location.x).toFixed(1)}`); if (c.preso()) { l.push(`${t}: PEGOU (${c.anim()})`); break; } }
    c.say(`== ${vira ? "ela vira no tick 110" : "de costas"}: ${l.join(" | ")}`);
  }
}
