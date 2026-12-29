// O renascer nos apertos: teto baixo com escada de lajes do lado, /kill no meio, explosão; e, levantando perto de alguém, ele caça.
export async function CENA(c) {
  c.p.setGameMode("Creative");
  await c.novo(); c.d.runCommand("froggydude:froggydude renascer"); await c.esp(40); c.say(`== no meio: entidades ${c.restos()}`); c.sapo.kill(); await c.esp(3);
  c.say(`== /kill no meio: restos ${c.restos()}, sapos vivos ${c.d.getEntities({ type: "froggydude:froggydude" }).filter((e) => e.getComponent("health").currentValue > 0).length}`);
  await c.novo(); c.d.runCommand("fill -4 124 -4 5 124 5 stone"); c.d.runCommand("fill 2 121 -4 5 121 5 smooth_stone_slab"); await c.esp(3); c.d.runCommand("froggydude:froggydude renascer"); await c.esp(2);
  c.p.setGameMode("Survival"); await c.filma("teto"); await c.esp(2); c.say(`== levantou com alguém por perto: pose ${c.anim()}, velocidade ${Math.hypot(c.sapo.getVelocity().x, c.sapo.getVelocity().z).toFixed(2)}`); await c.esp(12); c.say(`== 0,6 s depois: pose ${c.anim()}`);
  c.p.setGameMode("Creative"); c.d.runCommand("fill -4 121 -4 5 124 5 air");
  await c.novo(); c.d.runCommand("froggydude:froggydude explodir"); await c.esp(3); await c.filma("explosao");
}
