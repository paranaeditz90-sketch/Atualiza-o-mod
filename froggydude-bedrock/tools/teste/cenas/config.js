// Os comandos de configuração no servidor: com e sem trapaças, por quem não é dono, e as cenas com o gore desligado.
export async function CENA(c) {
  const manda = (x) => { try { return c.p.runCommand(x).successCount; } catch (e) { return "RECUSOU: " + String(e).slice(0, 70); } };
  for (const x of ["froggydude:config", "froggydude:gore off", "froggydude:gore extremo", "froggydude:idioma en", "froggydude:idioma auto", "froggydude:ia max", "froggydude:gore banana", "froggydude:froggydude renascer"]) c.say(`== jogador comum: /${x} -> ${manda(x)}`);
  manda("froggydude:gore desligado"); await c.esp(2);
  c.volta(); await c.esp(12); c.p.getComponent("health").setCurrentValue(3); c.nasce(2.6); await c.esp(2); c.d.runCommand("froggydude:golpe bite");
  await c.espera("finisher", 60); c.say(`== golpe final com o gore desligado: pose ${c.anim()}`); await c.esp(236); c.say(`== no fim: vida ${c.p.getComponent("health").currentValue} pose ${c.anim()}`);
  c.volta(); c.p.setGameMode("Creative"); await c.novo(); c.d.runCommand("froggydude:froggydude renascer"); await c.esp(30); c.say(`== renascendo com o gore desligado: pose ${c.anim()} entidades ${c.restos()} pecas ${c.sapo.getProperty("froggydude:pecas")} gore de quem olha de fora ${c.sapo.getProperty("froggydude:gore")}`);
  manda("froggydude:gore pesado");
}
