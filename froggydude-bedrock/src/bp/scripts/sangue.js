// Sangue: o jato na ferida, o jorro e a poça no chão. Cada jogador vê na quantidade que escolheu (client/ClientBloodFx do Java).
// Todo golpe que corta tira sangue de quem tem sangue, seja quem for que bateu (event/GoreEvents), cada bicho da cor dele (BloodType).
import { EntityDamageCause as Dano, MolangVariableMap } from "@minecraft/server";
import { gore } from "./ajustes.js";
import { avermelha, respinga } from "./tela.js";
import { altura, cl, dist, ehJogador, plano, soma, sub, tam, tenta, vezes } from "./util.js";

const SEM = /(skeleton|stray|bogged|parched|golem|blaze|ghast|vex|allay|armor_stand|boat|_raft|minecart|breeze|slime|magma_cube|creaking|:wither$)/;
const COR = [
  [/zombie|husk|drowned|zoglin|phantom/, 0x4b1a0c], // sangue podre
  [/creeper|spider|silverfish/, 0x4e8a1e], [/:bee$/, 0xc4a41a], [/ender|shulker/, 0x6b1c92], [/warden/, 0x10868c], [/glow_squid/, 0x2cd6c4], [/squid/, 0x121518],
].map(([r, c]) => [r, [(c >> 16) / 255, ((c >> 8) & 255) / 255, (c & 255) / 255]]);
const VERMELHO = [0.557, 0.039, 0.039];
export const corDe = (tipo) => COR.find(([r]) => r.test(tipo))?.[1] ?? VERMELHO;
export const sangra = (e) => !SEM.test(e.typeId);

/**
 * A cor que fica na boca dele (BloodType.residue), pelo número: a do sangue de quem sangra; de quem não sangra, o que ele é feito.
 * As cores estão no tools/build.py (BOCAS), na mesma ordem.
 */
const NA_BOCA = [
  [/zombie|husk|drowned|zoglin|phantom/, 1], [/creeper|spider|silverfish/, 2], [/ender|shulker/, 3], [/iron_golem|snow_golem|skeleton|stray|bogged|ghast/, 4],
  [/blaze|magma/, 5], [/slime/, 6],
];
export const corNaBoca = (tipo) => NA_BOCA.find(([r]) => r.test(tipo))?.[1] ?? 0;

const quemVe = (dim, onde) => tenta(() => dim.getPlayers({ location: onde, maxDistance: 64 }), []) ?? [];
function solta(p, nome, onde, v) {
  const m = new MolangVariableMap();
  for (const k in v) m.setFloat("variable." + k, v[k]);
  tenta(() => p.spawnParticle(nome, onde, m));
}
/** n = quantas gotas no Pesado (o padrão); forca em blocos por segundo (a do Java x 20); tamanho 1 = a gota normal. */
export function jato(dim, onde, dir, n, forca, tamanho = 1, cor = VERMELHO) {
  for (const p of quemVe(dim, onde)) {
    const g = gore(p), q = Math.min(g.jorra ? 120 : 70, Math.round(n * g.quanto));
    if (q <= 0) continue;
    solta(p, "froggydude:sangue", onde, { n: q, forca, tam: tamanho, dx: dir.x, dy: dir.y, dz: dir.z, r: cor[0], g: cor[1], b: cor[2] });
    // no Extremo o golpe forte também jorra um instante (ClientBloodFx.spray)
    if (g.jorra && n >= 28 && forca >= 5) jorro(p, onde, dir, forca * 0.9, 5 + n / 16, cor);
  }
}
const jorro = (p, onde, dir, forca, ticks, cor = VERMELHO) =>
  solta(p, "froggydude:jorro", onde, { dura: ticks / 20, forca, dx: dir.x, dy: dir.y, dz: dir.z, r: cor[0], g: cor[1], b: cor[2] });
/** O toco jorrando (BloodFx.streamAt): contínuo no Extremo; nos outros, o mesmo jato em gotas. */
export function jorra(dim, onde, dir, forca, ticks) {
  for (const p of quemVe(dim, onde)) {
    const g = gore(p), n = Math.min(70, Math.round(ticks * 0.9 * g.quanto));
    if (g.jorra) jorro(p, onde, dir, forca, ticks);
    else if (n > 0) solta(p, "froggydude:sangue", onde, { n, forca: forca * 1.4, tam: 1, dx: dir.x, dy: dir.y, dz: dir.z });
  }
}
export function poca(dim, onde, raio, cor = VERMELHO) {
  const ve = quemVe(dim, onde).filter((p) => gore(p).poca);
  const chao = ve.length && tenta(() => dim.getBlockBelow({ x: onde.x, y: onde.y + 0.5, z: onde.z }, { maxDistance: 6, includePassableBlocks: false }));
  if (!chao) return;
  const em = { x: onde.x, y: chao.y + 1.01 + Math.random() * 0.02, z: onde.z };
  // no Extremo a poça é maior e dura o triplo
  for (const p of ve) solta(p, "froggydude:poca", em, { r: cor[0], g: cor[1], b: cor[2], ...(gore(p).jorra ? { raio: Math.min(2.8, raio * 1.35), vida: 135 } : { raio, vida: 45 }) });
}
/** FroggydudeEntity.spawnBlood: no jogador, o jato sai mais perto do sapo e por cima dele, pra não tapar a vista. */
export function fere(sapo, alvo, quanto) {
  if (!sangra(alvo)) return;
  const cor = corDe(alvo.typeId);
  const de = soma(alvo.location, { x: 0, y: altura(alvo) * 0.5, z: 0 });
  const ate = soma(sapo.e.location, { x: 0, y: 0.88, z: 0 });
  const jog = ehJogador(alvo);
  const onde = soma(de, vezes(sub(ate, de), jog ? 0.8 : 0.55));
  const d = jog ? sub(ate, de) : sub(de, ate);
  const l = Math.max(1e-3, plano(d));
  jato(sapo.dim, onde, { x: d.x / l, y: 1.4, z: d.z / l }, quanto * (jog ? 2 : 3), 2.4 + quanto * 0.18, 1, cor);
  if (sapo.idade % 3 === 0 || quanto > 4) poca(sapo.dim, alvo.location, 0.35 + quanto * 0.05, cor);
  sapo.suja(quanto * 0.02);
  if (jog && quanto >= 2) {
    respinga(alvo, quanto * 0.3);
    avermelha(alvo, 0.02 + quanto * 0.006);
  }
}

// ---------------------------------------------------------------- todo golpe que corta (GoreEvents)

/** Fogo, água, frio, raio, veneno, fome, aperto e /kill não sangram; queda, só a feia. */
const SECO = new Set([
  Dano.fire, Dano.fireTick, Dano.lava, Dano.magma, Dano.campfire, Dano.soulCampfire, Dano.drowning, Dano.freezing, Dano.lightning, Dano.magic, Dano.wither, Dano.starve,
  Dano.void, Dano.suffocation, Dano.selfDestruct, Dano.override, Dano.temperature,
]);
const corta = (causa, quanto) => !SECO.has(causa) && quanto >= (causa === Dano.fall ? 4 : causa === Dano.none ? 2 : 0.5);
/** Onde acertou e pra que lado foi o golpe. Sem ninguém batendo (queda, espinho), sai de baixo pra cima. */
function ferida(e, fonte) {
  const h = altura(e), meio = soma(e.location, { x: 0, y: h * 0.6, z: 0 }), quem = fonte.damagingEntity, tiro = fonte.damagingProjectile;
  const de = tenta(() => tiro?.location) ?? (quem && quem.id !== e.id ? tenta(() => (fonte.cause === Dano.entityAttack ? quem.getHeadLocation() : quem.location)) : undefined);
  const d = de && sub(meio, de), l = d ? tam(d) : 0;
  if (l < 0.02) return { onde: soma(e.location, { x: 0, y: 0.2, z: 0 }), d: { x: 0, y: 1, z: 0 } };
  return { onde: soma(meio, vezes(d, -Math.min(cl(h * 0.22, 0.2, 0.8), l) / l)), d: vezes(d, 1 / l) };
}
let quando = 0, quantos = 0;
/** Alguém (menos ele, que cuida do próprio sangue) acertou alguém. */
export function golpe(e, fonte, dano, agora) {
  if (!corta(fonte.cause, dano) || !sangra(e)) return;
  if (agora !== quando) (quando = agora), (quantos = 0);
  if (++quantos > 6) return; // fazenda de mob, explosão no meio de um rebanho: o celular agradece
  const { onde, d } = ferida(e, fonte), cor = corDe(e.typeId), quem = fonte.damagingEntity, q = Math.min(dano, 20), n = 5 + q * 3.2, forca = 2.8 + q * 0.44;
  // sai pelo outro lado, subindo, e um pouco volta em quem bateu
  jato(e.dimension, onde, { x: d.x * 0.8, y: d.y * 0.8 + 0.55, z: d.z * 0.8 }, n, forca, 1, cor);
  if (quem) jato(e.dimension, onde, { x: -d.x * 0.6, y: 0.45, z: -d.z * 0.6 }, n / 3, forca * 0.7, 0.8, cor);
  poca(e.dimension, e.location, 0.25 + q * 0.05, cor);
  if (q >= 4) for (const p of quemVe(e.dimension, onde)) if (gore(p).jorra) jorro(p, onde, { x: d.x, y: Math.max(d.y, 0) + 0.6, z: d.z }, 4 + q * 0.4, 6 + q, cor);
  if (!quem || cor !== VERMELHO) return; // na tela, só sangue vermelho (os desenhos já vêm pintados)
  if (ehJogador(quem) && dist(quem.getHeadLocation(), onde) < 3.6) respinga(quem, q, 1);
  else if (ehJogador(e) && q >= 1) respinga(e, q * 0.6);
}
/** Morreu de golpe: estoura, com poça grande. */
export function morte(e, fonte) {
  if (!corta(fonte.cause, 4) || !sangra(e)) return;
  const h = altura(e), size = Math.min(1, (h * 0.7) / 1.8), cor = corDe(e.typeId), { d } = ferida(e, fonte);
  estoura(e.dimension, soma(e.location, { x: 0, y: h * 0.5, z: 0 }), soma(d, { x: 0, y: 0.8, z: 0 }), 18 + 40 * size, 5 + 3 * size, cor);
}
/** ClientBloodFx.burst: o jato forte, os nacos maiores, o que despenca, a poça; e quem está colado leva na cara. */
export function estoura(dim, onde, dir, n, forca, cor = VERMELHO) {
  jato(dim, onde, dir, n * 1.6, forca, 1, cor);
  jato(dim, onde, dir, Math.max(1, n / 5), forca * 0.8, 2.2, cor);
  jato(dim, onde, { x: 0, y: -1, z: 0 }, Math.max(1, n * 0.4), 1.6, 0.8, cor);
  poca(dim, onde, Math.min(2.8, 0.9 + n * 0.02), cor);
  if (cor === VERMELHO) naCara(dim, onde);
}
/** Estourou a menos de 3,2 blocos dos olhos de alguém. */
export function naCara(dim, onde) {
  for (const p of quemVe(dim, onde)) if (dist(p.getHeadLocation(), onde) < 3.2) respinga(p, 8);
}
