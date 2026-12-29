// Ela de barco: quais dos 3 jeitos do Java aparecem, e o que sobra do barco.
export async function CENA(c) {
  await c.limpa(); c.d.runCommand("fill -12 113 -8 16 120 8 stone"); c.d.runCommand("fill -10 114 -6 14 120 6 water"); await c.esp(10); const l = [];
  for (let k = 0; k < 9; k++) {
    c.volta(); const b = c.d.spawnEntity("minecraft:boat", { x: 0.5, y: 121, z: 0.5 }); await c.esp(3); b.getComponent("minecraft:rideable").addRider(c.p); await c.esp(2); c.nasce(5.5); c.sapo.teleport({ x: 5.5, y: 119, z: 0.5 });
    let r = "nada"; for (let i = 0; i < 70; i++) { await c.esp(1); const s = c.sapo.getComponent("minecraft:riding")?.entityRidingOn; if (s) r = "ELE sentou no barco"; if (!c.p.getComponent("minecraft:riding")) { const a = c.anim(), v = c.vida(); await c.esp(2); r = `${r === "nada" ? "" : r + " / "}${a} barco ${b.isValid ? "inteiro" : "quebrado"} vida ${v.toFixed(0)}->${c.vida().toFixed(0)}`; break; } }
    l.push(r); await c.limpa(2);
  }
  const n = {}; for (const r of l) n[r] = (n[r] ?? 0) + 1; c.say(`== ${JSON.stringify(n)}`); c.d.runCommand("fill -12 113 -8 16 120 8 stone");
}
