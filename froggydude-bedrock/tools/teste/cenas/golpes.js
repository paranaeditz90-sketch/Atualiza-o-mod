// Cada golpe uma vez, de longe o bastante pra ele já vir correndo quando chega na distância do golpe.
export async function CENA(c) {
  for (const [g, x, n] of [["bite", 2.6, 40], ["jump_pin", 12, 110], ["high_jump", 14, 170], ["tongue_whip", 13, 65], ["tongue_grab", 13, 65], ["tongue_capture", 15, 130], ["sky_drop", 18, 130]]) {
    c.volta(); await c.esp(12); c.say("== " + g); c.nasce(x); await c.esp(2); c.d.runCommand("froggydude:golpe " + g); await c.esp(n);
  }
}
