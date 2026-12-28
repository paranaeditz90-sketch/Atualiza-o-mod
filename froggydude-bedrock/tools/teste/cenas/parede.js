export async function CENA(c) {
  const p = c.p, d = c.d;
  c.volta();
  c.say("== parede de 6"); d.runCommand("fill 6 121 -32 6 126 31 stone"); p.teleport({ x: 0.5, y: 121, z: 0.5 }); c.nasce(12); await c.esp(70); c.cura(); d.runCommand("fill 6 121 -32 6 126 31 air");
  c.say("== torre de 12: jogador em cima"); c.volta(); d.runCommand("fill 0 121 0 1 132 1 stone"); p.teleport({ x: 1, y: 133, z: 1 }); c.nasce(14); await c.esp(160); c.cura(); d.runCommand("fill 0 121 0 1 132 1 air");
  c.say("== a toa"); p.setGameMode("Creative"); c.volta(); c.nasce(20); await c.esp(160);
}
