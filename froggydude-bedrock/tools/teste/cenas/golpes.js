// Cada golpe uma vez, de uma distância em que ele vale.
export async function CENA(c) {
  for (const [g, x, n] of [["bite", 2.6, 40], ["jump_pin", 6, 90], ["high_jump", 8, 150], ["tongue_whip", 6, 45], ["tongue_grab", 7, 45], ["tongue_capture", 8.5, 110], ["sky_drop", 14, 130]]) {
    c.volta(); await c.esp(12); c.say("== " + g); c.nasce(x); await c.esp(2); c.d.runCommand("froggydude:golpe " + g); await c.esp(n);
  }
}
