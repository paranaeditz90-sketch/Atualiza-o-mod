// "Tem céu aberto?" de dia, de noite, na chuva, embaixo de folha, de teto, e no Nether: tem que dar a mesma resposta em qualquer hora.
import { world } from "@minecraft/server";
import { ceu } from "./util.js";
export async function CENA(c) {
  const { p, d, say, esp } = c, em = { aberto: { x: 5.5, y: 121, z: 5.5 }, folha: { x: 10.5, y: 121, z: 5.5 }, teto: { x: 15.5, y: 121, z: 5.5 } }, topo = d.heightRange.max - 1;
  c.p.setGameMode("Creative"); d.runCommand("fill 6 125 1 14 125 9 oak_leaves"); d.runCommand("fill 15 125 1 24 125 10 stone"); await esp(20);
  for (const [nome, l] of [["dia", "time set noon"], ["fim da tarde", "time set 12500"], ["meia-noite", "time set midnight"], ["noite de chuva", "weather rain 6000"], ["dia de chuva", "time set noon"]]) {
    d.runCommand(l); await esp(/chuva/.test(nome) ? 110 : 25);
    const le = (q) => d.getSkyLightLevel({ x: Math.floor(q.x), y: Math.floor(q.y) + 1, z: Math.floor(q.z) });
    say(`== ${nome}: ${Object.entries(em).map(([n, q]) => `${n} luz ${le(q)} ceu ${ceu(d, q)}`).join(" | ")} | no alto ${d.getSkyLightLevel({ x: 5, y: topo, z: 5 })} (tem que ser true, false, false)`);
  }
  d.runCommand("weather clear"); d.runCommand("time set day"); d.runCommand("fill 6 125 1 24 125 10 air");
  const n = world.getDimension("nether"); try { n.runCommand("tickingarea add 0 0 0 1 0 1 inferno true"); await esp(60); say(`== nether: ceu ${ceu(n, { x: 1, y: 60, z: 1 })} (tem que ser false)`); n.runCommand("tickingarea remove inferno"); } catch (e) { say("nether " + e); }
}
