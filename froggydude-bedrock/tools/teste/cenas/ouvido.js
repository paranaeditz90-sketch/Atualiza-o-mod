// O que ele ouve: de costas pra ela e longe do cheiro (ela acabou de chegar voando), cada barulho faz ele ir ver? O que ele pensa sai no fim.
// (com TROCA='s/CHEIRA = 24, CHEIRA_PERDIDA = 40/CHEIRA = 0, CHEIRA_PERDIDA = 0/; s/^export function enxerga(e, p) {/&return false;/': cego e sem faro, só o ouvido)
const COMO = "TODAS";
import { ItemStack } from "@minecraft/server";
export async function CENA(c) {
  const { d, p, esp, say } = c;
  const faz = {
    nada: async () => {}, quebra: async () => { d.runCommand("setblock 11 121 10 dirt"); p.breakBlock({ x: 11, y: 121, z: 10 }); }, poe: async () => { p.setItem(new ItemStack("stone", 3), 0, true); await esp(2); p.useItemInSlotOnBlock(0, { x: 11, y: 120, z: 10 }); },
    porta: async () => { d.runCommand("setblock 11 121 10 fence_gate"); await esp(2); p.lookAtBlock({ x: 11, y: 121, z: 10 }); await esp(2); p.interact(); }, bau: async () => { d.runCommand("setblock 11 121 10 chest"); await esp(2); p.lookAtBlock({ x: 11, y: 121, z: 10 }); await esp(2); p.interact(); },
    pulo: async () => p.jump(), dor: async () => p.applyDamage(1), passo: async () => p.moveToLocation({ x: 13.5, y: 121, z: 10.5 }, { speed: 1 }), agacha: async () => { p.isSneaking = true; await esp(2); p.moveToLocation({ x: 13.5, y: 121, z: 10.5 }, { speed: 1 }); },
  };
  for (const como of COMO === "TODAS" ? Object.keys(faz) : [COMO]) for (const longe of [7.5, 11, 13, 15, 17, 21]) {
    await c.limpa(3); c.volta(); p.isSneaking = false; d.runCommand("fill 11 121 10 11 122 10 air"); p.teleport({ x: 10.5, y: 121, z: 10.5 }, { rotation: { x: 0, y: -90 } }); await esp(5);
    c.nasce(10.5 - longe, 10.5); const s = c.sapo, costas = () => s.setRotation({ x: 0, y: 90 }); costas(); await esp(2); p.addTag("froggydude_surdo"); await faz[como]();
    let r = "nada"; for (let t = 0; t < 22; t++) { await esp(1); if (s.location.x - (10.5 - longe) > 0.5) { r = `foi ver em ${t}`; break; } if (c.anim() === "idle") costas(); }
    p.stopMoving(); say(`== ${como} a ${longe}: ${r}`);
  }
  p.isSneaking = false;
}
