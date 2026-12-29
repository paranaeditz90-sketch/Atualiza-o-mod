// Maçã dourada: os corações amarelos contam antes do golpe final; e a carne que não dá pra alcançar ele tenta uma vez só.
import { ItemStack } from "@minecraft/server";
export async function CENA(c) {
  const { p, d, say, esp } = c, h = p.getComponent("health");
  for (const [v, amp, bate] of [[4, 0, "tem que ser golpe final"], [6, 0, "sobrevive com 2"], [2, 1, "sobrevive com 2"], [6, 0, "2 mordidas: sobrevive, depois golpe final"]]) {
    await c.limpa(3); c.volta(); p.removeEffect("absorption"); await esp(12); p.addEffect("absorption", 2000, { amplifier: amp }); h.setCurrentValue(v); await esp(2); c.nasce(2.6); c.sapo.addTag("froggydude_calmo"); let r = "";
    for (let k = 0; k < (/2 mord/.test(bate) ? 2 : 1); k++) { await esp(12); d.runCommand("froggydude:golpe bite"); await c.espera("bite", 70); await esp(9); r += ` ${h.currentValue.toFixed(1)} ${c.anim()}`; }
    say(`== vida ${v} + ${4 * (amp + 1)} amarelos, mordida de 8 (${bate}):${r}`); await c.limpa(14);
  }
  c.volta(); p.removeEffect("absorption"); p.teleport({ x: 20.5, y: 121, z: 0.5 }); d.runCommand("fill 6 121 -2 8 128 -2 glass"); c.nasce(0.5); c.sapo.addTag("froggydude_calmo"); await c.espera(["run", "crouch_idle"], 60);
  d.runCommand("fill 4 121 3 6 125 5 stone"); const i = d.spawnItem(new ItemStack("beef"), { x: 5.5, y: 130, z: 4.5 }); i.clearVelocity(); i.addTag("froggydude_isca"); d.spawnEntity("minecraft:armor_stand", { x: 5.5, y: 126, z: 4.5 });
  for (let t = 0; t < 420 && i.isValid && i.hasTag("froggydude_isca"); t++) { c.cura(); await esp(1); } say(`== carne em cima da torre: ${i.isValid ? (i.hasTag("froggydude_isca") ? "ainda isca" : "desistiu dela") : "comeu"}, pose ${c.anim()}`); d.runCommand("fill 4 121 -2 8 128 5 air");
}
