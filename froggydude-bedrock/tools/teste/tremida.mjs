// node tools/teste/tremida.mjs [pasta bp] [saida.json]: quanto a câmera de quem apanha mexe, por quadro (24 por segundo, como o celular
// grava). Roda a marreta e a mordida DE VERDADE (sapo.js e presa.js) com um jogo de mentira, anota cada comando de câmera e de tremida, e
// soma os dois. O ruído da tremida do jogo foi calibrado no vídeo do LM de 29/12 (marreta 3,9 graus por quadro, mordidas 1,75).
import fs from "node:fs"; import os from "node:os"; import path from "node:path"; import assert from "node:assert"; import { pathToFileURL } from "node:url";
const B = process.argv[2] ?? path.join(import.meta.dirname, "../../build/bp"), D = fs.mkdtempSync(path.join(os.tmpdir(), "froggy-tremida-"));
fs.cpSync(path.join(B, "scripts"), path.join(D, "s"), { recursive: true }); fs.writeFileSync(path.join(D, "package.json"), '{"type":"module"}');
const mod = (n, t) => { const p = path.join(D, "node_modules/@minecraft", n); fs.mkdirSync(p, { recursive: true }); fs.writeFileSync(path.join(p, "package.json"), '{"type":"module","main":"index.js"}'); fs.writeFileSync(path.join(p, "index.js"), t); };
const nomes = [...new Set(fs.readdirSync(path.join(D, "s")).flatMap((f) => [...fs.readFileSync(path.join(D, "s", f), "utf8").matchAll(/import \{([^}]*)\} from "@minecraft\/server"/g)].flatMap((m) => m[1].split(",").map((x) => x.trim().split(" as ")[0]))))].filter((n) => n && !["world", "system"].includes(n));
const vazio = "const nada = new Proxy(function () {}, { get: (_, k) => (k === Symbol.toPrimitive ? () => '' : k === Symbol.iterator ? function* () {} : nada), apply: () => nada, construct: () => nada });";
mod("server", `${vazio} ${nomes.map((n) => `export const ${n} = nada;`).join("")} export const world = { getAllPlayers: () => [], getDynamicProperty() {}, setDynamicProperty() {}, afterEvents: nada, beforeEvents: nada, getDimension: () => nada }; export const system = { run() {}, runTimeout() {}, runInterval() {}, currentTick: 0, afterEvents: nada, beforeEvents: nada };`);
mod("server-ui", `${vazio} export const ActionFormData = nada, MessageFormData = nada, FormCancelationReason = nada;`);
const { Sapo } = await import(pathToFileURL(path.join(D, "s/sapo.js")).href);

const FPS = 24, GRAUS = 20; // graus de ruído por 1,0 de intensidade
let semente = 7; const aleat = () => ((semente = (semente * 16807) % 2147483647) / 2147483647) * 2 - 1;
/** Uma presa de mentira que só anota; `cena` liga o estado, `ticks` = por quanto tempo. */
function grava(comeca, segue, ticks, antes) {
  const giro = [], treme = []; let t = 0;
  const p = { id: comeca + ticks + !!antes, typeId: "minecraft:player", isValid: true, location: { x: 0, y: 0, z: 0 }, addTag() {}, playAnimation() {}, teleport() {}, spawnParticle() {}, getDynamicProperty() {}, getComponent: () => ({ currentValue: 20 }), inputPermissions: { setPermissionCategory() {} },
    onScreenDisplay: { setHudVisibility() {} }, camera: { setCamera: (_, o) => (giro[t] = o.rotation) }, runCommand: (c) => { const m = c.match(/^camerashake add @s ([\d.]+) ([\d.]+)/); if (m) treme.push({ t, f: +m[1], d: Math.round(m[2] * 20) }); else if (/^camerashake stop/.test(c)) for (const x of treme) x.d = Math.min(x.d, t - x.t); } };
  const eu = Object.assign(Object.create(Sapo.prototype), { alvo: p, raiva: 0, t: 0, voz: { som() {}, fala() {}, para() {} }, e: { id: "s", location: { x: 0, y: 0, z: comeca === "comecaComer" ? 1.9 : 1.5 } }, doLado() {}, muda() {}, segue() {}, bate() {}, ritmo() {}, presaOk: () => true, larga() {}, encara() {}, naBoca() {}, abre() {}, babaSangue() {}, boca: () => p.location });
  Object.defineProperty(eu, "dim", { value: { playSound() {}, spawnParticle() {}, getPlayers: () => [], getBlockBelow() {} } });
  antes?.(p); eu[comeca](p, ...(eu[comeca].length > 2 ? [comeca === "comecaMarreta" ? 1.4 : 0.8, false] : eu[comeca].length === 2 ? [comeca === "comecaMarreta" ? 1.4 : false] : []));
  for (t = 0; t < ticks; t++) (eu.t = t), eu[segue]();
  for (let i = 0; i < ticks; i++) giro[i] ??= giro[i - 1] ?? giro.find(Boolean);
  return { giro: giro.slice(0, ticks), treme };
}
function quadros({ giro, treme }) {
  const n = Math.floor((giro.length / 20) * FPS), r = [];
  const ruido = [0, 1, 2].map(() => Array.from({ length: n }, aleat)), liso = (v, i) => { const k = (i / FPS) * 9, a = Math.floor(k); return v[a] + (v[a + 1] - v[a]) * (k - a); };
  for (let i = 0; i < n; i++) {
    const k = (i / FPS) * 20, a = Math.floor(k), g = giro[a], h = giro[a + 1] ?? g, f = treme.reduce((s, x) => s + (k >= x.t && k < x.t + x.d ? x.f : 0), 0) * GRAUS;
    r.push({ x: g.x + (h.x - g.x) * (k - a) + f * liso(ruido[0], i), y: g.y + (h.y - g.y) * (k - a) + f * liso(ruido[1], i), z: 0.5 * f * liso(ruido[2], i), f: f / GRAUS });
  }
  return r;
}
function mede(nome, g, ini = 0, fim = 99) {
  let s = 0, n = 0, pior = 0, soma = 0;
  for (let k = 0; k < 60; k++) { const q = quadros(g); for (let i = 1; i < q.length; i++) if (i / FPS >= ini && i / FPS < fim) { const d = Math.hypot(q[i].x - q[i - 1].x, q[i].y - q[i - 1].y); s += d; n++; pior += d > 8; soma = Math.max(soma, q[i].f); } }
  console.log(`${nome.padEnd(46)} ${(s / n).toFixed(2)} graus por quadro | ${((100 * pior) / n).toFixed(0).padStart(2)}% dos quadros pulam mais de 8 | tremida somada até ${soma.toFixed(2)}`);
  return s / n;
}
const ceu = (p) => p.runCommand("camerashake add @s 0.56 0.80 rotational"); // o pouso dele, que quem está perto sente
const bote = grava("comecaMarreta", "marreta", 125), doCeu = grava("comecaMarreta", "marreta", 125, ceu), morde = grava("comecaComer", "come", 98);
const M = mede("mordidas (a que o LM achou boa)", morde, 1), C = mede("marreta, 1º segundo (depois do bote)", bote, 0, 1), E = mede("marreta, 1º segundo (caiu do céu)", doCeu, 0, 1), R = mede("marreta, o resto", bote, 1);
if (Sapo.prototype.rasga) mede("arrancando o braço", grava("comecaBraco", "rasga", 32)); // é o auge: pode passar um pouco, não o dobro
if (process.argv[3]) fs.writeFileSync(process.argv[3], JSON.stringify({ marreta: quadros(doCeu), morde: quadros(morde) }));
fs.rmSync(D, { recursive: true });
if (!process.argv[2]) { for (const x of [C, E, R]) assert(x < M * 1.25, "a marreta treme mais que as mordidas"); console.log("== a marreta treme como as mordidas, do começo ao fim"); }
