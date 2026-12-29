// O braço pela língua que ergue, o golpe final de quem já está sem ele, e a morte devolvendo.
import { EquipmentSlot } from "@minecraft/server";
export async function CENA(c) {
  const { p, d, say, esp } = c, hp = p.getComponent("health"), eq = p.getComponent("equippable");
  const mao = () => eq.getEquipment(EquipmentSlot.Offhand)?.typeId.split(":")[1] ?? "vazia", marca = () => !!p.getDynamicProperty("froggydude:sem_braco");
  c.nasce(15); await esp(3); d.runCommand("froggydude:golpe arm_rip");
  say(`== lingua: ${await c.espera("tongue_capture", 200)}, depois arranca: ${await c.espera("arm_rip", 90)} a ${Math.hypot(c.sapo.location.x - p.location.x, c.sapo.location.z - p.location.z).toFixed(2)} blocos`);
  await c.espera("arm_eat", 60); say(`== comendo: mao ${mao()} vida ${hp.currentValue.toFixed(1)}`);
  await esp(95); c.volta(); hp.setCurrentValue(3); c.nasce(2.6); await esp(2); d.runCommand("froggydude:golpe bite"); say(`== golpe final sem o braço: ${await c.espera("finisher_r", 80)} (pose ${c.anim()})`);
  let t = 0; while (hp.currentValue > 0 && t < 260) { t++; await esp(1); } say(`== morreu ${t} ticks depois (tem que ser ~172); pose ${c.anim()}`);
  await esp(10); say(`== no chao: ${d.getEntities({ type: "minecraft:item" }).map((e) => e.getComponent("item").itemStack.typeId).join(",") || "nada"}`); c.volta(); await esp(15); say(`== renasceu: mao ${mao()} marca ${marca()} vida ${hp.currentValue}`);
}
