// O rastro: ela corre 1 bloco por tick, dá a volta numa parede comprida e para. Ele perde de vista em 3 s, segue o cheiro e acha de novo?
// (em pé, agachada, e pela água, que não deixa cheiro)
const COMO = "TODAS";
export async function CENA(c) {
  const { d, p, esp, say } = c, l = (v) => `${v.x.toFixed(0)},${v.z.toFixed(0)}`, pensa = () => { p.commandPermissionLevel = 2; p.runCommand("froggydude:froggydude pensamento"); };
  for (const como of COMO === "TODAS" ? ["empe", "agachada", "agua"] : [COMO]) {
    await c.limpa(3); c.volta(); d.runCommand("fill 20 121 -32 20 126 24 stone"); d.runCommand("tag @a add froggydude_calmo");
    if (como === "agua") d.runCommand("fill 21 120 -10 40 120 18 water");
    p.teleport({ x: 14.5, y: 121, z: 10.5 }); await esp(30); await esp(40); c.nasce(-38.5, 10.5); c.sapo.setRotation({ x: 0, y: -90 }); let visto = -1;
    for (let t = 0; t < 60; t++) { await esp(1); if (p.hasTag("froggydude_alvo")) { visto = t; break; } }
    const passos = []; for (let z = 11; z <= 27; z++) passos.push([14.5 + (z - 11) * 0.3, z]); for (let x = 20; x <= 30; x++) passos.push([x, 27.5]); for (let z = 27; z >= -20; z--) passos.push([30.5, z]); for (let x = 30; x <= 60; x++) passos.push([x, -20.5]);
    p.isSneaking = como === "agachada"; for (const [x, z] of passos) { p.teleport({ x, y: como === "agua" && z < 18 && x > 21 ? 120.2 : 121, z }); c.cura(); await esp(1); }
    let marca = p.hasTag("froggydude_alvo"), log = [`na chegada: ${marca ? "ainda caçando" : "já perdeu"}, ele em ${l(c.sapo.location)}`];
    for (let t = 1; t < 440; t++) { await esp(1); c.cura(); const m = p.hasTag("froggydude_alvo"); if (m !== marca) { marca = m; log.push(`${t}:${m ? "ACHOU" : "PERDEU"} a ${Math.hypot(c.sapo.location.x - p.location.x, c.sapo.location.z - p.location.z).toFixed(1)}`); } if (t % 30 === 0) log.push(`${t}:${c.anim()} ${l(c.sapo.location)}`); if (t === 60) pensa(); if (c.preso()) { log.push(`${t}: pegou`); break; } }
    p.isSneaking = false; say(`== ${como}: viu no tick ${visto}; ${log.join(" | ")}`);
  }
}
