// O golpe final: o golpe que mataria vira a cena, nada mais machuca a vítima, ela morre só no fim e ninguém fica preso.
import { InputPermissionCategory as Tecla } from "@minecraft/server";
export async function CENA(c) {
  const vida = () => c.p.getComponent("health").currentValue, teclas = () => ["Movement", "Camera", "Jump"].map((k) => c.p.inputPermissions.isPermissionCategoryEnabled(Tecla[k])).join();
  c.d.runCommand("gamerule doimmediaterespawn false");
  for (let i = 0; i < 40; i++) { for (const e of c.d.getEntities({ type: "froggydude:froggydude" })) e.remove(); await c.esp(1); } // o sapo salvo da outra rodada
  c.volta(); await c.esp(12); c.say("== golpe que mataria"); c.p.getComponent("health").setCurrentValue(3); c.nasce(2.6); await c.esp(2); c.d.runCommand("froggydude:golpe bite");
  for (let i = 0; i < 60 && c.anim() !== "finisher"; i++) await c.esp(1);
  c.say(`== cena: ${c.anim()} vida ${vida()} teclas ${teclas()} preso ${c.p.hasTag("froggydude_preso")}`);
  await c.esp(100); c.p.applyDamage(50); c.d.runCommand("effect @a instant_damage 1 5 true"); await c.esp(2);
  c.say(`== no meio, depois de 50 de dano de fora: vida ${vida()} sapo ${JSON.stringify(c.sapo.location)} dela ${JSON.stringify(c.p.location)}`);
  await c.esp(125); c.say(`== perto do fim: vida ${vida()} pose ${c.anim()}`);
  await c.esp(20); c.say(`== depois: vida ${vida()} pose ${c.anim()} teclas ${teclas()} preso ${c.p.hasTag("froggydude_preso")}`);
  // renasceu: fica vivo (a marca da cena não pode ir junto); e quem volta com a marca de fuga morre
  for (const e of c.d.getEntities({ type: "froggydude:froggydude" })) e.remove();
  c.volta(); await c.esp(110); c.say(`== renasceu e esperou 5,5 s: vida ${vida()} marca ${c.p.hasTag("froggydude_final")}`);
  c.p.addTag("froggydude_final"); await c.esp(110); c.say(`== voltou depois de fugir da cena: vida ${vida()} marca ${c.p.hasTag("froggydude_final")}`);
  // o totem salva: nada de cena
  await c.esp(40); c.volta(); await c.esp(10); c.d.runCommand('replaceitem entity @a slot.weapon.offhand 0 totem_of_undying'); c.p.getComponent("health").setCurrentValue(3); c.nasce(2.6); await c.esp(2); c.d.runCommand("froggydude:golpe bite"); await c.esp(35);
  c.say(`== com totem: vida ${vida()} pose ${c.anim()}`);
}
