// V10: o sorteio do irritado (25% ao partir pra cima de alguém).
export async function CENA(c) {
  const { p, say, esp } = c; let t = 0;
  // o sorteio: quantas vezes de 24 ele se irrita na primeira investida
  let sim = 0, n = 30; for (let k = 0; k < n; k++) { await c.limpa(1); c.volta(); p.teleport({ x: 8.5, y: 121, z: 0.5 }); c.nasce(0.5); let a; for (t = 0; t < 110; t++) { a = c.anim(); if (a === "contort" || /bite|jump|tongue|smash|pin|sky/.test(a)) break; await esp(1); } if (a === "contort") sim++; } say(`== sorteio: irritou ${sim} de ${n} (esperado uns 7)`);
}
