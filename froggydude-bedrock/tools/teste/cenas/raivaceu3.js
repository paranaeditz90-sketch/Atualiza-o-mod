// (com TROCA='s/this.renasceu = .*;/this.renasceu = true;/': todo sapo já renasceu uma vez)
// Morrendo de verdade: 1ª morte sempre renasce; depois 35% renasce, e do resto 30% sobe pro céu. E ele morre mesmo se cai tonto e matam ele.
export async function CENA(c) {
  const { p, d, say, esp } = c, mata = () => c.sapo.applyDamage(60, { cause: "entityAttack", damagingEntity: p }), r = { renasce: 0, ceu: 0, morre: 0 };
  for (let i = 0; i < 60; i++) {
    for (const e of d.getEntities({ excludeTypes: ["minecraft:player"] })) e.remove();
    c.volta(); p.setGameMode("Survival"); c.nasce(10); await esp(1);
    c.sapo.getComponent("health").setCurrentValue(5); mata(); await esp(4);
    let a = "-"; try { a = c.sapo.isValid && c.sapo.getComponent("health").currentValue > 0 ? c.anim() : "morto"; } catch { a = "morto"; }
    r[a.startsWith("revive") ? "renasce" : a.startsWith("sky") ? "ceu" : "morre"]++;
  }
  say(`== 60 mortes de quem já renasceu uma vez: ${JSON.stringify(r)} (esperado perto de 21, 12 e 27)`);
}
