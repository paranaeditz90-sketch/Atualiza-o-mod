// A raiva 2: perto, ele pula reto e arranca o braço; longe, corre atrás disparado; e a raiva cheia dispara ela sozinha.
export async function CENA(c) {
  const { p, d, say, esp, f } = c, cmd = (x) => { p.commandPermissionLevel = 2; p.runCommand("froggydude:" + x); p.commandPermissionLevel = 0; }, dele = () => Math.hypot(c.sapo.location.x - p.location.x, c.sapo.location.z - p.location.z);
  const foto = async (n, para) => { let de = "-", r = ""; for (let t = 0; t < n; t++) { const a = c.anim(); if (a !== de) (r += ` ${t}:${a}(${f(dele())})`), (de = a); if (para?.(t, a)) break; await esp(1); } return r; };
  c.volta(); await esp(5); c.nasce(7); await esp(3); cmd("froggydude raiva2"); await esp(3); const v = c.sapo.getComponent("health").currentValue; c.sapo.applyDamage(30, { cause: "entityAttack", damagingEntity: p }); say(`== travado não apanha: ${v} -> ${c.sapo.getComponent("health").currentValue}`);
  say(`== perto:${await foto(400, (t, a) => a === "arm_eat")} | vida dela ${f(c.vida())}`);
  await c.limpa(3); c.volta(); await esp(5); c.nasce(7); await esp(3); cmd("froggydude raiva2"); await esp(10); p.teleport({ x: 30.5, y: 121, z: 0.5 });
  say(`== longe:${await foto(420, (t, a) => /pin_hold|smash|arm_rip|tongue_capture/.test(a))} | vida dela ${f(c.vida())}`);
  cmd("vontade raiva 100"); cmd("froggydude vontades");
}
