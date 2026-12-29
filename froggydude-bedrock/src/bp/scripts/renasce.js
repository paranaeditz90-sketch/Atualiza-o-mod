// O renascer com a língua (entity/Revive, client/pieces/ReviveScene e Piece do Java): em vez de morrer ele se despedaça, fica parado
// 5 a 10 s, a cabeça ergue a testa e a língua puxa pedaço por pedaço até remontar; aí um mortal pra trás (ou, com teto baixo, sacode a
// cabeça de raiva) e ele volta com metade da vida. A física e o caminho da língua são as contas do Java, rodadas aqui a cada tick; o
// cliente só anda de um tick pro outro (tools/pecas.py).
import { world, EntityDamageCause } from "@minecraft/server";
import { PECAS } from "./gerado.js";
import { toca } from "./som.js";
import { jato, poca } from "./sangue.js";
import { mostra, some } from "./ajustes.js";
import { bateu, cl, giro, inteiro, livre, rumo, tenta } from "./util.js";

// ---------------------------------------------------------------- entity/Revive.java (ticks e blocos)
const CHANCE = 0.35, CHANCE_BUM = 0.75, ASSENTA = 60, PARADO = [100, 200], PASSO = 84, PASSO_RAPIDO = 44, VEZES = 5;
const MORTAL = 35, SACODE = 62, VIRA = 7, ESTALA = 18, FIM = 34;
const S = 1.05, PX = S / 16, CORPO = (28 / 16) * S, ALTO_MORTAL = 3.2;
const hora = (p) => ({ sobe: Math.round(p * 0.11), atira: Math.round(p * 0.16), pega: Math.round(p * 0.22), puxa: Math.round(p * 0.31), encaixa: Math.round(p * 0.83), pronto: Math.round(p * 0.92) });
const CONTA = "froggydude:renasceres";

// ReviveScene: a ordem das puxadas (tronco, braço, braço, perna, perna) e os números da cabeça e da mola
const ORDEM = [1, 2, 3, 4, 5], TRONCO = 1;
const TESTA = (28 * Math.PI) / 180, MIRA_MAX = (40 * Math.PI) / 180, R_LIVRE = 0.72 * S, R_VOLTA = 0.34 * S, MOLA = 420, FREIO = 26, SUB = 3, DT = 1 / (20 * SUB);

// ---------------------------------------------------------------- vetores [x,y,z] e giros [x,y,z,w] (como o JOML do Java)
export const som3 = (a, b) => [a[0] + b[0], a[1] + b[1], a[2] + b[2]];
export const men3 = (a, b) => [a[0] - b[0], a[1] - b[1], a[2] - b[2]];
export const vez3 = (a, k) => [a[0] * k, a[1] * k, a[2] * k];
export const esc3 = (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
export const cruz = (a, b) => [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]];
export const uni = (a) => {
  const l = Math.hypot(...a);
  return l < 1e-9 ? [0, 0, 0] : vez3(a, 1 / l);
};
export const qx = (a, b) => [
  a[3] * b[0] + a[0] * b[3] + a[1] * b[2] - a[2] * b[1],
  a[3] * b[1] - a[0] * b[2] + a[1] * b[3] + a[2] * b[0],
  a[3] * b[2] + a[0] * b[1] - a[1] * b[0] + a[2] * b[3],
  a[3] * b[3] - a[0] * b[0] - a[1] * b[1] - a[2] * b[2],
];
export const volta = (q) => [-q[0], -q[1], -q[2], q[3]];
export const gira = (q, v) => {
  const t = vez3(cruz(q, v), 2);
  return som3(som3(v, vez3(t, q[3])), cruz(q, t));
};
export const eixo = (ang, e) => {
  const u = uni(e), s = Math.sin(ang / 2);
  return [u[0] * s, u[1] * s, u[2] * s, Math.cos(ang / 2)];
};
export const nor = (q) => {
  const l = Math.hypot(...q);
  return q.map((v) => v / l);
};
export function slerp(a, b, k) {
  let c = a[0] * b[0] + a[1] * b[1] + a[2] * b[2] + a[3] * b[3];
  const s = c < 0 ? -1 : 1;
  c = Math.min(1, Math.abs(c));
  const an = Math.acos(c);
  if (an < 1e-4) return nor(a.map((v, i) => v + (b[i] * s - v) * k));
  const p = Math.sin((1 - k) * an) / Math.sin(an), q = (Math.sin(k * an) / Math.sin(an)) * s;
  return a.map((v, i) => v * p + b[i] * q);
}
export const macio = (k) => ((k = cl(k, 0, 1)), k * k * (3 - 2 * k));
/** passa um tico do ponto e volta */
const passa = (k) => ((k = cl(k, 0, 1) - 1), k * k * (2.8 * k + 1.8) + 1);
const enrola = (a) => a - Math.PI * 2 * Math.floor((a + Math.PI) / (Math.PI * 2));
const gauss = () => Math.sqrt(-2 * Math.log(1 - Math.random())) * Math.cos(Math.PI * 2 * Math.random());
export const dirDe = (yaw) => [-Math.sin((yaw * Math.PI) / 180), 0, Math.cos((yaw * Math.PI) / 180)];
export const girado = (yaw) => eixo(((180 - yaw) * Math.PI) / 180, [0, 1, 0]);

// ---------------------------------------------------------------- os blocos do lugar

/** A caixa de cada bloco em volta (guardada): [baixo, topo], ou nada se dá pra passar. O topo é medido por um raio (laje, neve, terra arada...). */
export class Chao {
  constructor(dim) {
    this.dim = dim;
    this.b = new Map();
  }
  caixa(x, y, z) {
    const k = `${x},${y},${z}`;
    let r = this.b.get(k);
    if (r === undefined) this.b.set(k, (r = this.mede(x, y, z)));
    return r;
  }
  mede(x, y, z) {
    const { dim } = this, b = tenta(() => dim.getBlock({ x, y, z }));
    if (!b || b.isAir || b.isLiquid || livre(dim, b.location)) return null;
    const r = tenta(() => dim.getBlockFromRay({ x: x + 0.5, y: y + 1.001, z: z + 0.5 }, { x: 0, y: -1, z: 0 }, { maxDistance: 1, includePassableBlocks: false }));
    if (!r) return null;
    const mesmo = r.block.x === x && r.block.y === y && r.block.z === z;
    return [tenta(() => b.permutation.getState("minecraft:vertical_half")) === "top" ? y + 0.5 : y, mesmo ? bateu(r).y : y + 1];
  }
  /** Tem bloco dentro desta caixa? (Level.noCollision ao contrário) */
  bate(x0, y0, z0, x1, y1, z1) {
    for (let x = Math.floor(x0); x < x1; x++) for (let z = Math.floor(z0); z < z1; z++) for (let y = Math.floor(y0); y < y1; y++) {
      const c = this.caixa(x, y, z);
      if (c && c[0] < y1 && c[1] > y0) return true;
    }
    return false;
  }
  /** A altura do chão embaixo (até 24 blocos), ou NaN se não tem ou se os pés estão dentro de um bloco. */
  embaixo(l) {
    const x = Math.floor(l.x), z = Math.floor(l.z);
    for (let i = 0, y = Math.floor(l.y); i <= 24; i++, y--) {
      const c = this.caixa(x, y, z);
      if (!c) continue;
      if (c[1] <= l.y + 1e-3) return c[1];
      if (c[0] < l.y - 1e-3) return NaN;
    }
    return NaN;
  }
}

// ---------------------------------------------------------------- um pedaço solto (client/pieces/Piece.java)
const PESO = 16, QUIQUE = 0.22, ATRITO = 0.65, PELE = 0.003;

class Peca {
  constructor(meia, pos, rot) {
    this.meia = meia;
    this.pos = pos;
    this.rot = rot;
    this.vel = [0, 0, 0];
    this.ang = [0, 0, 0];
    const [a, b, c] = meia.map((v) => Math.max(v, 0.02) * 2), m = Math.max(0.005, a * b * c);
    this.leve = 1 / m;
    this.inercia = [12 / (m * (b * b + c * c)), 12 / (m * (a * a + c * c)), 12 / (m * (a * a + b * b))];
    this.cantos = [];
    for (const x of [-1, 1]) for (const y of [-1, 1]) for (const z of [-1, 1]) this.cantos.push([x * meia[0], y * meia[1], z * meia[2]]);
    this.dorme = false;
    this.quieto = 0;
  }
  mundo(p) {
    return som3(gira(this.rot, p), this.pos);
  }
  acorda() {
    this.dorme = false;
    this.quieto = 0;
  }
  inv(v) {
    const l = gira(volta(this.rot), v);
    return gira(this.rot, [l[0] * this.inercia[0], l[1] * this.inercia[1], l[2] * this.inercia[2]]);
  }
  veloc(r) {
    return som3(cruz(this.ang, r), this.vel);
  }
  impulso(r, j) {
    this.vel = som3(this.vel, vez3(j, this.leve));
    this.ang = som3(this.ang, this.inv(cruz(r, j)));
  }
  peso(r, n) {
    return this.leve + esc3(n, cruz(this.inv(cruz(r, n)), r));
  }
  passo(chao) {
    if (this.dorme) return;
    const antes = this.cantos.map((c) => this.mundo(c));
    this.vel[1] -= PESO * DT;
    this.vel = vez3(this.vel, 0.998);
    this.ang = vez3(this.ang, 0.995);
    this.pos = som3(this.pos, vez3(this.vel, DT));
    const [x, y, z] = this.ang, [a, b, c, w] = this.rot, h = 0.5 * DT;
    this.rot = nor([a + h * (x * w + y * c - z * b), b + h * (-x * c + y * w + z * a), c + h * (x * b - y * a + z * w), w + h * (-x * a - y * b - z * c)]);
    const toques = [];
    this.cantos.forEach((c2, i) => {
      const t = toque(chao, this.mundo(c2), antes[i]);
      if (t) toques.push(t);
    });
    if (toques.length) {
      this.resolve(toques);
      const mais = [0, 0, 0], menos = [0, 0, 0];
      for (const t of toques) for (let k = 0; k < 3; k++) (mais[k] = Math.max(mais[k], t.n[k] * t.fundo)), (menos[k] = Math.min(menos[k], t.n[k] * t.fundo));
      this.pos = this.pos.map((v, k) => v + (mais[k] + menos[k]) * 0.9);
    }
    if (toques.length && esc3(this.vel, this.vel) < 0.0144 && esc3(this.ang, this.ang) < 0.2025) {
      if (++this.quieto > 18) {
        this.dorme = true;
        this.vel = [0, 0, 0];
        this.ang = [0, 0, 0];
      }
    } else this.quieto = 0;
  }
  resolve(toques) {
    for (let volta_ = 0; volta_ < 4; volta_++) for (const { p, n } of toques) {
      const r = men3(p, this.pos), vn = esc3(this.veloc(r), n);
      if (vn >= 0) continue;
      const jn = (-(1 + (vn < -2 ? QUIQUE : 0)) * vn) / this.peso(r, n);
      this.impulso(r, vez3(n, jn));
      const v = this.veloc(r), lado = som3(v, vez3(n, -esc3(v, n))), vt = Math.hypot(...lado);
      if (vt <= 1e-4) continue;
      const u = vez3(lado, 1 / vt);
      this.impulso(r, vez3(u, -Math.min(vt / this.peso(r, u), ATRITO * jn)));
    }
  }
}
/**
 * O ponto p entrou num bloco? A normal é a face por onde ele entrou (onde estava, em q); se já estava dentro, a saída mais curta. Só conta
 * face que dá pro vazio: no Java a quina perto da emenda de dois blocos era empurrada pra dentro do vizinho e o pedaço afundava no chão
 * (1 em cada 5, medido em 1000).
 */
function toque(chao, p, q) {
  const x = Math.floor(p[0]), z = Math.floor(p[2]);
  for (const dy of [0, -1]) {
    const y = Math.floor(p[1] + dy * PELE * 2);
    if (dy && y === Math.floor(p[1])) continue;
    const c = chao.caixa(x, y, z);
    if (!c || p[1] <= c[0] - PELE || p[1] >= c[1] + PELE) continue;
    const faces = [
      [q[1] >= c[1] - 1e-4, c[1] - p[1], [0, 1, 0]], [q[1] <= c[0] + 1e-4, p[1] - c[0], [0, -1, 0]], [q[0] <= x + 1e-4, p[0] - x, [-1, 0, 0]],
      [q[0] >= x + 1 - 1e-4, x + 1 - p[0], [1, 0, 0]], [q[2] <= z + 1e-4, p[2] - z, [0, 0, -1]], [q[2] >= z + 1 - 1e-4, z + 1 - p[2], [0, 0, 1]],
    ];
    const aberta = ([, , n]) => {
      const v = chao.caixa(x + n[0], y + n[1], z + n[2]);
      return !v || (n[1] ? v[0] > c[1] + PELE || v[1] < c[0] - PELE : p[1] <= v[0] || p[1] >= v[1]);
    };
    const livres = faces.filter(aberta), entrou = livres.filter((f) => f[0]);
    let melhor = null;
    for (const f of entrou.length ? entrou : livres.length ? livres : [faces[0]]) if (!melhor || f[1] < melhor[1] - 1e-4) melhor = f;
    return { p, n: melhor[2], fundo: Math.max(0, melhor[1]) };
  }
  return null;
}

// ---------------------------------------------------------------- dá pra renascer?

/** Quanto dá pra deitar pra esse lado: os pontos do corpo com chão firme e nada no caminho, mais 1 se ele cabe em pé (layScore). */
function notaDeitado(chao, e, y, yaw) {
  const d = dirDe(yaw);
  let ok = 0, n = 0;
  for (let k = -CORPO; k <= 0.6; k += 0.4, n++) {
    const x = e.x + d[0] * k, z = e.z + d[2] * k;
    if (!chao.bate(x - 0.12, y + 0.05, z - 0.12, x + 0.12, y + 0.5, z + 0.12) && chao.bate(x - 0.12, y - 0.3, z - 0.12, x + 0.12, y - 0.02, z + 0.12)) ok++;
  }
  const px = e.x + d[0] * (0.3 - CORPO), pz = e.z + d[2] * (0.3 - CORPO);
  if (!chao.bate(px - 0.29, y + 0.01, pz - 0.29, px + 0.29, y + 1.94, pz + 0.29)) ok++;
  return ok === n + 1 ? Infinity : ok;
}
/**
 * O golpe que mataria: ele vai renascer? A 1ª morte desde que apareceu sempre; depois 35% (75% se explodiu). Sem chão embaixo morre de
 * verdade. Devolve o plano da cena, ou nada. Só lê o mundo: pode rodar antes do dano entrar.
 */
export function planeja(sapo, causa) {
  const bum = causa === EntityDamageCause.entityExplosion || causa === EntityDamageCause.blockExplosion;
  if (sapo.renasceu && Math.random() >= (bum ? CHANCE_BUM : CHANCE)) return null;
  return plano(sapo, bum);
}
export function plano(sapo, bum) {
  const e = { ...sapo.e.location }, chao = new Chao(sapo.dim), y = chao.embaixo(e);
  if (Number.isNaN(y)) return null;
  const i0 = inteiro(8);
  let yaw = null, melhor = i0 * 45, nota = -1;
  for (let i = 0; i < 8; i++) {
    const g = ((i0 + i) % 8) * 45, n = notaDeitado(chao, e, y, g);
    if (n === Infinity) {
      yaw = g;
      break;
    }
    if (n > nota) (nota = n), (melhor = g);
  }
  let cabeca, pes;
  if (yaw !== null) {
    const d = dirDe(yaw);
    cabeca = [e.x + d[0] * 0.3, y, e.z + d[2] * 0.3];
    pes = [cabeca[0] - d[0] * CORPO, y, cabeca[2] - d[2] * CORPO];
  } else {
    // apertado em todo lado: os pés ficam onde ele estava e a cabeça vai pro lado mais livre
    yaw = melhor;
    const d = dirDe(yaw);
    pes = [e.x, y, e.z];
    cabeca = [e.x + d[0] * CORPO, y, e.z + d[2] * CORPO];
  }
  const d = dirDe(yaw);
  let mortal = true;
  for (let k = -0.4; k <= 1; k += 0.35) {
    const x = pes[0] + d[0] * k, z = pes[2] + d[2] * k;
    if (chao.bate(x - 0.25, y + 0.05, z - 0.25, x + 0.25, y + ALTO_MORTAL, z + 0.25)) mortal = false;
  }
  return { chao, e: [e.x, e.y, e.z], corpo: sapo.e.getRotation().y, yaw, cabeca, pes, mortal, bum, parado: PARADO[0] + inteiro(PARADO[1] - PARADO[0] + 1) };
}

// ---------------------------------------------------------------- a cena

export class Renasce {
  constructor(sapo, p) {
    this.sapo = sapo;
    this.p = p;
    this.t = -1;
    const n = world.getDynamicProperty(CONTA) ?? 0;
    world.setDynamicProperty(CONTA, n + 1);
    this.passo = n > 0 ? PASSO_RAPIDO : PASSO; // a 1ª vez de cada mundo é a longa
    this.h = hora(this.passo);
    this.puxando = ASSENTA + p.parado;
    this.levanta = this.puxando + VEZES * this.passo;
    this.dura = p.mortal ? MORTAL : SACODE;
    this.fim = this.levanta + this.dura + FIM;
    this.dir = dirDe(p.yaw);
    this.lado = [-this.dir[2], 0, this.dir[0]];
    this.deitado = qx(girado(p.yaw), eixo(-Math.PI / 2, [1, 0, 0]));
    this.pe0 = girado(p.corpo);
    this.partes = PECAS.map((m, i) => ({ i, c: vez3(m.c, PX), meia: m.h.map((v) => Math.max(0.02, v * PX)) }));
    const l = { x: p.cabeca[0], y: p.cabeca[1], z: p.cabeca[2] };
    this.lugar = l;
    this.es = [];
    for (const q of this.partes) {
      q.e = this.cria("froggydude:pedaco", l);
      q.vez = 0;
      tenta(() => q.e.setProperty("froggydude:parte", q.i));
      tenta(() => q.e.setProperty("froggydude:skin", sapo.peleAgora ?? 0));
    }
    this.corda = { e: this.cria("froggydude:corda", l), vez: 0 };
    this.explode();
    this.tick();
    tenta(() => sapo.e.setProperty("froggydude:pecas", 1));
  }
  cria(tipo, l) {
    const e = tenta(() => this.sapo.dim.spawnEntity(tipo, l, { initialRotation: 0 }));
    if (e) this.es.push(e), mostra(e);
    return e;
  }
  limpa() {
    for (const e of this.es) some(e), tenta(() => e.remove());
    this.es = [];
    tenta(() => this.sapo.e.setProperty("froggydude:pecas", 0));
  }

  // ---- onde cada pedaço estava (em pé) e onde encaixa (deitado de bruços, 2 px do chão)
  centro0(q) {
    return som3(gira(this.pe0, q.c), this.p.e);
  }
  junta(q) {
    return som3(som3(gira(this.deitado, q.c), this.p.pes), [0, 2 * PX, 0]);
  }
  /** a ponta da junta (pescoço, ombro, quadril): por onde a língua pega */
  ponta(q) {
    return som3(gira(q.rot, [0, q.meia[1], 0]), q.pos);
  }
  pontaJunta(q) {
    return som3(gira(this.deitado, [0, q.meia[1], 0]), this.junta(q));
  }

  /** O estouro: cada membro voa pro lado da junta dele, o tronco pra frente. */
  explode() {
    const { p, dir, lado } = this, cab = p.cabeca, k = p.bum;
    for (const i of ORDEM) {
      const q = this.partes[i], c0 = this.centro0(q), sg = men3(this.junta(q), cab), lat = esc3(sg, lado);
      const tronco = i === TRONCO, sinal = tronco ? (Math.random() < 0.5 ? 0.15 : -0.15) : Math.sign(lat), abre = tronco ? 0.15 : (0.55 + Math.random() * 0.6) * 1.35;
      const a = Math.atan2(dir[2], dir[0]) + sinal * abre, longe = (tronco ? 1.5 : 1.3 + Math.random() * 1.4) * (k ? 1.25 : 1);
      const sobe = (k ? 5.2 : 4.2) + Math.random() * 1.2, voo = (2 * sobe) / PESO + 0.15;
      q.fisica = new Peca(q.meia, c0, this.pe0);
      q.fisica.vel = [((cab[0] + Math.cos(a) * longe - c0[0]) / voo) * 0.75, sobe, ((cab[2] + Math.sin(a) * longe - c0[2]) / voo) * 0.75];
      const g = k ? 9 : 6;
      q.fisica.ang = [gauss() * g, gauss() * g, gauss() * g];
      q.pos = c0;
      q.rot = this.pe0;
    }
    const pescoco = som3(gira(this.pe0, [0, 24 * PX, 0]), p.e);
    this.jato(pescoco, [0, 1, 0], 48, 0.9 * 0.6 * 20);
    this.jato([p.e[0], p.e[1] + 0.8, p.e[2]], [0, 1, 0], 48, 0.8 * 0.4 * 20);
  }
  jato(o, d, n, forca, tam = 1) {
    jato(this.sapo.dim, { x: o[0], y: o[1], z: o[2] }, { x: d[0], y: d[1], z: d[2] }, n, forca, tam);
  }
  pinga(o, n) {
    this.jato(o, [0, -1, 0], n, 0.8, 0.6);
  }
  poca(o, raio) {
    poca(this.sapo.dim, { x: o[0], y: o[1], z: o[2] }, raio);
  }
  som(nome, volume, pitch) {
    toca(this.sapo.dim, this.sapo.e.location, nome, { volume, pitch });
  }

  tick() {
    const t = ++this.t, { sapo, p } = this;
    if (t < this.levanta) this.pedacos(t);
    // o corpo inteiro assume com os pedaços ainda no lugar, e eles somem no tick seguinte: nunca fica um quadro sem nada
    if (t === this.levanta + 1) tenta(() => sapo.e.setProperty("froggydude:pecas", 0));
    if (t === this.levanta + 2) this.limpa();
    // 3 ticks antes: a mistura das poses acaba escondida (deitado de bruços, igual aos pedaços)
    sapo.pose(t < this.levanta - 3 ? "revive_lie" : p.mortal ? "revive_flip" : "revive_shake");
    if (t >= this.puxando && t < this.levanta) {
      const s = (t - this.puxando) % this.passo;
      if (s === this.h.atira) this.som("froggydude.tongue", 0.9, 1.1);
      if (s === this.h.encaixa + 2) {
        this.som("froggydude.feast_squish", 1, 0.8);
        this.som("froggydude.crack", 0.6, 1.3);
      }
    }
    if (t === this.levanta + (p.mortal ? 10 : 8)) this.som("froggydude.leap", 0.8, 0.9);
    if (p.mortal && t === this.levanta + 26) this.som("froggydude.sky_land", 0.9, 1);
    if (t === this.levanta + this.dura + VIRA) {
      const perto = sapo.dim.getPlayers({ location: sapo.e.location, maxDistance: 64, closest: 1 })[0];
      if (perto) this.olha = giro(rumo(sapo.e.location, perto.location));
    }
    if (t === this.levanta + this.dura + ESTALA + 4) this.som("froggydude.crack", 1, 0.8);
    this.segura();
    return t >= this.fim;
  }
  /** Parado no lugar dos pés, virado pra onde o corpo deita (ninguém empurra ele no meio da cena). */
  segura() {
    const [x, y, z] = this.p.pes, { e } = this.sapo, l = e.location, yaw = this.olha ?? this.p.yaw;
    if (Math.hypot(l.x - x, l.y - y, l.z - z) > 0.02 || Math.abs(((e.getRotation().y - yaw + 540) % 360) - 180) > 1) {
      e.clearVelocity();
      e.teleport({ x, y, z }, { rotation: { x: 0, y: yaw } });
    }
  }

  // ---------------------------------------------------------------- os pedaços e a língua, tick a tick

  pedacos(t) {
    const { h, passo, puxando } = this, vez = t < puxando ? -1 : Math.min(VEZES - 1, Math.floor((t - puxando) / passo)), s = vez < 0 ? -1 : t - puxando - vez * passo;
    if (s === 0) this.p.chao.b.clear(); // o terreno pode ter mudado enquanto ele esperava
    ORDEM.forEach((i, k) => {
      const q = this.partes[i], ativo = k === vez;
      if (q.preso) return;
      if (ativo && s >= h.encaixa) return this.encaixa(q, s);
      const f = q.fisica;
      if (t > 0) {
        if (ativo && s === h.pega) this.pega(q);
        if (ativo && s === h.puxa) this.caminho(q);
        for (let sub = 0; sub < SUB; sub++) {
          if (ativo && s >= h.puxa) this.mola(q, (s - h.puxa + sub / SUB) / (h.encaixa - h.puxa));
          f.passo(this.p.chao);
        }
      }
      q.pos = f.pos;
      q.rot = f.rot;
      if (t < puxando && Math.hypot(...f.vel) > 2.5 && inteiro(3) === 0) this.pinga(f.pos, 1);
      if (f.dorme && !q.poca && t < puxando) {
        q.poca = true;
        this.poca(f.pos, 0.45);
      }
      if (ativo && s >= h.puxa && t % 4 === 0) this.pinga(som3(f.pos, [0, -0.1, 0]), 1);
    });
    if (t === 18) this.poca(this.p.cabeca, 0.6);
    this.cabeca(t, vez, s);
    this.lingua(vez, s);
    for (const q of this.partes) this.manda(q);
  }
  /** A língua pega: tranco pra cima e pra cabeça. */
  pega(q) {
    const f = q.fisica, m = 1 / f.leve, c = this.p.cabeca, u = uni([c[0] - f.pos[0], 0, c[2] - f.pos[2]]);
    f.acorda();
    f.impulso(gira(f.rot, [0, q.meia[1], 0]), [u[0] * 0.8 * m, 1.6 * m, u[2] * 0.8 * m]);
    this.pinga(som3(f.pos, [0, 0.1, 0]), 2);
  }
  /** O caminho da mão: vem pra perto, dá a volta na cabeça pelo lado da junta e entra por trás. */
  caminho(q) {
    const { dir, lado } = this, c = this.p.cabeca, g0 = this.ponta(q), sg = this.pontaJunta(q);
    q.mirou = [q.pos[0], q.pos[2]];
    const base = Math.atan2(dir[2], dir[0]), r0 = Math.hypot(g0[0] - c[0], g0[2] - c[2]), d0 = enrola(Math.atan2(g0[2] - c[2], g0[0] - c[0]) - base);
    const sinal = Math.sign(esc3(men3(q.i === TRONCO ? g0 : sg, c), lado)) || 1;
    const pre = [sg[0] - dir[0] * 0.55 * S + lado[0] * sinal * 0.1, sg[2] - dir[2] * 0.55 * S + lado[2] * sinal * 0.1];
    const rp = Math.hypot(pre[0] - c[0], pre[1] - c[2]);
    let dp = enrola(Math.atan2(pre[1] - c[2], pre[0] - c[0]) - base);
    if (sinal > 0 && dp < 0) dp += Math.PI * 2;
    if (sinal < 0 && dp > 0) dp -= Math.PI * 2;
    const rc = Math.min(r0, R_LIVRE), d1 = d0 + (dp - d0) * 0.12, pol = (r, d) => [c[0] + r * Math.cos(base + d), c[2] + r * Math.sin(base + d)];
    const v = [[g0[0], g0[2]]];
    for (let i = 1; i <= 10; i++) v.push(pol(r0 + (rc - r0) * macio(i / 10), d0 + (dp - d0) * 0.12 * (i / 10)));
    for (let i = 1; i <= 28; i++) v.push(pol(rc + (rp - rc) * macio(i / 28) ** 2, d1 + (dp - d1) * macio(i / 28)));
    for (let i = 1; i <= 8; i++) v.push([pre[0] + (sg[0] - pre[0]) * (i / 8), pre[1] + (sg[2] - pre[1]) * (i / 8)]);
    q.via = v;
    q.soma = v.map(() => 0);
    for (let i = 1; i < v.length; i++) q.soma[i] = q.soma[i - 1] + Math.hypot(v[i][0] - v[i - 1][0], v[i][1] - v[i - 1][1]);
  }
  /** A mola na ponta da junta, puxando pra mão no caminho (devagar e depois rápido), com dois trancos pra cima. */
  mola(q, u) {
    u = cl(u, 0, 1);
    const { via, soma } = q, n = via.length, onde = soma[n - 1] * (0.06 * u + 0.94 * u ** 1.9);
    let i = 0;
    while (i < n - 2 && soma[i + 1] < onde) i++;
    const k = cl((onde - soma[i]) / Math.max(1e-9, soma[i + 1] - soma[i]), 0, 1);
    let y = this.p.cabeca[1] + 0.12;
    for (const c of [0.32, 0.62]) if (Math.abs(u - c) < 0.06) y += 0.42 * Math.sin(((u - c + 0.06) / 0.12) * Math.PI);
    const alvo = [via[i][0] + (via[i + 1][0] - via[i][0]) * k, y, via[i][1] + (via[i + 1][1] - via[i][1]) * k];
    const f = q.fisica, r = gira(f.rot, [0, q.meia[1], 0]), a = men3(vez3(men3(alvo, som3(r, f.pos)), MOLA), vez3(f.veloc(r), FREIO));
    f.acorda();
    f.impulso(r, vez3(a, DT / f.leve));
  }
  /** O encaixe: da pose de agora até a junta; o giro passa um tico e volta. */
  encaixa(q, s) {
    const { h } = this;
    if (s === h.encaixa) q.de = { pos: q.pos, rot: q.rot };
    const k = Math.min(1, (s - h.encaixa + 1) / Math.max(1, h.pronto - h.encaixa)), c = this.junta(q), e = 1 - (1 - k) ** 3;
    q.pos = q.de.pos.map((v, i) => v + (c[i] - v) * e);
    let d = qx(this.deitado, volta(q.de.rot));
    if (d[3] < 0) d = d.map((v) => -v); // pelo lado mais curto
    const an = 2 * Math.acos(Math.min(1, d[3]));
    q.rot = an < 1e-4 ? this.deitado : qx(eixo(an * passa(k), d), q.de.rot);
    if (k < 1) return;
    q.preso = true;
    q.rot = this.deitado;
    this.jato(som3(this.pontaJunta(q), [0, 0.05, 0]), [0, 1, 0], 22, 0.6 * 0.5 * 20);
  }

  // ---- a cabeça: o voo até o lugar dela, a mira e a testa erguida
  cabeca(t, vez, s) {
    const q = this.partes[0], c = this.junta(q), { h, dir, lado } = this;
    if (t < 18) {
      const k = t / 18, e = 1 - (1 - k) ** 2, de = this.centro0(q);
      q.pos = de.map((v, i) => v + (c[i] - v) * e);
      q.pos[1] += 1.3 * Math.sin(Math.PI * k);
      q.rot = qx(eixo((1 - e) * Math.PI * 2, lado), slerp(this.pe0, this.deitado, e));
      return;
    }
    q.pos = c;
    q.rot = this.deitado;
    // tremidinha antes da primeira puxada (tá viva)
    if (t > this.puxando - 14 && t < this.puxando - 6) {
      const k = (t - (this.puxando - 14)) / 8;
      q.rot = qx(eixo(0.09 * Math.sin(k * Math.PI * 6) * (1 - k), [0, 1, 0]), q.rot);
    }
    if (vez < 0) return;
    const alvo = this.partes[ORDEM[vez]], [ax, az] = s >= h.puxa ? alvo.mirou : [alvo.pos[0], alvo.pos[2]];
    let quer = enrola(Math.atan2(az - c[2], ax - c[0]) - Math.atan2(dir[2], dir[0]));
    if (vez > 0) quer = cl(quer, -MIRA_MAX, MIRA_MAX); // com o tronco preso, só até 40 graus no pescoço
    const mira = quer * Math.min(macio(s / Math.max(1, h.sobe)), 1 - macio((s - h.pronto) / Math.max(1, this.passo - h.pronto)));
    const testa = TESTA * Math.min(macio((s - h.sobe) / Math.max(1, h.atira - h.sobe)), 1 - macio((s - h.encaixa - 2) / Math.max(1, h.pronto - h.encaixa - 2)));
    this.emVolta(q, eixo(-mira, [0, 1, 0]), vez === 0 ? c : this.naCabeca(0, 24, 0));
    const lateral = gira(q.rot, [1, 0, 0]), pivo = vez === 0 ? this.naCabeca(0, 24, -4) : this.naCabeca(0, 24, 0), cima = gira(q.rot, [0, 1, 0]);
    let g = eixo(testa, lateral);
    if (gira(g, cima)[1] < cima[1]) g = eixo(-testa, lateral);
    this.emVolta(q, g, pivo);
  }
  emVolta(q, g, pivo) {
    q.pos = som3(gira(g, men3(q.pos, pivo)), pivo);
    q.rot = qx(g, q.rot);
  }
  /** Um ponto da cabeça (px do modelo) no mundo. */
  naCabeca(x, y, z) {
    const q = this.partes[0];
    return som3(gira(q.rot, men3(vez3([x, y, z], PX), q.c)), q.pos);
  }

  // ---- a língua (drawTongue + rope): sai de baixo da testa, enrola na cabeça se o pedaço está do lado ou atrás
  lingua(vez, s) {
    const { h, corda } = this;
    let fr = 0, wv = 0, lf = 0;
    if (vez >= 0 && s >= h.atira) {
      const meio = (h.pronto - h.encaixa) * 0.5;
      if (s < h.pega) {
        const k = (s - h.atira) / Math.max(1, h.pega - h.atira);
        fr = 1 - (1 - k) ** 2;
        wv = 0.09 * (1 - k);
        lf = 0.18 * Math.sin(Math.PI * k);
      } else if (s < h.encaixa + meio) (fr = 1), (wv = s < h.puxa ? 0.03 : 0.006);
      else fr = Math.max(0, 1 - ((s - h.encaixa - meio) / 5) ** 2);
    }
    if (fr <= 0) {
      if (this.solta) return;
      this.solta = true;
      return this.poe(corda, { fr: 0 });
    }
    const c = this.p.cabeca, q = this.partes[0], testa = this.naCabeca(0, 32, -4);
    let topo = gira(q.rot, [0, 1, 0]);
    topo = Math.hypot(topo[0], topo[2]) < 1e-3 ? this.dir : uni([topo[0], 0, topo[2]]);
    const e = [testa[0] - topo[0] * 0.05 - c[0], 0.05, testa[2] - topo[2] * 0.05 - c[2]], g = men3(this.ponta(this.partes[ORDEM[vez]]), c);
    const th = Math.atan2(topo[2], topo[0]), rg = Math.hypot(g[0], g[2]);
    let sp = 0;
    if (rg > R_VOLTA * 1.02 && g[0] * Math.cos(th) + g[2] * Math.sin(th) < R_VOLTA) {
      const tg = Math.atan2(g[2], g[0]), lado = enrola(tg - th) > 0 ? 1 : -1;
      sp = enrola(tg - lado * Math.acos(Math.min(1, R_VOLTA / rg)) - th);
      if (lado > 0 && sp < 0) sp += Math.PI * 2;
      if (lado < 0 && sp > 0) sp -= Math.PI * 2;
    }
    const G = 180 / Math.PI;
    let graus = th * G;
    if (!this.solta && this.th !== undefined) graus += 360 * Math.round((this.th - graus) / 360); // sem dar a volta no meio
    this.th = graus;
    this.solta = false;
    this.poe(corda, { ex: e[0], ey: e[1], ez: e[2], th: graus, sp: cl(sp * G, -360, 360), gx: g[0], gy: g[1], gz: g[2], fr: cl(fr, 0, 1), wv, lf });
  }

  manda(q) {
    manda(q, this.p.cabeca);
  }
  poe(quem, v) {
    poe(quem, v);
  }
}

// ---------------------------------------------------------------- pro cliente: só o que mudou, e o número da vez pra ele saber que é um tick novo

function poe(quem, v) {
  tenta(() => {
    for (const k in v) quem.e.setProperty("froggydude:" + k, /^[eg]?[xyz]$/.test(k) ? cl(v[k], -24, 24) : v[k]);
    quem.e.setProperty("froggydude:vez", (quem.vez = (quem.vez + 1) % 8));
  });
}
/** Um pedaço no lugar: q = { e, pos, rot, vez }, c = onde a entidade dele está parada. */
export function manda(q, c) {
  const r = q.rot;
  // meia-volta em y: do mundo pro espaço do osso (tools/pecas.py)
  let g = [r[2], r[3], -r[0], -r[1]];
  if (q.foi && g[0] * q.foi[3] + g[1] * q.foi[4] + g[2] * q.foi[5] + g[3] * q.foi[6] < 0) g = g.map((v) => -v);
  const v = [q.pos[0] - c[0], q.pos[1] - c[1], q.pos[2] - c[2], ...g];
  if (q.foi && v.every((x, i) => Math.abs(x - q.foi[i]) < 5e-4)) return;
  q.foi = v;
  poe(q, { x: v[0], y: v[1], z: v[2], qx: cl(v[3], -1, 1), qy: cl(v[4], -1, 1), qz: cl(v[5], -1, 1), qw: cl(v[6], -1, 1) });
}
