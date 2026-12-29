// O fim da fase 2 é o bote na cabeça; e, na água, sem alvo ou longe demais, ele só cansa.
export async function CENA(c) {
  const { p, d, say, esp } = c; p.commandPermissionLevel = 2; c.nasce(14); await esp(3); p.runCommand("froggydude:froggydude fase2"); say(`== mudou: ${await c.espera("run_frenzy", 260)}`);
  let t = 0, de = "-", troca = ""; for (; t < 760; t++) { const a = c.anim(); c.cura(); if (a !== de) (troca += ` ${t}:${a}`), (de = a); if (a === "head_grab") break; if (t % 40 === 0 && t < 540) p.teleport({ x: t % 80 ? 30.5 : -30.5, y: 121, z: 0.5 }); await esp(1); }
  say(`== ${t} ticks depois: ${c.anim()} (tem que ser head_grab, pouco depois de 600), presa ${c.preso()}`); say(`== poses: ${troca.slice(-400)}`); await c.limpa(5);
}
