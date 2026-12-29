// Contas de vetor e coisinhas usadas em todo lugar.
export const soma = (a, b) => ({ x: a.x + b.x, y: a.y + b.y, z: a.z + b.z });
export const sub = (a, b) => ({ x: a.x - b.x, y: a.y - b.y, z: a.z - b.z });
export const vezes = (a, k) => ({ x: a.x * k, y: a.y * k, z: a.z * k });
export const tam = (a) => Math.hypot(a.x, a.y, a.z);
export const plano = (a) => Math.hypot(a.x, a.z);
export const dist = (a, b) => Math.hypot(a.x - b.x, a.y - b.y, a.z - b.z);
export const cl = (v, a, b) => Math.max(a, Math.min(b, v));
export const chance = (p) => Math.random() < p;
export const inteiro = (n) => Math.floor(Math.random() * n);
export const entre = (a, b) => a + Math.random() * (b - a);
export const sorteia = (l) => l[inteiro(l.length)];

/** A direção horizontal de a até b, com tamanho 1 (se estão no mesmo lugar, o que vier em "senao"). */
export function rumo(a, b, senao = { x: 0, y: 0, z: 1 }) {
  const d = { x: b.x - a.x, y: 0, z: b.z - a.z };
  const l = plano(d);
  return l < 1e-3 ? senao : { x: d.x / l, y: 0, z: d.z / l };
}
/** O giro (yaw) de quem olha nessa direção. */
export const giro = (d) => (Math.atan2(-d.x, d.z) * 180) / Math.PI;

/** Roda sem derrubar o resto se a entidade sumiu no meio (morreu, saiu do mundo, chunk descarregou). */
export function tenta(f, senao) {
  try {
    return f();
  } catch {
    return senao;
  }
}
export const vida = (e) => tenta(() => e.getComponent("minecraft:health")?.currentValue, 0) ?? 0;
export const vidaMax = (e) => tenta(() => e.getComponent("minecraft:health")?.effectiveMax, 20) ?? 20;
export const vivo = (e) => !!e && tenta(() => e.isValid, false) && vida(e) > 0;
export const ehJogador = (e) => e?.typeId === "minecraft:player";
export const altura = (e) => (ehJogador(e) ? 1.8 : tenta(() => Math.max(0.4, e.getHeadLocation().y - e.location.y), 1.2) * 1.1);
export const peito = (e) => ({ x: e.location.x, y: e.location.y + altura(e) * 0.6, z: e.location.z });

/** Dá pra ver b estando em a? (blocos no meio tapam; planta, vidro fino e água não) */
export function ve(dim, a, b) {
  const d = sub(b, a);
  const l = tam(d);
  if (l < 0.6) return true;
  const hit = tenta(() => dim.getBlockFromRay(a, vezes(d, 1 / l), { maxDistance: l - 0.3, includePassableBlocks: false, includeLiquidBlocks: false }));
  return !hit;
}
/** Onde o raio bateu, no mundo. O jogo devolve só a fração: no topo de um bloco cheio vem 0 no lugar de 1 (medido no servidor). */
export function bateu(r) {
  const f = r.faceLocation, um = (v, lado) => (r.face === lado && v < 1e-4 ? 1 : v);
  return { x: r.block.x + um(f.x, "East"), y: r.block.y + um(f.y, "Up"), z: r.block.z + um(f.z, "South") };
}
/** Este bloco deixa passar gente? */
export const vazado = (b) => !!b && (b.isAir || b.isLiquid || PASSA.test(b.typeId));
/** O bloco deste lugar deixa passar gente? */
export const livre = (dim, p) => vazado(tenta(() => dim.getBlock({ x: Math.floor(p.x), y: Math.floor(p.y), z: Math.floor(p.z) })));
const PASSA = /(grass$|fern|flower|sapling|torch|snow_layer|vine|button|lever|carpet|rail|bush|kelp|seagrass|sugar_cane|poppy|dandelion|tulip|rose|orchid|allium|bluet|daisy|cornflower|lily|mushroom$|web$|sign|banner|pressure_plate|tripwire|leaf_litter|petals)/;
/**
 * Tem céu aberto em cima? A conta do Java (Level.canSeeSky): a luz do céu no bloco acima dos pés é a máxima. O getTopmostBlock
 * do Bedrock pula as folhas ("o mais alto é o chão"): com ele, debaixo de uma árvore ele dava o pulo do céu. E aqui a luz do céu cai com a
 * hora e a chuva (15 de dia, 4 de noite, 12 chovendo; no Java não): a máxima é a que está lá no alto, na mesma hora.
 */
export const ceu = (dim, p) => tenta(() => {
  const x = Math.floor(p.x), z = Math.floor(p.z), alto = dim.getSkyLightLevel({ x, y: dim.heightRange.max - 1, z });
  return alto > 0 && dim.getSkyLightLevel({ x, y: Math.floor(p.y + 0.01) + 1, z }) >= alto;
}, false);
