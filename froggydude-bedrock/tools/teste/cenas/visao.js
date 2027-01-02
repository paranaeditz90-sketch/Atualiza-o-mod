// A linha de visão: parede tapa, vidro e grade não, nada tapa no ar; de perto e de longe. E a caixa fechada que o palpite usa.
import { claro } from "./mente.js";
export async function CENA(c) {
  const { d, p, esp, say } = c, r = [];
  for (const x of [5, 20, 40, 60]) for (const b of ["air", "stone", "glass", "glass_pane", "red_stained_glass", "iron_bars", "oak_leaves", "water", "tallgrass", "stone_slab"]) {
    d.runCommand(`fill 0 121 0 0 124 0 air`); d.runCommand(`fill 0 121 0 0 123 0 ${b}`); await esp(1); r.push(`${x} ${b}: ${claro(d, { x: 0.5 - x / 2, y: 122.6, z: 0.5 }, { x: 0.5 + x / 2, y: 122.6, z: 0.5 }) ? "vê" : "tapa"}`);
  }
  d.runCommand("fill 0 121 0 0 124 0 air"); say("== " + r.join(", "));
  say("== caixa: " + d.runCommand("fill 58 121 26 63 125 31 stone hollow").successCount + " " + [121, 123, 125].map((y) => d.getBlock({ x: 58, y, z: 28 })?.typeId) + " vê " + claro(d, { x: 14.5, y: 122.6, z: -11.5 }, { x: 60.5, y: 122.6, z: 28.5 }) + " " + claro(d, { x: 14.5, y: 122.6, z: -11.5 }, { x: 60.5, y: 121.9, z: 28.5 }));
}
