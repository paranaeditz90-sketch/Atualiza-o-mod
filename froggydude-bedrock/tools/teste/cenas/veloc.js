// A velocidade dele a cada tick, correndo atrás de quem foge de lado (pra ajeitar o corta-caminho)
export async function CENA(c) {
  c.p.commandPermissionLevel = 2;
  for (const n of ["min", "alto", "max"]) {
    c.p.runCommand("froggydude:ia " + n); await c.limpa(3); c.volta(); c.p.teleport({ x: 16, y: 121, z: -26 }); await c.esp(4); c.nasce(0.5, -26); await c.esp(2);
    c.p.isSprinting = true; c.p.move(0, 1, 1); const l = []; let a = null, b = null;
    for (let i = 0; i < 60; i++) { c.d.runCommand("froggydude:golpe bite"); await c.esp(1); const s = c.sapo.location, p = c.p.location; if (a) l.push(`${Math.hypot(s.x - a.x, s.z - a.z).toFixed(2)}${i > 38 ? c.anim().slice(0, 3) + Math.hypot(s.x - p.x, s.z - p.z).toFixed(1) + (c.sapo.isOnGround ? "" : "^") : ""}`); a = { ...s }; b = { ...p }; }
    c.p.stopMoving(); c.say(`== ${n} dele/dela: ${l.join(" ")}`);
  }
}
