// A raiva 2 sozinha: a raiva cheia dispara ela (com TROCA='s/PRIMEIRA = 2400/PRIMEIRA = 100/').
export async function CENA(c) {
  const { p, say, esp } = c, cmd = (x) => { p.commandPermissionLevel = 2; p.runCommand("froggydude:" + x); p.commandPermissionLevel = 0; };
  c.volta(); await esp(5); c.nasce(14); await esp(40); cmd("vontade raiva 100"); let t = 0; for (; t < 400 && c.anim() !== "rage2"; t++) { c.cura(); await esp(1); }
  say(`== com a raiva cheia: pose ${c.anim()} depois de ${t} ticks`); await c.espera(["jump_pin", "run_frenzy"], 320); say(`== acabou em ${c.anim()}`);
}
