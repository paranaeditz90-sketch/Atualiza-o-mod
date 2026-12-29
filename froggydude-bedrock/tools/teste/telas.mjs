// node tools/teste/telas.mjs: abre as telas de configuração com um jogo de mentira, clica nos botões e confere o que mudou, quem pode
// mudar, e se todo texto pedido existe nos dois idiomas. (O servidor oficial não mostra tela pra jogador falso.)
import fs from "node:fs"; import os from "node:os"; import path from "node:path"; import assert from "node:assert"; import { pathToFileURL } from "node:url";
const B = path.join(import.meta.dirname, "../../build"), D = fs.mkdtempSync(path.join(os.tmpdir(), "froggy-telas-"));
fs.cpSync(path.join(B, "bp/scripts"), path.join(D, "s"), { recursive: true }); fs.writeFileSync(path.join(D, "package.json"), '{"type":"module"}');
const mod = (n, t) => { const p = path.join(D, "node_modules/@minecraft", n); fs.mkdirSync(p, { recursive: true }); fs.writeFileSync(path.join(p, "package.json"), '{"type":"module","main":"index.js"}'); fs.writeFileSync(path.join(p, "index.js"), t); };
const nomes = [...new Set(fs.readdirSync(path.join(D, "s")).flatMap((f) => [...fs.readFileSync(path.join(D, "s", f), "utf8").matchAll(/import \{([^}]*)\} from "@minecraft\/server"/g)].flatMap((m) => m[1].split(",").map((x) => x.trim().split(" as ")[0]))))].filter((n) => n && !["world", "system", "MolangVariableMap"].includes(n));
mod("server", `const e = () => new Proxy({}, { get: (_, k) => k }); ${nomes.map((n) => `export const ${n} = e();`).join("")}
export class MolangVariableMap { constructor() { this.v = {}; } setFloat(k, v) { if (!Number.isFinite(v)) throw new Error(k); this.v[k] = v; } }
const p = new Map(); export const jogadores = []; export const world = { getDynamicProperty: (k) => p.get(k), setDynamicProperty: (k, v) => p.set(k, v), getAllPlayers: () => jogadores };
export const system = { run: (f) => f(), runTimeout: (f) => setTimeout(f, 1) };`);
mod("server-ui", `export const telas = []; class F { constructor() { this.b = []; } title(t) { this.t = t; return this; } body(t) { this.c = t; return this; } button(t, i) { if (this.l) throw new Error("botão depois do texto do fim: a contagem dos botões mudaria"); this.b.push(t); (this.i ??= []).push(i); return this; } label(t) { this.l = t; return this; } button1(t) { this.b[0] = t; return this; } button2(t) { this.b[1] = t; return this; }
show(p) { return new Promise((r) => telas.push({ f: this, p, r })); } } export class ActionFormData extends F {} export class MessageFormData extends F {} export const FormCancelationReason = { UserBusy: "UserBusy", UserClosed: "UserClosed" };`);
const im = (f) => import(pathToFileURL(path.join(D, f)).href);
const { telas } = await im("node_modules/@minecraft/server-ui/index.js"), { jogadores } = await im("node_modules/@minecraft/server/index.js"), A = await im("s/ajustes.js"), T = await im("s/telas.js"), S = await im("s/sangue.js");
const lang = Object.fromEntries(["en_US", "pt_BR", "pt_PT"].map((l) => [l, Object.fromEntries(fs.readFileSync(path.join(B, `rp/texts/${l}.lang`), "utf8").split("\n").filter(Boolean).map((x) => [x.slice(0, x.indexOf("=")), x.slice(x.indexOf("=") + 1)]))]));
const usados = new Set();
const le = (r, l) => typeof r === "string" ? r : r.rawtext ? r.rawtext.map((x) => le(x, l)).join("") : r.text ?? (usados.add(r.translate), assert(l in lang && r.translate in lang[l], `${l}: falta ${r.translate}`), (r.with?.rawtext ?? []).reduce((s, x, i) => s.replaceAll("%" + (i + 1), le(x, l)), lang[l][r.translate]));
const jogador = (id, dono) => { const d = new Map(), j = { id, isValid: true, typeId: "minecraft:player", location: { x: 0, y: 0, z: 0 }, commandPermissionLevel: dono ? 3 : 0, playerPermissionLevel: dono ? 2 : 1, chat: [], ve: new Map(), gotas: [], getDynamicProperty: (k) => d.get(k), setDynamicProperty: (k, v) => d.set(k, v), sendMessage: (m) => j.chat.push(m), setPropertyOverrideForEntity: (e, k, v) => j.ve.set(e, v), clearPropertyOverridesForEntity: (e) => j.ve.delete(e), spawnParticle: (n, o, m) => j.gotas.push([n, m.v["variable.n"] ?? m.v["variable.vida"] ?? m.v["variable.dura"]]) }; jogadores.push(j); return j; };
// (LM 29/12: "Desligado" sumia) nenhuma cor em texto de botão, no máximo 2 linhas, nome e ícone em todos, e o ícone existe
const confere = (f) => { if (f.constructor.name !== "ActionFormData") return; f.b.forEach((b, i) => { for (const l in lang) { const x = le(b, l); assert(!/§[0-9a-v]/.test(x.replace(/§[lr]/g, "")), `cor no botão: ${x}`); assert(x.split("\n").length <= 2, x); vistos.add(x.split("\n").at(-1).replace(/§./g, "")); } assert(f.i[i] && fs.existsSync(path.join(B, "rp", f.i[i] + ".png")), `ícone ${f.i[i]}`); }); };
const vistos = new Set();
const passa = () => new Promise((r) => setTimeout(r, 4));
let ultima; const clica = async (i, resp) => { const t = telas.shift(); assert(t, "não abriu tela nenhuma"); for (const l in lang) for (const x of [t.f.t, t.f.c, ...t.f.b, t.f.l ?? ""]) le(x, l); confere(t.f); t.r(resp ?? { selection: i }); await passa(); ultima = telas[0]; };
const botoes = () => ultima.f.b.map((b) => le(b, "pt_BR").replace(/§./g, "").split("\n")[0]), sim = () => ultima.f.i.findIndex((x) => x.endsWith("_sim")), ok = (o) => console.log("== " + o);

const dono = jogador("dono", true), visita = jogador("visita", false);
// configurações > IA > Máx
T.configura(dono); ultima = telas[0]; assert.deepEqual(botoes(), ["IA do FroggyDude", "Violência gráfica", "Idioma", "Concluído"]);
await clica(0, { canceled: true, cancelationReason: "UserBusy" }); assert(telas.length === 1); ok("com o chat ainda fechando, a tela tenta de novo");
await clica(0); assert.deepEqual(botoes(), ["Mín", "Médio", "Alto (atual)", "Extra", "Máx", "Real", "Voltar"]); assert.equal(sim(), 2); assert.equal(A.ia().id, "alto");
await clica(4); assert.equal(A.ia().id, "max"); assert.equal(botoes()[4], "Máx (atual)"); assert.equal(sim(), 4); ok("dono: IA trocada pra Máx na hora, com a marca no botão novo");
await clica(6); await clica(1); assert.equal(botoes().length, 6); assert.equal(botoes()[3], "Pesado (atual)"); assert.equal(sim(), 3); ok("gore começa no Pesado");
// Extremo pergunta; não = fica
await clica(4); assert.equal(ultima.f.constructor.name, "MessageFormData"); await clica(0); assert.equal(A.gore(dono).id, "heavy"); await clica(4); await clica(1); assert.equal(A.gore(dono).id, "extreme"); ok("Extremo pergunta antes: 'não' mantém, 'sim' troca");
await clica(5); await clica(2); assert.deepEqual(botoes(), ["Automático (atual)", "Português", "English", "Voltar"]); await clica(2); assert.equal(A.idioma(dono), "en"); assert.equal(le(ultima.f.t, "pt_BR"), "Language"); ok("idioma do mod em inglês com o Minecraft em português");
await clica(3); await clica(3); assert(!telas.length); ok("Concluído fecha");
// visita: só o próprio gore e idioma
T.configura(visita); await clica(0); ultima = telas[0]; assert.deepEqual(ultima.f.b.length, 1); await clica(0); await clica(0, { canceled: true, cancelationReason: "UserClosed" }); assert.equal(A.ia().id, "max"); ok("quem não é dono vê a IA mas não tem botão pra mudar");
// aviso da primeira vez, desligando
T.aviso(visita); await clica(0, { canceled: true, cancelationReason: "UserBusy" }); assert(!A.viuAviso(visita)); await clica(0); assert.equal(A.gore(visita).id, "off"); assert(A.viuAviso(visita)); T.aviso(visita); assert(!telas.length); ok("aviso da primeira vez: escolheu Desligado e não aparece de novo");
// cada um vê o seu
const bicho = { isValid: true }; A.mostra(bicho); assert.equal(visita.ve.get(bicho), 0); assert(!dono.ve.has(bicho)); A.mudaGore(visita, 3); assert(!visita.ve.has(bicho)); ok("corpo despedaçado: escondido só de quem desligou, e volta quando ele religa");
const dim = { getPlayers: () => jogadores, getBlockBelow: () => ({ y: 0 }) }, o = { x: 0, y: 0, z: 0 }, cima = { x: 0, y: 1, z: 0 };
const conta = {}; for (let i = 0; i < 5; i++) { A.mudaGore(visita, i); visita.gotas = []; S.jato(dim, o, cima, 40, 8); S.jorra(dim, o, cima, 7, 34); S.poca(dim, o, 0.9); conta[A.GORE[i].id] = visita.gotas.map(([n, v]) => n.split(":")[1] + " " + v).join(", ") || "nada"; }
assert.equal(conta.off, "nada"); assert(!/poca/.test(conta.light) && /poca/.test(conta.medium) && /jorro/.test(conta.extreme) && !/jorro/.test(conta.heavy)); for (const k in conta) console.log("   " + k.padEnd(8) + conta[k]); ok("sangue por nível");
// nenhum texto sobrando ou faltando
const fonte = fs.readdirSync(path.join(D, "s")).map((f) => fs.readFileSync(path.join(D, "s", f), "utf8")).join("\n");
const falta = [...fonte.matchAll(/(?:diz|texto)\((?:\w|\.)+, "([a-z_.]+)"[,)]/g), ...fonte.matchAll(/dizCor\(\w+, "[^"]*", "([a-z_.]+)"/g)].map((m) => m[1]).filter((k) => !k.endsWith(".") && ["", "pt.", "en."].some((l) => !(`froggydude.${l}${k}` in lang.en_US)));
assert.deepEqual(falta, []); assert.equal(Object.keys(lang.en_US).length, Object.keys(lang.pt_BR).length); ok(`textos: ${usados.size} usados nas telas, nenhum faltando em nenhum idioma`);
fs.rmSync(D, { recursive: true });
