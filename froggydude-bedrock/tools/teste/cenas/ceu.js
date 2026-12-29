// Só o pulo do céu, até o fim da marreta e do comer vivo.
export async function CENA(c) {
  for (const [g, x, n] of [["sky_drop", 19, 330]]) {
    c.volta(); await c.esp(12); c.say("== " + g); c.nasce(x); await c.esp(2); c.d.runCommand("froggydude:golpe " + g); await c.esp(n);
  }
}
