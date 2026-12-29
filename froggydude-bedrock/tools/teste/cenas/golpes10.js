// V10: a armadura não desconta, golpe em cima de golpe não conta em dobro, poção continua valendo, o escudo segura um e voa.
import { system } from "@minecraft/server";
export async function CENA(c) {
  const { p, d, say, esp } = c, h = p.getComponent("health"), eq = p.getComponent("equippable"); await c.limpa(3);
  const veste = (sim) => { for (const [s, i] of [["head", "helmet"], ["chest", "chestplate"], ["legs", "leggings"], ["feet", "boots"]]) d.runCommand(`replaceitem entity @a slot.armor.${s} 0 ${sim ? "netherite_" + i : "air"}`); };
  const morde = async (nome, v = 20) => { await c.limpa(2); c.volta(); h.setCurrentValue(v); c.nasce(2.6); c.sapo.addTag("froggydude_calmo"); await esp(2); d.runCommand("froggydude:golpe bite"); await c.espera("bite", 60); await esp(9); say(`== ${nome}: vida ${v} -> ${h.currentValue.toFixed(2)} pose ${c.anim()}`); };
  await morde("mordida sem armadura (8)"); veste(true); await esp(3); await morde("netherite inteira (8, igual)");
  p.addEffect("resistance", 400, { amplifier: 1 }); await morde("netherite e Resistência II (4,8)"); p.removeEffect("resistance");
  await morde("netherite com 7 de vida (golpe final)", 7); await c.limpa(12); veste(false); c.volta();
  // o escudo
  for (const mao of ["mainhand", "offhand"]) {
    await c.limpa(3); c.volta(); d.runCommand(`replaceitem entity @a slot.weapon.${mao} 0 shield`); await esp(2); p.lookAtLocation({ x: 8, y: 122.5, z: 0.5 }); p.isSneaking = true; await esp(12);
    const tem = () => eq.getEquipment(mao === "mainhand" ? "Mainhand" : "Offhand")?.typeId ?? "nada";
    await (async () => { c.nasce(2.6); c.sapo.addTag("froggydude_calmo"); await esp(2); d.runCommand("froggydude:golpe bite"); await c.espera("bite", 60); await esp(9); })();
    const i = d.getEntities({ type: "minecraft:item" })[0]; let t = 0; for (; t < 60 && i?.isValid && !(i.isOnGround && t > 5); t++) await esp(1); const s = i?.isValid && i.getComponent("item").itemStack;
    say(`== escudo na ${mao}: vida ${h.currentValue.toFixed(2)}, na mão ${tem()}, no chão ${s ? `${s.typeId} gasto ${s.getComponent("minecraft:durability").damage} a ${Math.hypot(i.location.x - 0.5, i.location.z - 0.5).toFixed(1)} blocos` : "nada"}`);
    if (mao === "mainhand") { c.sapo.remove(); p.teleport(i.location); await esp(4); say(`== tentou pegar (${t + 13} ticks depois): ${tem()}`); await esp(45); say(`== e agora: ${tem()} ${[0,1,2,3].map((k) => p.getComponent("inventory").container.getItem(k)?.typeId)}`); }
    p.isSneaking = false; d.runCommand("clear @a"); await esp(3);
  }
  // já gasto: arrebenta. E pelas costas ele não segura
  for (const [nome, x, gasto] of [["gasto", 8, 200], ["costas", -8, 0]]) {
    await c.limpa(3); c.volta(); d.runCommand(`replaceitem entity @a slot.weapon.offhand 0 shield 1 ${gasto}`); await esp(2); p.lookAtLocation({ x, y: 122.5, z: 0.5 }); p.isSneaking = true; await esp(12); c.nasce(9); c.sapo.addTag("froggydude_calmo"); await esp(2); d.runCommand("froggydude:golpe jump_pin"); await c.espera(["smash", "pin_hold"], 90); const v = h.currentValue;
    say(`== escudo ${nome}, o bote: pose ${c.anim()} vida ${v.toFixed(2)} mão ${eq.getEquipment("Offhand")?.typeId ?? "nada"} itens no chão ${d.getEntities({ type: "minecraft:item" }).length}`); p.isSneaking = false; d.runCommand("clear @a");
  }
  await c.limpa(4);
}
