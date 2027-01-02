// A raiva do céu nos apertos: embaixo de teto não sobe; quem ela persegue vira criativo no meio (desce e larga); totem na mão salva; correndo
// em linha reta ela acerta adiantando; e o que ele faz depois de matar.
import { ItemStack } from "@minecraft/server";
export async function CENA(c) {
  const { p, d, say, esp, f } = c, cmd = (x) => { p.commandPermissionLevel = 2; p.runCommand("froggydude:froggydude " + x); p.commandPermissionLevel = 0; }, pose = (n) => c.espera(n, 400);
  const novo = async (x = 8) => { await c.limpa(3); p.setGameMode("Survival"); c.volta(); await esp(5); c.nasce(x); await esp(5); };
  await novo(); d.runCommand("fill 4 126 -4 12 126 4 stone"); await esp(3); cmd("ceu"); await esp(5); say(`== embaixo de teto: pose ${c.anim()} (não pode ser sky_tip)`); d.runCommand("fill 4 126 -4 12 126 4 air");
  await novo(); cmd("ceu"); await esp(180); const y0 = c.sapo.location.y; p.setGameMode("Creative"); let t = 0; for (; t < 200 && c.sapo.location.y > 121.1; t++) await esp(1); await esp(10);
  say(`== virou criativo com ele a ${f(y0 - 121)} de altura: no chão em ${t} ticks, y ${f(c.sapo.location.y)}, pose ${c.anim()}`);
  await novo(); p.setItem(new ItemStack("minecraft:totem_of_undying", 1), 0, true); cmd("ceu"); await pose("run_frenzy"); await esp(30); say(`== com totem: vida ${f(c.vida())}, pose ${c.anim()}`); p.getComponent("inventory").container.setItem(0);
}
