// Quem vem pra cima leva o bote na chegada; quem foge com ele colado leva o bote depois de 8 ticks (nada de mordida); e o passo dele sobe aos poucos.
// (com TROCA="s/^  alcanca(g, a, d) {/&return false;/": sem os outros golpes, só estes dois)
const COMO = "TODAS";
export async function CENA(c) {
  const { d, p, esp, say } = c;
  for (const como of COMO === "TODAS" ? ["vem", "foge"] : [COMO]) {
    const r = [];
    for (let i = 0; i < 4; i++) {
      await c.limpa(3); c.volta(); p.teleport({ x: -30.5, y: 121, z: 10.5 }); d.runCommand("tag @a add froggydude_calmo"); await esp(6);
      c.nasce(como === "vem" ? -14.5 : -35.5, 10.5); c.sapo.setRotation({ x: 0, y: como === "vem" ? 90 : -90 });
      if (como === "vem") { p.isSprinting = true; p.moveToLocation({ x: 0.5, y: 121, z: 10.5 }, { speed: 1 }); } else { await esp(3); p.isSprinting = true; p.moveToLocation({ x: 60.5, y: 121, z: 10.5 }, { speed: 1 }); }
      let t = 0, perto = 0, g = ""; for (; t < 120; t++) { await esp(1); const x = Math.abs(c.sapo.location.x - p.location.x), a = c.anim(); if (x < 3.4) perto++; if (/bite|jump|tongue|sky|smash|pin/.test(a)) { g = `${a} a ${x.toFixed(1)}, ${perto} ticks colado`; break; } }
      p.stopMoving(); p.isSprinting = false; r.push(`${t}:${g || "nada"}`);
    }
    say(`== ${como}: ${r.join(" | ")}`);
  }
}
