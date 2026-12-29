// O renascer com a língua: o golpe que mataria vira a cena, nada machuca ele no meio, ele volta com metade da vida e não sobra nada.
export async function CENA(c) {
  c.p.setGameMode("Creative"); await c.novo();
  c.sapo.getComponent("health").setCurrentValue(20); c.sapo.applyDamage(59); await c.esp(2);
  c.say(`== levou o golpe que mataria: vida ${c.vs()} pose ${c.anim()} entidades ${c.restos()}`);
  await c.filma("livre", async (t) => { if (t === 80) { c.sapo.applyDamage(400); await c.esp(1); c.say(`== 400 de dano no meio da cena: vida ${c.vs()}`); } });
  // sobrevivência de novo por perto: ele levanta caçando
  c.sapo.getComponent("health").setCurrentValue(20); c.sapo.applyDamage(59); await c.esp(3);
  c.say(`== outro golpe que mataria no mesmo sapo: ${c.anim().startsWith("revive") ? "renasceu de novo (35%)" : "morreu de verdade"}`);
}
