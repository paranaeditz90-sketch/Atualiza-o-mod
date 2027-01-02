// Viu, ela sumiu no ar sem deixar cheiro: ele vai pra onde ela ia, olha em volta, espalha a busca e uma hora desiste.
// (com TROCA='s/CHEIRA = 24, CHEIRA_PERDIDA = 40/CHEIRA = 0, CHEIRA_PERDIDA = 0/; s/LEMBRA = 40, DESISTE = 900/LEMBRA = 40, DESISTE = 400/; s/^    if (t % 40 === 0) this.cheiraSangue();/&if(t%40===0)console.warn("[T] == pensa "+this.descreve());/')
export async function CENA(c) {
  const { d, p, esp, say } = c; await c.limpa(3); c.volta(); d.runCommand("tag @a add froggydude_calmo"); d.runCommand("fill 12 121 -12 12 126 31 stone");
  p.teleport({ x: 8.5, y: 121, z: -25.5 }); await esp(5); c.nasce(-25.5, -25.5); c.sapo.setRotation({ x: 0, y: -90 }); for (let t = 0; t < 40 && !p.hasTag("froggydude_alvo"); t++) await esp(1);
  for (let i = 0; i < 12; i++) { p.teleport({ x: 8.5, y: 121, z: -25.5 + i * 0.5 }); await esp(1); } p.teleport({ x: 60.5, y: 121, z: 28.5 }); d.runCommand("fill 58 121 26 63 125 31 stone hollow");
  const l = []; let antes, andou = 0; for (let t = 0; t < 700; t++) { await esp(1); const q = c.sapo.location; if (antes) andou += Math.hypot(q.x - antes.x, q.z - antes.z); antes = { ...q }; if (t % 40 === 0) l.push(`${t}:${c.anim()} ${q.x.toFixed(0)},${q.z.toFixed(0)}${p.hasTag("froggydude_alvo") ? "*" : ""}`); }
  say(`== andou ${andou.toFixed(0)}: ${l.join(" | ")}`); say(`== guias que sobraram: ${d.getEntities({ type: "froggydude:isca" }).length}`);
}
