// O que o raio devolve em cada lado de um bloco (a documentação e o jogo não batem): a câmera e o chão da cena dependem disto.
import { bateu } from "./util.js";
export async function CENA(c) {
  const y = 121, b = (x, id) => c.d.runCommand(`setblock ${x} ${y} 5 ${id}`);
  b(20, "stone"); b(24, 'stone_block_slab ["minecraft:vertical_half"="bottom"]'); b(28, "grass_path"); b(32, "oak_fence"); await c.esp(5);
  const tiro = (n, de, dir) => { const r = c.d.getBlockFromRay(de, dir, { maxDistance: 6, includePassableBlocks: false }), f = r?.faceLocation; c.say(`== ${n}: ${r ? `${r.block.typeId} bloco ${r.block.x},${r.block.y},${r.block.z} lado ${r.face} ponto ${f.x.toFixed(2)},${f.y.toFixed(2)},${f.z.toFixed(2)} -> ${Object.values(bateu(r)).map((v) => v.toFixed(2))}` : "nada"}`); };
  for (const [x, n] of [[20, "pedra"], [24, "laje"], [28, "trilha"], [32, "cerca"]]) {
    tiro(n + " de cima", { x: x + 0.3, y: y + 3, z: 5.6 }, { x: 0, y: -1, z: 0 });
    tiro(n + " de baixo não, do oeste", { x: x - 2, y: y + 0.3, z: 5.6 }, { x: 1, y: 0, z: 0 });
    tiro(n + " do leste", { x: x + 3, y: y + 0.3, z: 5.6 }, { x: -1, y: 0, z: 0 });
    tiro(n + " do norte", { x: x + 0.4, y: y + 0.3, z: 3 }, { x: 0, y: 0, z: 1 });
  }
}
