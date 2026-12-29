// node tools/teste/tela.mjs [saida.json]: o sangue na tela com um jogo de mentira. Confere que todo código que o tela.js manda existe no
// ui/hud_screen.json (e só aparece o que foi pedido), que respinga pouco, some sozinho, e que o vermelho só vem com 1 coração ou menos.
import fs from "node:fs"; import os from "node:os"; import path from "node:path"; import assert from "node:assert"; import { pathToFileURL } from "node:url";
const B = path.join(import.meta.dirname, "../../build"), D = fs.mkdtempSync(path.join(os.tmpdir(), "froggy-tela-"));
fs.cpSync(path.join(B, "bp/scripts"), path.join(D, "s"), { recursive: true }); fs.writeFileSync(path.join(D, "package.json"), '{"type":"module"}');
const N = path.join(D, "node_modules/@minecraft/server"); fs.mkdirSync(N, { recursive: true }); fs.writeFileSync(path.join(N, "package.json"), '{"type":"module","main":"index.js"}');
fs.writeFileSync(path.join(N, "index.js"), `export const todos = []; export const world = { getAllPlayers: () => todos, getDynamicProperty() {}, setDynamicProperty() {} }; export const EntityDamageCause = new Proxy({}, { get: (_, k) => k }); export class MolangVariableMap { setFloat() {} }`);
const im = (f) => import(pathToFileURL(path.join(D, f)).href);
const { todos } = await im("node_modules/@minecraft/server/index.js"), T = await im("s/tela.js"), S = await im("s/sangue.js"), A = await im("s/ajustes.js"), ok = (o) => console.log("== " + o);

// o que o jogo mostraria com este título: a mesma conta do "source_property_name" de cada desenho, de cima pra baixo
const hud = JSON.parse(fs.readFileSync(path.join(B, "rp/ui/hud_screen.json"))), aparece = (c, t) => { const m = c.bindings?.[1].source_property_name.match(/^\(not \(\(#hud_title_text_string - '(.*)'\) = #hud_title_text_string\)\)$/); return !c.bindings || (assert(m), t.replaceAll(m[1], "") !== t); };
const desenhos = (t, c = hud.froggydude_tela, nome = "froggydude_tela") => (!aparece(c, t) ? [] : c.type === "image" ? [{ nome, ...c }] : c.controls.flatMap((k) => Object.entries(k).flatMap(([n, v]) => desenhos(t, v, nome + "/" + n))));
for (const c of [hud.froggydude_tela]) for (const l of c.controls) for (const p of Object.values(l)[0].controls) assert(fs.existsSync(path.join(B, "rp", Object.values(p)[0].texture + ".png")));
assert.deepEqual([desenhos(""), desenhos("§aOutro título §1"), desenhos("Bem-vindo")], [[], [], []]); ok("título de outra pessoa não acende nada");

for (const [t, sim] of Object.entries({ player: 1, pig: 1, "villager_v2": 1, zombie: 1, creeper: 1, shulker: 1, warden: 1, wither: 0, skeleton: 0, wither_skeleton: 0, iron_golem: 0, blaze: 0, slime: 0, bamboo_raft: 0, chest_boat: 0, armor_stand: 0 })) assert.equal(S.sangra({ typeId: "minecraft:" + t }), !!sim, t);
assert(S.sangra({ typeId: "froggydude:froggydude" })); ok("quem sangra e quem não sangra, como no Java");

let vida = 20, titulo = "", mandou = 0; const props = {};
const p = { id: "a", typeId: "minecraft:player", isValid: true, isInWater: false, location: { x: 0, y: 0, z: 0 }, getHeadLocation: () => ({ x: 0, y: 1.6, z: 0 }), getDynamicProperty: (k) => props[k], setDynamicProperty: (k, v) => (props[k] = v), getComponent: () => ({ currentValue: vida }), spawnParticle() {},
  onScreenDisplay: { setTitle: (t) => ((titulo = t), mandou++) } }; todos.push(p); p.dimension = { getPlayers: () => todos, getBlock: () => ({ typeId: "minecraft:water" }), getBlockBelow() {} };
let agora = 0; const filme = [], titulos = []; const roda = (n, faz) => { for (let i = 0; i < n; i++) { faz?.(i); T.pinta(++agora, () => false); const d = desenhos(titulo), v = d.filter((x) => /vermelho/.test(x.nome)), r = d.filter((x) => !/vermelho/.test(x.nome));
  const quer = (titulo.match(/§[a-u]§\d/g) ?? []).filter((x) => !/§[or]/.test(x)); assert.equal(r.length, quer.length, titulo); assert(v.length <= 1 && r.length <= 14 && new Set(r.map((x) => x.nome.split("/")[1])).size === r.length); filme.push(d.map((x) => [x.nome.split("/").slice(1).join("/"), x.alpha])); titulos.push(titulo); } return filme.at(-1); };
const quantos = () => filme.at(-1).filter((x) => /lugar/.test(x[0])).length, verm = () => filme.at(-1).find((x) => /vermelho/.test(x[0]))?.[1] ?? 0;
const sapo = { suja() {}, dim: p.dimension, idade: 1, e: { location: { x: 0, y: 0, z: 1.5 } } };

roda(20); assert.equal(mandou, 0); ok("sem sangue, nenhum título é mandado");
// a marreta: 24 socos a cada 5 ticks, a vida descendo de 10 até 1
vida = 10; roda(132, (i) => { if (i % 5 === 4 && i < 124) { S.fere(sapo, p, 5); vida = Math.max(1, vida - 0.4); } }); const cheia = quantos(), vv = verm(); assert(cheia >= 5 && cheia <= 14 && vv > 0.2, `${cheia} ${vv}`); ok(`marreta inteira: ${cheia} respingos na tela, vermelho ${vv} com ${vida} de vida`);
vida = 20; roda(110); assert.equal(verm(), 0); ok("sarou: o vermelho segura 2 segundos e some em mais 3"); roda(210); assert.equal(filme.at(-1).length, 0); const m = mandou; roda(100); assert.equal(mandou, m); ok(`16 segundos depois a tela está limpa e ninguém manda mais nada (${mandou} títulos em ${agora / 20} s)`);
// quase morrendo sem ele por perto
vida = 1; roda(60); assert(verm() > 0.4); vida = 0; roda(10); ok(`com meio coração o vermelho chega a ${verm()}`); vida = 20; roda(120);
// bater nele espirra pro lado da arma
let dir = 0, tot = 0; for (let k = 0; k < 40; k++) { S.golpe({ id: "s", typeId: "froggydude:froggydude", location: { x: 0, y: 0, z: 2 }, dimension: p.dimension, getHeadLocation: () => ({ x: 0, y: 1.7, z: 2 }) }, { cause: "entityAttack", damagingEntity: p }, 7, k); roda(2); for (const [n] of filme.at(-1)) (tot++, /_(b|d|f|h|j|n|q)\//.test(n) && dir++); T.limpa(p); } assert(tot > 40 && dir / tot > 0.55, `${dir}/${tot}`); ok(`espadada: ${(tot / 40).toFixed(1)} respingos por golpe, ${Math.round((100 * dir) / tot)}% do lado da arma`);
// cada nível de gore, a água e a cena filmada de fora
for (const [i, espera] of [[0, 0], [1, 0], [2, 0], [3, 1], [4, 1]]) { A.mudaGore(p, i); T.limpa(p); T.respinga(p, 2.5); roda(2); assert.equal(quantos() > 0, !!espera, A.GORE[i].id); } A.mudaGore(p, 2); T.respinga(p, 8); roda(2); assert(quantos()); ok("Desligado e Leve: nada na tela; Médio: só golpe grande; Pesado e Extremo: sempre");
A.mudaGore(p, 3); T.limpa(p); T.respinga(p, 8); roda(2); p.isInWater = true; roda(24); assert.equal(quantos(), 0); p.isInWater = false; ok("mergulhou: lava em 1 segundo");
T.respinga(p, 8); roda(2); T.filmando(p, true); T.respinga(p, 8); roda(2); assert.equal(quantos(), 0); T.filmando(p, false); ok("no golpe final (câmera de fora) a tela fica limpa");
// a adrenalina: 4 s de bordas pulsando, em qualquer nível de gore, sem mexer no sangue, e some sozinha
const borda = () => desenhos(titulo).filter((x) => /borda/.test(x.nome)), forcas = []; A.mudaGore(p, 0); T.limpa(p); T.pulsa(p, agora, 80, 8); for (let i = 0; i < 100; i++) { roda(1); const b = borda(); assert(b.length <= 1); forcas.push(b[0]?.alpha ?? 0); }
const picos = forcas.filter((v, i) => v > (forcas[i - 1] ?? 0)).length; assert(Math.max(...forcas) > 0.4 && Math.max(...forcas) < 0.6 && picos >= 9 && forcas.slice(82).every((v) => !v), `${picos} ${forcas}`); A.mudaGore(p, 3); ok(`adrenalina: ${picos} batidas em 4 s, força até ${Math.max(...forcas)}, e some`);
T.mostra(p); roda(40); ok(`/froggydude tela: ${quantos()} respingos e vermelho ${verm()}`); if (process.argv[2]) fs.writeFileSync(process.argv[2], JSON.stringify(titulos));
fs.rmSync(D, { recursive: true });
