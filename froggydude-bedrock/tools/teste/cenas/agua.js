// Nadar (a pose, a velocidade, sair da água), ela de barco (os 3 planos), e a barriga cheia depois de devorar.
export async function CENA(c) {
  await c.limpa(); const y = 121;
  c.d.runCommand("fill -30 113 -8 30 120 8 stone"); c.d.runCommand("fill -28 114 -6 28 120 6 water"); await c.esp(15);
  c.p.getComponent("health").resetToMaxValue(); c.p.teleport({ x: 0.5, y: 116, z: 0.5 }); c.nasce(20.5); c.sapo.teleport({ x: 20.5, y: 119, z: 0.5 }); let poses = {}, vmax = 0, m = 99, em = -1;
  for (let i = 0; i < 130; i++) { await c.esp(1); const l = c.sapo.location, q = c.p.location, v = c.sapo.getVelocity(); poses[c.anim()] = (poses[c.anim()] ?? 0) + 1; vmax = Math.max(vmax, Math.hypot(v.x, v.z)); m = Math.min(m, Math.hypot(l.x - q.x, l.y - q.y, l.z - q.z)); if (c.vida() < 19 && em < 0) { em = i; break; } }
  c.say(`== nadando: poses ${JSON.stringify(poses)} velocidade ${vmax.toFixed(2)} chegou a ${m.toFixed(1)} mordeu em ${em} ticks`); await c.limpa(3);
  const planos = {};
  for (let k = 0; k < 6; k++) { c.volta(); const b = c.d.spawnEntity("minecraft:boat", { x: 0.5, y: 121, z: 0.5 }); await c.esp(4); b.getComponent("minecraft:rideable").addRider(c.p); await c.esp(3); c.nasce(7.5); c.sapo.teleport({ x: 7.5, y: 119, z: 0.5 }); let r = "nada"; for (let i = 0; i < 90; i++) { await c.esp(1); if (!c.p.getComponent("minecraft:riding")) { r = c.anim() === "tongue_grab" ? "língua" : b.isValid ? "tirou" : "sem barco"; break; } } planos[r] = (planos[r] ?? 0) + 1; await c.limpa(3); }
  c.say(`== ela de barco, 6 vezes: ${JSON.stringify(planos)}`);
  c.d.runCommand("fill -30 113 -8 30 120 8 stone");
}
