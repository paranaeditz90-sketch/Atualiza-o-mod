// O jogador vai pra 400 blocos: ele congela? (sem a área acordada, no Bedrock ele descarrega e some do mapa)
export async function CENA(c) {
  await c.limpa(); c.d.runCommand("tickingarea remove_all"); c.p.setGameMode("Creative"); c.nasce(10.5); const id = c.sapo.id; await c.esp(40);
  c.p.teleport({ x: 400.5, y: 200, z: 0.5 }); await c.esp(10); c.d.runCommand("setblock 400 199 0 stone"); c.p.teleport({ x: 400.5, y: 200, z: 0.5 });
  let andou = 0, sumiu = -1, antes = null; for (let i = 0; i < 400; i++) { await c.esp(1); try { const l = c.sapo.location; if (antes) andou += Math.hypot(l.x - antes.x, l.z - antes.z); antes = l; } catch { sumiu = i; break; } }
  c.say(`== jogador a ${Math.round(c.p.location.x)}: em 20 s ele ${sumiu < 0 ? "continuou vivo no mapa e andou " + andou.toFixed(1) + " blocos" : "SUMIU em " + sumiu + " ticks"}`);
}
