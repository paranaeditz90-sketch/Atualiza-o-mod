// O jeito Real: chega por trás de mansinho (o "I see you"), sabe onde ela está atrás da parede, não cai do céu e transformado só morde.
export async function CENA(c) {
  c.p.commandPermissionLevel = 2; const nivel = (n) => c.p.runCommand("froggydude:ia " + n);
  for (const n of ["alto", "real"]) { nivel(n); await c.limpa(3); c.volta(); c.p.teleport({ x: 0.5, y: 121, z: 0.5 }, { rotation: { x: 0, y: 90 } }); await c.esp(3); c.nasce(20); let t = 0, lento = 0, ant = null; for (; t < 230; t++) { await c.esp(1); const l = c.sapo.location, v = ant ? Math.hypot(l.x - ant.x, l.z - ant.z) : 0; ant = { ...l }; if (v < 0.2 && t > 20) lento++; if (l.x < 3) break; }
    c.say(`== ${n}: por trás dela a 20 blocos, chegou em ${t} ticks, ${lento} deles devagar`); }
  for (const n of ["alto", "real"]) { // de costas, 24 blocos, uma parede no meio
    nivel(n); await c.limpa(3); c.volta(); c.d.runCommand("fill 12 121 -20 12 126 20 stone"); c.p.teleport({ x: 0.5, y: 121, z: 0.5 }); await c.esp(3); c.nasce(26); await c.esp(60);
    c.say(`== ${n}: com uma parede no meio, 3 s depois: pose ${c.anim()}, x ${c.sapo.location.x.toFixed(1)}`); c.d.runCommand("fill 12 121 -20 12 126 20 air"); }
  for (const n of ["alto", "real"]) { nivel(n); await c.limpa(3); c.volta(); c.nasce(9); await c.esp(2); c.d.runCommand("froggydude:froggydude fase2"); const usou = {}; let de = "";
    for (let i = 0; i < 420; i++) { await c.esp(1); c.cura(); if (c.p.hasTag("froggydude_preso")) usou.preso = 1; const a = c.anim(); if (a !== de && !/run|walk|idle|crouch/.test(a)) usou[a] = (usou[a] ?? 0) + 1; de = a; }
    c.say(`== ${n}: na fase 2 usou ${JSON.stringify(usou)}`); }
  nivel("alto");
}
