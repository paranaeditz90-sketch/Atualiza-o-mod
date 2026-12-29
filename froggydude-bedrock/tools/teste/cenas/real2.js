// Transformado: no Alto usa os golpes de sempre; no Real só corre e morde.
export async function CENA(c) {
  c.p.commandPermissionLevel = 2;
  for (const n of ["real"]) { c.p.runCommand("froggydude:ia " + n); await c.limpa(3); c.volta(); c.nasce(9); await c.esp(2); c.d.runCommand("froggydude:froggydude fase2"); const usou = {}; let de = "";
    for (let i = 0; i < 460; i++) { await c.esp(1); c.cura(); const a = c.anim(); if (a !== de && !/run|walk|idle|crouch/.test(a)) usou[a] = (usou[a] ?? 0) + 1; de = a; if (i % 60 === 59 && !c.preso()) c.p.teleport({ x: c.p.location.x > 0 ? -7 : 9, y: 121, z: 0.5 }); }
    c.say(`== ${n}: na fase 2 usou ${JSON.stringify(usou)}`); }
}
