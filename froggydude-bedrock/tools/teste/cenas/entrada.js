// A entrada dele: a do mundo novo (só com o pacote "virgem": veja entrada.sh), pelo comando, com teto baixo, de costas pra parede, dentro d'água.
export async function CENA(c) {
  const { p, d, say, esp } = c;
  const passo = async (nome) => {
    let t = 0, preso = 0, de = c.anim(), troca = "";
    for (; t < 140; t++) {
      const a = c.anim();
      if (a !== de) (troca += ` ${t}:${a}`), (de = a);
      if (c.preso()) preso++;
      if (preso && !c.preso()) break;
      await esp(1);
    }
    const l = c.sapo.location, q = p.location, v = p.getViewDirection();
    say(`== ${nome}: presa ${preso} ticks (83 ou 84), poses${troca}, a ${Math.hypot(l.x - q.x, l.z - q.z).toFixed(1)} blocos, camera livre de novo ${!c.preso()}`);
  };
  const onde = async (nome) => { let t = 0; while (c.anim() !== "intro" && t++ < 60) await esp(1); const l = c.sapo.location, q = p.location, v = p.getViewDirection(), n = Math.hypot(l.x - q.x, l.z - q.z); say(`== ${nome}: surgiu a ${n.toFixed(2)} blocos, ${((Math.acos(((l.x - q.x) * v.x + (l.z - q.z) * v.z) / n / Math.hypot(v.x, v.z)) * 180) / Math.PI).toFixed(0)} graus do meio da vista, altura ${(l.y - q.y).toFixed(1)}, esperou ${t} ticks`); };
  c.nasce(20); await onde("primeira"); await passo("primeira"); await esp(5); say(`== depois: ${c.anim()}`);
  c.nasce(20); await esp(30); say(`== a segunda vez nasce e ${c.anim() === "intro" ? "REPETIU" : "nao repete"} (${c.anim()})`);
  c.volta(); c.nasce(12); await esp(2); p.commandPermissionLevel = 2; p.runCommand("froggydude:froggydude entrada"); await onde("pelo comando"); await passo("pelo comando");
  // de cara numa parede a 2 blocos: não cabe na frente
  c.volta(); c.nasce(12); await esp(2); p.setRotation({ x: 0, y: -90 }); d.runCommand("fill 2 121 -30 2 128 30 stone"); await esp(3); p.runCommand("froggydude:froggydude entrada"); await onde("de cara na parede"); await passo("de cara na parede"); d.runCommand("fill 2 121 -30 2 128 30 air");
  // teto a 3 blocos: numa caverna ele surge no chão dela, não em cima
  c.volta(); d.runCommand("fill -10 124 -10 10 124 10 stone"); c.nasce(12); await esp(3); p.runCommand("froggydude:froggydude entrada"); await onde("teto baixo"); await passo("teto baixo"); d.runCommand("fill -10 124 -10 10 124 10 air");
  // ele some no meio: ninguém fica travado
  c.volta(); c.nasce(12); await esp(2); p.runCommand("froggydude:froggydude entrada"); await c.espera("intro"); await esp(20); c.sapo.remove(); await esp(12); say(`== sumiu no meio: travada ${c.preso()}`);
  // morre no meio
  c.volta(); c.nasce(12); await esp(2); p.runCommand("froggydude:froggydude entrada"); await c.espera("intro"); await esp(20); p.kill(); await esp(12); say(`== ela morreu no meio: travada ${c.preso()}, ele ${c.anim()}`); c.volta(); await esp(5);
  // ele apanha pra morrer no meio: se despedaça e solta
  c.volta(); c.nasce(12); await esp(2); p.runCommand("froggydude:froggydude entrada"); await c.espera("intro"); await esp(20); p.runCommand("froggydude:froggydude renascer"); await esp(5); say(`== se despedacou no meio: travada ${c.preso()}, ele ${c.anim()}`);
  await c.limpa(5); // um que ficasse salvo faria a entrada dele antes da próxima vez que isto rodar
}
