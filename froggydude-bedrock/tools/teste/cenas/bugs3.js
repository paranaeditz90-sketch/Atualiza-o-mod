// Caça aos bugs 3: água, longe da simulação, o alvo num buraco/pilar, porta, teia.
export async function CENA(c) {
  const { limpa } = c, dist = () => Math.hypot(c.sapo.location.x - c.p.location.x, c.sapo.location.z - c.p.location.z);
  await limpa();
  const corrida = async (n, x, t = 110) => { c.nasce(x); let m = 99, v0 = c.vida(), bateu = -1; for (let i = 0; i < t; i++) { await c.esp(1); m = Math.min(m, dist()); if (bateu < 0 && c.vida() < v0) bateu = i; if (["smash", "pin_hold", "finisher"].includes(c.anim())) { bateu = i; break; } } c.say(`== ${n}: chegou a ${m.toFixed(1)} blocos, machucou ${bateu < 0 ? "NUNCA" : "em " + bateu + " ticks"}, pose ${c.anim()}`); await limpa(4); c.volta(); await c.esp(3); };
  c.volta(); await c.esp(3); await corrida("0 no plano, 14 blocos", 14.5);
  c.d.runCommand("fill 3 118 -6 11 120 6 water"); c.d.runCommand("fill 3 117 -6 11 117 6 stone"); await c.esp(5); await corrida("1 lago de 9 blocos no meio", 14.5, 160); c.d.runCommand("fill 3 118 -6 11 120 6 stone");
  // porta fechada: sala de pedra em volta dela, com porta de madeira no lado dele
  c.d.runCommand("fill -2 121 -2 3 123 3 stone"); c.d.runCommand("fill -1 121 -1 2 122 2 air"); c.d.runCommand("fill -2 124 -2 3 124 3 stone"); c.d.runCommand('setblock 3 121 0 wooden_door ["minecraft:cardinal_direction"="east","upper_block_bit"=false]'); c.d.runCommand('setblock 3 122 0 wooden_door ["minecraft:cardinal_direction"="east","upper_block_bit"=true]'); await c.esp(5);
  await corrida("2 casa fechada com porta", 10.5, 160); c.d.runCommand("fill -2 121 -2 3 124 3 air");
  // buraco de 1x1 com 3 de fundo
  c.d.runCommand("fill -1 117 -1 1 120 1 stone"); c.d.runCommand("fill 0 118 0 0 120 0 air"); c.p.teleport({ x: 0.5, y: 118, z: 0.5 }); await c.esp(5); await corrida("3 ela num buraco de 3", 10.5, 120); c.d.runCommand("fill 0 118 0 0 120 0 stone");
}
