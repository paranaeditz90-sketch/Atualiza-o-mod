// A caçada que não acaba: ela foge pra 200 blocos, pro Nether, e fica num lugar onde ele não chega. Ele reaparece escondido?
// (com TROCA='s/DEMORA = 1200, SORTEIO = 2400/DEMORA = 100, SORTEIO = 20/; s/MUDA = 500, FOGE = 400/MUDA = 60, FOGE = 60/')
import { world } from "@minecraft/server";
const COMO = "TODAS";
export async function CENA(c) {
  const { d, p, esp, say } = c, n = world.getDimension("nether"), acha = (x) => x.getEntities({ type: "froggydude:froggydude" })[0];
  for (const como of COMO === "TODAS" ? ["longe", "nether", "ilha"] : [COMO]) {
    await c.limpa(3); c.volta(); p.teleport({ x: 20.5, y: 121, z: 0.5 }); c.nasce(0.5); c.sapo.setRotation({ x: 0, y: -90 }); c.sapo.getComponent("health").setCurrentValue(321); d.runCommand("tag @a add froggydude_calmo");
    for (let t = 0; t < 60 && !p.hasTag("froggydude_alvo"); t++) await esp(1);
    await esp(21); const viu = p.hasTag("froggydude_alvo"); let dim = d, alvo;
    if (como === "longe") { d.runCommand("tickingarea add 250 0 -60 350 0 60 fuga true"); await esp(40); alvo = { x: 300.5, y: 200, z: 0.5 }; for (let x = 250; x < 350; x += 32) d.runCommand(`fill ${x} 199 -60 ${x + 31} 199 60 stone`); }
    if (como === "nether") { dim = n; n.runCommand("tickingarea add -60 0 -60 60 0 60 inferno true"); await esp(40); alvo = { x: 0.5, y: 101, z: 0.5 }; for (let x = -60; x < 60; x += 30) { n.runCommand(`fill ${x} 101 -60 ${x + 29} 104 60 air`); n.runCommand(`fill ${x} 100 -60 ${x + 29} 100 60 netherrack`); } }
    if (como === "ilha") { d.runCommand("fill 24 121 -32 24 135 31 bedrock"); d.runCommand("fill 24 121 -3 32 135 -3 bedrock"); d.runCommand("fill 24 121 3 32 135 3 bedrock"); d.runCommand("fill 32 121 -3 32 135 3 bedrock"); d.runCommand("fill 25 125 -2 31 125 2 bedrock"); alvo = { x: 28.5, y: 126, z: 0.5 }; }
    p.teleport(alvo, { dimension: dim, rotation: { x: 0, y: 0 } }); const log = []; let antes = "";
    for (let t = 1; t < 360; t++) {
      await esp(1); c.cura(); const s = acha(dim) ?? acha(d), q = p.location, a = !s ? "nenhum" : `${s.dimension.id.slice(10)} ${Math.round(Math.hypot(s.location.x - q.x, s.location.z - q.z) / 4) * 4}`;
      if (t % 30 === 0 || (s && s.dimension.id !== antes)) log.push(`${t}:${a}${s ? ` y ${s.location.y.toFixed(0)} vida ${s.getComponent("health").currentValue.toFixed(0)}${p.hasTag("froggydude_alvo") ? " CAÇANDO" : ""}` : ""}`); antes = s?.dimension.id ?? antes; if (c.preso()) { log.push(`${t}: pegou`); break; }
    }
    say(`== ${como}: viu ${viu}; ${log.join(" | ")}`); for (const x of [d, n]) for (const e of x.getEntities({ type: "froggydude:froggydude" })) e.remove(); p.teleport({ x: 0.5, y: 121, z: 0.5 }, { dimension: d });
  }
}
