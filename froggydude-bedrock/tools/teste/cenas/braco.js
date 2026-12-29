// Arranca o braço: pelo comando, pela língua que ergue e na flexão; o que muda em quem ficou sem; e o golpe final sem o braço esquerdo.
import { EquipmentSlot, ItemStack, world } from "@minecraft/server";
export async function CENA(c) {
  const { p, d, say, esp } = c, hp = p.getComponent("health"), eq = p.getComponent("equippable"), inv = p.getComponent("inventory").container;
  const mao = () => eq.getEquipment(EquipmentSlot.Offhand)?.typeId.split(":")[1] ?? "vazia", naBoca = () => c.sapo.getProperty("froggydude:braco").toFixed(2), tem = (id) => [...Array(36)].some((_, i) => inv.getItem(i)?.typeId === id);
  let t = 0, ult = "";
  const log = async (n, para) => { for (let i = 0; i < n; i++) { const a = c.anim(), b = `${a} boca ${naBoca()} preso ${c.preso()} mao ${mao()} vida ${hp.currentValue.toFixed(1)}`; if (b !== ult && (a !== "arm_eat" || i % 20 === 0)) say(`== t${t} ${b}`); ult = b; if (para?.()) return; t++; await esp(1); } };
  eq.setEquipment(EquipmentSlot.Offhand, new ItemStack("minecraft:shield", 1));
  c.nasce(6); await esp(3); p.commandPermissionLevel = 2; d.runCommand("gamerule naturalregeneration false"); p.runCommand("froggydude:froggydude braco"); p.commandPermissionLevel = 0; await esp(1);
  const l0 = { ...c.sapo.location }; await log(150, () => t > 60 && c.anim() !== "arm_eat");
  say(`== comendo ele andou ${Math.hypot(c.sapo.location.x - l0.x, c.sapo.location.z - l0.z).toFixed(2)}; o escudo foi pro bolso: ${tem("minecraft:shield")}`);
  // sem o braço: teto de vida, comida, sangramento até 3 corações
  for (const e of d.getEntities({ type: "froggydude:froggydude" })) e.remove();
  const g = (n) => p.getComponent("minecraft:player." + n); d.runCommand("gamerule naturalregeneration true");
  hp.setCurrentValue(14); g("hunger").setCurrentValue(20); g("saturation").setCurrentValue(5); g("exhaustion").setCurrentValue(0); let max = 0;
  const antes = [g("hunger").currentValue, g("saturation").currentValue.toFixed(2)]; for (let i = 0; i < 150; i++) { max = Math.max(max, hp.currentValue); await esp(1); }
  say(`== curando: chegou a ${max}; com a vida no teto a comida foi de ${antes} pra ${[g("hunger").currentValue, g("saturation").currentValue.toFixed(2)]}`);
  p.addEffect("instant_health", 1, { amplifier: 3 }); await esp(3); say(`== pocao forte: vida ${hp.currentValue}`);
  d.runCommand("gamerule naturalregeneration false"); hp.setCurrentValue(7.5); await esp(330); say(`== sangrando 16 s: vida ${hp.currentValue}`); await esp(170); say(`== mais 8 s: vida ${hp.currentValue}`);
  say("FIM1");
}
