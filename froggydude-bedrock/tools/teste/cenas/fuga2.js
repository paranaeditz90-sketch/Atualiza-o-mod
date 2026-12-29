// V10: a adrenalina (velocidade, cansaço, descanso) e o irritado do nada (comando e sorteio).
export async function CENA(c) {
  const { p, d, say, esp } = c, h = p.getComponent("health"), ef = () => p.getEffects().map((e) => `${e.typeId.replace("minecraft:", "")} ${e.amplifier}`).join(",") || "nenhum"; p.commandPermissionLevel = 2;
  await c.limpa(3); c.volta(); await esp(5); h.setCurrentValue(6); c.nasce(30); c.sapo.addTag("froggydude_calmo"); await esp(6); say(`== 6 de vida, ele a 30: ${ef()}`);
  let t = 0; for (; t < 200 && !p.getEffect("speed"); t++) { h.setCurrentValue(6); await esp(1); } const l = c.sapo.location; say(`== disparou com ele a ${Math.hypot(l.x - p.location.x, l.z - p.location.z).toFixed(1)} blocos (${c.anim()}, ${(l.y - 121).toFixed(1)} do chão): ${ef()}`); c.sapo.remove();
  let v = 0; for (; v < 120 && p.getEffect("speed"); v++) await esp(1); await esp(6); say(`== durou ${v} ticks, depois: ${ef()}`); await esp(70); say(`== e depois: ${ef()}`);
  c.nasce(6); c.sapo.addTag("froggydude_calmo"); for (let k = 0; k < 30; k++) { h.setCurrentValue(6); await esp(1); } say(`== de novo antes de 90 s: ${ef()} (tem que ser nenhum)`);
  // irritado pelo comando: 48 ticks de ribbit sem atacar, depois a contorção com a vida cheia
  await c.limpa(4); c.volta(); p.teleport({ x: 20.5, y: 121, z: 0.5 }); c.nasce(0.5); c.sapo.addTag("froggydude_calmo"); await c.espera(["run", "crouch_idle"], 60); p.runCommand("froggydude:froggydude irritar"); let de = "-", troca = ""; for (t = 0; t < 330; t++) { const a = c.anim(); c.cura(); if (a !== de) (troca += ` ${t}:${a}`), (de = a); if (a === "run_frenzy") break; await esp(1); }
  say(`== irritar: vida dele ${c.sapo.getComponent("health").currentValue}, ${troca}`);
}
