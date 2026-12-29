// O limite certo: a mordida de 8 só vira golpe final em quem tem 8 ou menos; e ele só renasce quando o golpe tira tudo que resta.
export async function CENA(c) {
  const hp = () => c.p.getComponent("health").currentValue, vs = () => c.sapo.getComponent("health").currentValue, r = [];
  for (const v of [16, 12, 9, 8]) { await c.limpa(2); c.volta(); await c.esp(12); c.p.getComponent("health").setCurrentValue(v); c.nasce(2.6); await c.esp(2); c.d.runCommand("froggydude:golpe bite"); await c.espera("bite", 60); await c.esp(9); r.push(`com ${v}: ${c.anim() === "finisher" ? "golpe final" : "sobrou " + hp()}`); }
  c.say(`== mordida de 8 em ${r.join(" | ")}`); const s = [];
  c.p.teleport({ x: -50, y: 121, z: 20 });
  for (const v of [70, 38, 36]) { await c.limpa(2); c.p.setGameMode("Creative"); c.nasce(20.5); await c.esp(5); c.sapo.getComponent("health").setCurrentValue(v); c.sapo.applyDamage(40, { cause: "entityAttack", damagingEntity: c.p }); await c.esp(3); s.push(`com ${v}: ${c.anim().startsWith("revive") ? "renasce" : "sobrou " + vs().toFixed(1)}`); }
  c.say(`== golpe de 40 (entra 36,8) nele ${s.join(" | ")}`);
}
