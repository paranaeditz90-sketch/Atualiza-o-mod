// O golpe que mataria de uma vez não faz nada, e ele se adapta: dali em diante aquela arma tira 6% da vida.
import { EquipmentSlot } from "@minecraft/server";
export async function CENA(c) {
  await c.limpa(); c.volta(); c.p.teleport({ x: -50, y: 121, z: 20 }); const vs = () => c.sapo.getComponent("health").currentValue;
  for (const arma of ["netherite_sword", "mace", "stick"]) {
    await c.limpa(2); c.nasce(20.5); await c.esp(5); const r = [];
    for (let i = 0; i < 3; i++) { const a = vs(); c.p.runCommand("clear @s"); c.p.runCommand(`give @s ${arma}`); await c.esp(14); const tem = c.p.getComponent("equippable").getEquipment(EquipmentSlot.Mainhand)?.typeId; const ok = c.sapo.applyDamage(900, { cause: "entityAttack", damagingEntity: c.p }); r.push(`${(a - vs()).toFixed(1)} (${tem}, entrou ${ok}, ${c.anim()})`); }
    c.say(`== ${arma}: ${r.join(" | ")}`);
  }
}
