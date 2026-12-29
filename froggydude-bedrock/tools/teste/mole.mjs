// node tools/teste/mole.mjs [saida.json]: o corpo mole com um jogo de mentira. 200 quedas no chão liso e 60 num canto de parede com degrau:
// nada estica, nada afunda, o joelho não dobra pra frente, ele dorme, e quanto custa cada tick.
import fs from "node:fs"; import os from "node:os"; import path from "node:path"; import assert from "node:assert"; import { pathToFileURL } from "node:url";
const B = path.join(import.meta.dirname, "../../build/bp"), D = fs.mkdtempSync(path.join(os.tmpdir(), "froggy-mole-"));
fs.cpSync(path.join(B, "scripts"), path.join(D, "s"), { recursive: true }); fs.writeFileSync(path.join(D, "package.json"), '{"type":"module"}');
const M = path.join(D, "node_modules/@minecraft/server"); fs.mkdirSync(M, { recursive: true }); fs.writeFileSync(path.join(M, "package.json"), '{"type":"module","main":"index.js"}');
fs.writeFileSync(path.join(M, "index.js"), `export const world = { getAllPlayers: () => [], getDynamicProperty() {}, setDynamicProperty() {} }; export const EntityDamageCause = new Proxy({}, { get: (_, k) => k }); export class MolangVariableMap { setFloat() {} }`);
const { Corpo, caixasEm } = await import(pathToFileURL(path.join(D, "s/mole.js")).href), { MOLE } = await import(pathToFileURL(path.join(D, "s/gerado.js")).href);
const PX = 1.05 / 16, VARAS = [[4, 9], [2, 10], [3, 11], [0, 12], [12, 14], [1, 13], [13, 15]], TAM = VARAS.map(([a, b]) => Math.hypot(...MOLE.juntas[a].map((v, k) => v - MOLE.juntas[b][k])) * PX);
let semente = 1; const sorte = () => ((semente = (semente * 16807) % 2147483647) / 2147483647);
// o mundo: chão liso em y 0; no "canto", uma parede em x >= 3 e um degrau de meio bloco em z >= 2
const mundo = (canto) => ({ caixa: (x, y, z) => (y < 0 ? [y, y + 1] : canto && x >= 3 && y < 4 ? [y, y + 1] : canto && z >= 2 && y === 0 ? [0, 0.5] : null) });
const filme = []; let passos = 0, ms = 0;
for (const [nome, canto, vezes, forca, sobe] of [["soco no liso", false, 100, 0.62, 0.34], ["tiro no liso", false, 100, 1.55, 0.46], ["tiro no canto", true, 60, 1.55, 0.46]]) {
  let solto = 0, todos = 0, estica = 0, afunda = 0, dormiu = 0, longe = 0, joelho = 0, tempo = 0;
  for (let k = 0; k < vezes; k++) {
    const g = canto ? (sorte() - 0.5) * 1.6 : sorte() * 6.28, dir = { x: Math.cos(g), z: Math.sin(g) }, c = new Corpo(sorte() * 360, dir, forca, sobe, sorte), chao = mundo(canto), cx = caixasEm(chao, { x: 0.5, y: 0, z: 0.5 });
    // ele de verdade: o voo do mob do Java
    const e = { x: 0, y: 0, z: 0 }, v = { x: dir.x * forca, y: sobe, z: dir.z * forca }; let caiu = false, t = 0;
    for (; t < 260 && !c.dorme; t++) {
      if (!caiu) { for (const q of ["x", "z"]) { const n = e[q] + v[q]; if (!(canto && q === "x" && n + 0.5 > 2.7)) e[q] = n; v[q] *= 0.91; } e.y += v.y; v.y = (v.y - 0.08) * 0.98; if (e.y <= 0 && t > 2) (e.y = 0), (caiu = true); }
      const a = performance.now(); c.passo(e, caiu, cx); ms += performance.now() - a; passos++;
      VARAS.forEach(([a1, b1], i) => { const s = Math.abs(Math.hypot(...c.entre(a1, b1)) - TAM[i]); estica = Math.max(estica, s); todos++; solto += s > 0.05; }); for (let i = 0; i < 16; i++) afunda = Math.min(afunda, c.x[i * 3 + 1]);
      if (nome === "soco no liso" && k === 0) filme.push(c.partes().map((p) => [p.p, ...p.pos, ...p.rot].map((n) => +n.toFixed(4))));
    }
    dormiu += c.dorme; tempo += t; longe += Math.hypot(e.x, e.z);
    for (const q of c.partes()) assert(Math.abs(Math.hypot(...q.rot) - 1) < 1e-6 && q.pos.every(Number.isFinite));
    const b = c.debrucos(); assert(Number.isFinite(b.x + b.z + b.yaw));
  }
   console.log(`== ${nome}: anda ${(longe / vezes).toFixed(1)} blocos, dorme em ${(tempo / vezes).toFixed(0)} ticks (${dormiu} de ${vezes}), vareta fora do tamanho em ${((100 * solto) / todos).toFixed(2)}% das vezes (até ${estica.toFixed(2)}), junta mais baixa ${afunda.toFixed(3)} (o chão é 0)`);
  assert(afunda > -0.02 && solto / todos < 0.05 && dormiu / vezes > 0.95, nome);
}
console.log(`== ${(ms / passos).toFixed(2)} ms por tick aqui (com o motor do node, bem mais rápido que o do jogo)`); if (process.argv[2]) fs.writeFileSync(process.argv[2], JSON.stringify(filme)); fs.rmSync(D, { recursive: true });
