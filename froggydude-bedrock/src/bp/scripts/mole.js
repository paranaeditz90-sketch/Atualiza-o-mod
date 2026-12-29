// O corpo mole (entity/Ragdoll.java e client/pieces/RagdollScene.java): levou um tiro ou se soltaram dele, ele voa solto, quica, rola e
// fica caído torto. As juntas são pontos com inércia ligados por varetas do tamanho dos ossos; o tronco é rígido; o pescoço, a coxa e o
// joelho têm limite de gente; cada ponto bate nos blocos. As contas são as do Java, rodadas aqui a cada tick; o cliente só desenha as
// oito partes de um tick pro outro (tools/pecas.py). Ele mesmo (invisível) voa de verdade no jogo e o corpo segue.
import { MOLE } from "./gerado.js";
import { Chao, eixo, gira, girado, macio, manda, nor, qx, slerp, volta } from "./renasce.js";
import { toca } from "./som.js";
import { cl, dist, ehJogador, giro, rumo, tenta, ve, vivo } from "./util.js";

// (no Java são 4 passos de 6 voltas por tick, 8 ms no motor do Bedrock; assim cai o mesmo tombo com um quinto da conta)
const PX = 1.05 / 16, SUB = 2, ITER = 3, H = 1 / SUB, GRAV = 0.08 * H * H, AR_H = 0.91 ** H, AR_V = 0.98 ** H, ATRITO = 0.3, QUIQUE = 0.2;
const G = Math.PI / 180;
const HIP_D = 0, HIP_E = 1, OMB_D = 2, OMB_E = 3, PESC = 4, FC = 5, CB = 9, MAO_D = 10, MAO_E = 11, JOE_D = 12, JOE_E = 13, PE_D = 14, PE_E = 15, N = 16;
const TRONCO = 9; // as 9 primeiras juntas são dele
const RAIO = [2, 2, 2, 2, 1.5, 1.2, 1.2, 1.2, 1.2, 4.2, 2, 2, 2, 2, 2, 2].map((r) => r * PX);
const LEVE = [0.5, 0.5, 0.5, 0.5, 0.5, 0.5, 0.5, 0.5, 0.5, 1, 1.2, 1.2, 1, 1, 1, 1];
const VARAS = [[PESC, CB], [OMB_D, MAO_D], [OMB_E, MAO_E], [HIP_D, JOE_D], [JOE_D, PE_D], [HIP_E, JOE_E], [JOE_E, PE_E]];
const R0 = MOLE.juntas, CENTRO = [0, 1, 2].map((k) => R0.slice(0, TRONCO).reduce((s, p) => s + p[k], 0) / TRONCO);
const NO_TRONCO = R0.slice(0, TRONCO).map((p) => p.map((v, k) => (v - CENTRO[k]) * PX));
const TAM = VARAS.map(([a, b]) => Math.hypot(...R0[a].map((v, k) => v - R0[b][k])) * PX);
const LADO_D = Math.sign(R0[HIP_D][0] - R0[HIP_E][0]) || 1;
const PESO = LEVE.map((l) => 1 / l), TOTAL = PESO.reduce((a, b) => a + b, 0), MEIO_Y = (R0.reduce((s, p, i) => s + p[1] * PESO[i], 0) / TOTAL) * PX;
/** Mais longe que isto do meio do tronco (ao quadrado), não tem como estar dentro dele. */
const PERTO2 = (9 * PX) ** 2;
const CONE = Math.cos(70 * G), CONE_S = Math.sin(70 * G), CIMA = [0, 1, 0], BAIXO = [0, -1, 0];
/** Cada parte desenhada: o número dela no pedaço (pecas.TODAS), a junta em que prende, a da outra ponta e, na canela, a de cima. */
const PARTES = [{ p: 1 }, { p: 0, de: PESC, ate: CB, eixo: CIMA }, { p: 2, de: OMB_D, ate: MAO_D, eixo: BAIXO }, { p: 3, de: OMB_E, ate: MAO_E, eixo: BAIXO },
  { p: 6, de: HIP_D, ate: JOE_D, eixo: BAIXO }, { p: 7, de: JOE_D, ate: PE_D, eixo: BAIXO, pai: 4 }, { p: 8, de: HIP_E, ate: JOE_E, eixo: BAIXO }, { p: 9, de: JOE_E, ate: PE_E, eixo: BAIXO, pai: 6 }];

/** O giro mais curto que leva a direção a na b (as duas de tamanho 1). */
function arco(a, b) {
  const d = a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
  if (d < -0.99999) return Math.abs(a[0]) < 0.9 ? eixo(Math.PI, [0, -a[2], a[1]]) : eixo(Math.PI, [a[2], 0, -a[0]]);
  return nor([a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0], 1 + d]);
}
/** A pose de uma parte presa no pai: o giro do pai vezes o giro mais curto do eixo de descanso até o de agora. */
function membro(pai, ax, d) {
  const l = Math.hypot(...d);
  return l < 1e-5 ? pai : qx(pai, arco(ax, gira(volta(pai), d.map((v) => v / l))));
}

/** Só a física: dá pra rodar sem o jogo (tools/teste/mole.mjs). `sorte` = números de 0 a 1. */
export class Corpo {
  constructor(yaw, dir, forca, sobe, sorte = Math.random) {
    this.x = new Float64Array(N * 3);
    this.a = new Float64Array(N * 3); // onde estava no passo anterior
    this.v0 = new Float64Array(N * 3);
    this.n = new Float64Array(N * 3);
    this.toca = new Uint8Array(N);
    this.bate = new Float64Array(N);
    this.q = girado(yaw);
    this.quieto = 0;
    this.dorme = false;
    const w = (sorte() - 0.5) * 0.3 * H; // um tico de giro de lado: nunca cai igual
    for (let i = 0; i < N; i++) {
      const p = gira(this.q, R0[i].map((v) => v * PX)), h = R0[i][1] * PX - MEIO_Y, roda = 0.28 + 0.08 * sorte();
      p[1] += 2.2 * PX;
      // a pancada no peito: em cima vai mais rápido que embaixo, e vira uma cambalhota pra trás
      const v = [dir.x * (forca + roda * h), sobe + 0.05 * h, dir.z * (forca + roda * h)];
      if (i >= MAO_D) (v[0] += (sorte() - 0.5) * 0.22), (v[1] += (sorte() - 0.5) * 0.16), (v[2] += (sorte() - 0.5) * 0.22);
      for (let k = 0; k < 3; k++) (this.x[i * 3 + k] = p[k]), (this.a[i * 3 + k] = p[k] - v[k] * H);
      this.a[i * 3] += p[2] * w;
      this.a[i * 3 + 2] -= p[0] * w;
    }
  }
  /** Um tick. segue = onde ele (o de verdade) está; caixas = os blocos em volta; os dois a partir de onde a cena começou. */
  passo(segue, caido, caixas) {
    if (segue) this.segue(segue, caido);
    // caído há mais de 1 s, vai amolecendo: sem isto a canela às vezes tremia no chão sem parar
    this.freio = caido ? Math.max(0.6, (this.freio ?? 1.5) - 0.025) : undefined;
    if (this.dorme) return;
    const { x } = this, antes = Float64Array.from(x);
    this.bate.fill(0);
    const cs = caixas(this);
    for (let s = 0; s < SUB; s++) {
      this.anda();
      this.toca.fill(0);
      for (let k = 0; k < ITER; k++) {
        this.varas();
        this.limites();
        this.tronco();
        this.colide(cs);
      }
      this.atrito();
    }
    let mexeu = 0;
    for (let i = 0; i < N * 3; i += 3) mexeu = Math.max(mexeu, Math.abs(x[i] - antes[i]) + Math.abs(x[i + 1] - antes[i + 1]) + Math.abs(x[i + 2] - antes[i + 2]));
    this.quieto = mexeu < 0.003 ? this.quieto + 1 : 0;
    this.deitado = caido ? (this.deitado ?? 0) + 1 : 0;
    if (caido && (this.quieto > 20 || (this.deitado > 60 && mexeu < 0.08))) this.dorme = true;
  }
  /** O corpo segue o de verdade com um puxão no meio, sem mexer na velocidade. */
  segue(p, caido) {
    const { x, a } = this, c = [0, 0, 0];
    for (let i = 0; i < N; i++) for (let k = 0; k < 3; k++) c[k] += (x[i * 3 + k] * PESO[i]) / TOTAL;
    const e = [p.x - c[0], caido ? 0 : p.y + MEIO_Y - c[1], p.z - c[2]];
    e[1] = Math.sign(e[1]) * Math.max(0, Math.abs(e[1]) - 0.6);
    const d2 = e[0] * e[0] + e[1] * e[1] + e[2] * e[2], longe = d2 > 16, f = longe ? 1 : caido ? 0.08 : 0.12;
    if (d2 < 1e-6) return;
    if (!longe) e[1] *= 0.5;
    for (let i = 0; i < N; i++) for (let k = 0; k < 3; k++) (x[i * 3 + k] += e[k] * f), (a[i * 3 + k] += e[k] * f);
    if (longe || (caido && d2 > 0.25)) this.dorme = false;
  }
  anda() {
    const { x, a, v0 } = this, f = Math.min(1, this.freio ?? 1);
    for (let i = 0; i < N * 3; i += 3) for (let k = 0; k < 3; k++) {
      const v = (x[i + k] - a[i + k]) * f * (k === 1 ? AR_V : AR_H) - (k === 1 ? GRAV : 0);
      a[i + k] = x[i + k];
      x[i + k] += v;
      v0[i + k] = v;
    }
  }
  varas() {
    const { x } = this;
    for (let k = 0; k < VARAS.length; k++) {
      const a = VARAS[k][0] * 3, b = VARAS[k][1] * 3, dx = x[b] - x[a], dy = x[b + 1] - x[a + 1], dz = x[b + 2] - x[a + 2], d = Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (d < 1e-6) continue;
      const wa = LEVE[a / 3], wb = LEVE[b / 3], c = (d - TAM[k]) / (d * (wa + wb));
      x[a] += dx * c * wa; x[a + 1] += dy * c * wa; x[a + 2] += dz * c * wa;
      x[b] -= dx * c * wb; x[b + 1] -= dy * c * wb; x[b + 2] -= dz * c * wb;
    }
  }
  entre(a, b) {
    const { x } = this;
    return [x[b * 3] - x[a * 3], x[b * 3 + 1] - x[a * 3 + 1], x[b * 3 + 2] - x[a * 3 + 2]];
  }
  poe(i, base, d) {
    for (let k = 0; k < 3; k++) this.x[i * 3 + k] = this.x[base * 3 + k] + d[k];
  }
  meio() {
    const { x } = this;
    let a = 0, b = 0, c = 0;
    for (let j = 0; j < TRONCO * 3; j += 3) (a += x[j]), (b += x[j + 1]), (c += x[j + 2]);
    return [a / TRONCO, b / TRONCO, c / TRONCO];
  }
  /** Os limites de gente: a cabeça num cone de 70 graus, coxa e joelho em ângulos de verdade, nada dentro do tronco. */
  limites() {
    const { q } = this, qi = volta(q), c = gira(qi, this.entre(PESC, CB)), l = Math.hypot(...c);
    if (l > 1e-6 && c[1] / l < CONE) {
      const h = Math.hypot(c[0], c[2]);
      if (h > 1e-6) this.poe(CB, PESC, gira(q, [(c[0] / h) * CONE_S * TAM[0], CONE * TAM[0], (c[2] / h) * CONE_S * TAM[0]]));
    }
    this.perna(qi, HIP_D, JOE_D, PE_D, LADO_D, TAM[3], TAM[4]);
    this.perna(qi, HIP_E, JOE_E, PE_E, -LADO_D, TAM[5], TAM[6]);
    const m = this.meio();
    for (let i = MAO_D; i < N; i++) this.foraDoTronco(i, m, qi);
  }
  /** A coxa: 115 graus pra frente, 30 pra trás, 50 pra fora, 10 pra dentro. O joelho só dobra pra trás, até 150. */
  perna(qi, hip, joe, pe, lado, coxa, canela) {
    let d = gira(qi, this.entre(hip, joe)), l = Math.hypot(...d);
    if (l < 1e-6) return;
    d = d.map((v) => v / l);
    const fr = Math.atan2(-d[2], -d[1]), ab = Math.asin(cl(d[0] * lado, -1, 1)), f2 = cl(fr, -30 * G, 115 * G), a2 = cl(ab, -10 * G, 50 * G);
    if (f2 !== fr || a2 !== ab) {
      const ca = Math.cos(a2);
      d = [lado * Math.sin(a2), -ca * Math.cos(f2), -ca * Math.sin(f2)];
      this.poe(joe, hip, gira(this.q, d.map((v) => v * coxa)));
    }
    const qa = qx(this.q, arco(BAIXO, d));
    let s = gira(volta(qa), this.entre(joe, pe));
    l = Math.hypot(...s);
    if (l < 1e-6) return;
    s = s.map((v) => v / l);
    const jf = Math.atan2(s[2], -s[1]), ja = Math.asin(cl(s[0] * lado, -1, 1)), jf2 = cl(jf, 0, 150 * G), ja2 = cl(ja, -8 * G, 8 * G);
    if (jf2 === jf && ja2 === ja) return;
    const ca = Math.cos(ja2);
    this.poe(pe, joe, gira(qa, [lado * Math.sin(ja2) * canela, -ca * Math.cos(jf2) * canela, ca * Math.sin(jf2) * canela]));
  }
  /** A junta não entra no tronco: sai pelo lado mais perto. */
  foraDoTronco(i, m, qi) {
    const { x } = this, b = MOLE.tronco, r = (RAIO[i] / PX) * 0.5, j = i * 3, ex = x[j] - m[0], ey = x[j + 1] - m[1], ez = x[j + 2] - m[2];
    if (ex * ex + ey * ey + ez * ez > PERTO2) return;
    const p = gira(qi, [ex, ey, ez]).map((v, k) => v / PX + CENTRO[k]);
    const x0 = b[0] - r, x1 = b[3] + r, y0 = b[1] - r, y1 = b[4], z0 = b[2] - r, z1 = b[5] + r;
    if (p[0] <= x0 || p[0] >= x1 || p[1] <= y0 || p[1] >= y1 || p[2] <= z0 || p[2] >= z1) return;
    const saidas = [[p[0] - x0, 0, x0], [x1 - p[0], 0, x1], [p[2] - z0, 2, z0], [z1 - p[2], 2, z1], [p[1] - y0, 1, y0]];
    let s = saidas[0];
    for (const o of saidas) if (o[0] < s[0]) s = o;
    p[s[1]] = s[2];
    const w = gira(this.q, p.map((v, k) => (v - CENTRO[k]) * PX));
    for (let k = 0; k < 3; k++) x[i * 3 + k] = m[k] + w[k];
  }
  /** O tronco rígido: o giro que melhor encaixa as juntas dele no descanso (Müller 2016), e elas vão pra lá. */
  tronco() {
    const { x } = this, m = this.meio(), [m0, m1, m2] = m;
    // A = soma de (onde está) x (onde fica no descanso), por coluna
    let a00 = 0, a01 = 0, a02 = 0, a10 = 0, a11 = 0, a12 = 0, a20 = 0, a21 = 0, a22 = 0;
    for (let i = 0; i < TRONCO; i++) {
      const j = i * 3, dx = x[j] - m0, dy = x[j + 1] - m1, dz = x[j + 2] - m2, r = NO_TRONCO[i], r0 = r[0], r1 = r[1], r2 = r[2];
      (a00 += dx * r0), (a01 += dy * r0), (a02 += dz * r0), (a10 += dx * r1), (a11 += dy * r1), (a12 += dz * r1), (a20 += dx * r2), (a21 += dy * r2), (a22 += dz * r2);
    }
    // as colunas da matriz do giro
    const col = (q) => {
      const [a, b, c, w] = q;
      return [1 - 2 * (b * b + c * c), 2 * (a * b + c * w), 2 * (a * c - b * w), 2 * (a * b - c * w), 1 - 2 * (a * a + c * c), 2 * (b * c + a * w), 2 * (a * c + b * w), 2 * (b * c - a * w), 1 - 2 * (a * a + b * b)];
    };
    let M = col(this.q);
    for (let it = 0; it < 2; it++) {
      const [c0, c1, c2, c3, c4, c5, c6, c7, c8] = M;
      const ox = c1 * a02 - c2 * a01 + c4 * a12 - c5 * a11 + c7 * a22 - c8 * a21, oy = c2 * a00 - c0 * a02 + c5 * a10 - c3 * a12 + c8 * a20 - c6 * a22;
      const oz = c0 * a01 - c1 * a00 + c3 * a11 - c4 * a10 + c6 * a21 - c7 * a20, dot = c0 * a00 + c1 * a01 + c2 * a02 + c3 * a10 + c4 * a11 + c5 * a12 + c6 * a20 + c7 * a21 + c8 * a22;
      const w = Math.sqrt(ox * ox + oy * oy + oz * oz) / (Math.abs(dot) + 1e-9);
      if (w < 1e-5) break;
      this.q = nor(qx(eixo(w, [ox, oy, oz]), this.q));
      M = col(this.q);
    }
    for (let i = 0; i < TRONCO; i++) {
      const j = i * 3, [a, b, c] = NO_TRONCO[i];
      x[j] = m0 + M[0] * a + M[3] * b + M[6] * c;
      x[j + 1] = m1 + M[1] * a + M[4] * b + M[7] * c;
      x[j + 2] = m2 + M[2] * a + M[5] * b + M[8] * c;
    }
  }
  /** Cada junta (uma bolinha) sai de dentro dos blocos pela saída mais curta. */
  colide(cs) {
    const { x, n } = this;
    for (let i = 0; i < N; i++) {
      const r = RAIO[i], j = i * 3;
      for (const b of cs) {
        const X = x[j], Y = x[j + 1], Z = x[j + 2];
        if (Y - r >= b[4] || Y + r <= b[1] || X + r <= b[0] || X - r >= b[3] || Z + r <= b[2] || Z - r >= b[5]) continue;
        const dx = X - cl(X, b[0], b[3]), dy = Y - cl(Y, b[1], b[4]), dz = Z - cl(Z, b[2], b[5]), d2 = dx * dx + dy * dy + dz * dz;
        let nx, ny, nz, f;
        if (d2 > 1e-10) {
          if (d2 >= r * r) continue;
          const d = Math.sqrt(d2);
          (nx = dx / d), (ny = dy / d), (nz = dz / d), (f = r - d);
        } else {
          // o centro entrou: a face mais perto que dá pro vazio (no Java vale qualquer uma: perto da emenda de dois blocos a junta era
          // empurrada pra dentro do vizinho e afundava). Sem nenhuma, pra cima
          const g = b[6];
          (f = g[3] ? b[4] - Y : 1e9), (nx = 0), (ny = 1), (nz = 0);
          if (g[0] && X - b[0] < f) (f = X - b[0]), (nx = -1), (ny = 0), (nz = 0);
          if (g[1] && b[3] - X < f) (f = b[3] - X), (nx = 1), (ny = 0), (nz = 0);
          if (g[4] && Z - b[2] < f) (f = Z - b[2]), (nx = 0), (ny = 0), (nz = -1);
          if (g[5] && b[5] - Z < f) (f = b[5] - Z), (nx = 0), (ny = 0), (nz = 1);
          if (g[2] && Y - b[1] < f) (f = Y - b[1]), (nx = 0), (ny = -1), (nz = 0);
          if (f > 1e8) f = b[4] - Y;
          f += r;
        }
        (x[j] += nx * f), (x[j + 1] += ny * f), (x[j + 2] += nz * f);
        this.toca[i] = 1;
        (n[j] = nx), (n[j + 1] = ny), (n[j + 2] = nz);
      }
    }
  }
  /** Encostado: escorrega pouco e quica um tico. Guarda a força da batida, pro barulho. */
  atrito() {
    const { x, a, n, v0 } = this;
    for (let i = 0; i < N; i++) {
      if (!this.toca[i]) continue;
      const j = i * 3, v = [x[j] - a[j], x[j + 1] - a[j + 1], x[j + 2] - a[j + 2]];
      let vn = v[0] * n[j] + v[1] * n[j + 1] + v[2] * n[j + 2];
      const t = v.map((w, k) => w - vn * n[j + k]), antes = v0[j] * n[j] + v0[j + 1] * n[j + 1] + v0[j + 2] * n[j + 2];
      if (antes < 0) (this.bate[i] = Math.max(this.bate[i], -antes * SUB)), (vn = -antes * QUIQUE);
      else vn = Math.min(vn, antes);
      for (let k = 0; k < 3; k++) a[j + k] = x[j + k] - (t[k] * (1 - ATRITO) + vn * n[j + k]);
    }
  }
  /** Bala nele caído: um tranco em duas juntas, pra longe de quem atirou. */
  tranco(d, sorte = Math.random) {
    for (let k = 0; k < 2; k++) {
      const i = [CB, PESC, FC, 7, MAO_D, MAO_E, OMB_D, OMB_E][Math.floor(sorte() * 8)] * 3, f = (0.1 + 0.08 * sorte()) * H;
      this.a[i] -= d.x * f;
      this.a[i + 1] -= 0.06 * H;
      this.a[i + 2] -= d.z * f;
    }
    this.dorme = false;
    this.quieto = this.deitado = 0;
    this.freio = undefined;
  }
  /** O centro e o giro de cada parte desenhada, na ordem de PARTES. */
  partes() {
    const giros = [], bases = [], r = [];
    for (const { p, de, ate, eixo: ax, pai } of PARTES) {
      const g = de === undefined ? this.q : membro(pai ? giros[pai] : this.q, ax, this.entre(de, ate));
      giros.push(g);
      let base = de === undefined ? this.meio() : [this.x[de * 3], this.x[de * 3 + 1], this.x[de * 3 + 2]];
      // a canela sai de onde a coxa acaba: mesmo se a conta esticou um tico, nunca abre um vão no joelho
      if (pai) base = gira(giros[pai], [0, R0[de][1] * PX - R0[PARTES[pai].de][1] * PX, 0]).map((v, k) => v + bases[pai][k]);
      bases.push(base);
      const ref = de === undefined ? CENTRO : R0[de];
      r.push({ p, rot: g, pos: gira(g, MOLE.centros[p].map((v, k) => (v - ref[k]) * PX)).map((v, k) => v + base[k]) });
    }
    return r;
  }
  /** De bruços pra onde o corpo vai ao levantar: a cabeça pro lado em que o tronco está, o meio do tronco em cima de onde ele está. */
  debrucos() {
    let h = gira(this.q, CIMA);
    if (h[0] * h[0] + h[2] * h[2] < 0.04) h = gira(this.q, [0, 0, -1]);
    const yaw = giro({ x: h[0], z: h[2] }), rot = qx(girado(yaw), eixo(-Math.PI / 2, [1, 0, 0])), o = gira(rot, CENTRO.map((v) => v * PX)), m = this.meio();
    return { yaw, rot, x: m[0] - o[0], z: m[2] - o[2] };
  }
}
/** As caixas dos blocos em volta do corpo (RagdollScene.gatherBoxes), a partir de onde a cena começou. */
export const caixasEm = (chao, o) => (corpo) => {
  const lo = [1e9, 1e9, 1e9], hi = [-1e9, -1e9, -1e9], { x, a } = corpo, r = [];
  for (let i = 0; i < N * 3; i += 3) for (let k = 0; k < 3; k++) {
    const v = Math.abs(x[i + k] - a[i + k]) * SUB;
    lo[k] = Math.min(lo[k], x[i + k] - v);
    hi[k] = Math.max(hi[k], x[i + k] + v);
  }
  const b = [o.x, o.y, o.z], de = lo.map((v, k) => Math.floor(v - 0.4 + b[k])), ate = hi.map((v, k) => Math.floor(v + 0.4 + b[k]));
  if (ate.some((v, k) => v - de[k] > 14)) return r;
  for (let X = de[0]; X <= ate[0]; X++) for (let Z = de[2]; Z <= ate[2]; Z++) for (let Y = de[1]; Y <= ate[1]; Y++) {
    const c = chao.caixa(X, Y, Z);
    if (!c) continue;
    // quais faces dão pro vazio: -x, +x, -y, +y, -z, +z
    const livre = (x, y, z) => {
      const v = chao.caixa(X + x, Y + y, Z + z);
      return !v || (y > 0 ? v[0] > c[1] + 0.01 : y < 0 ? v[1] < c[0] - 0.01 : v[1] < c[1] - 0.01 || v[0] > c[0] + 0.01);
    };
    r.push([X - b[0], c[0] - b[1], Z - b[2], X + 1 - b[0], c[1] - b[1], Z + 1 - b[2], [livre(-1, 0, 0), livre(1, 0, 0), livre(0, -1, 0), livre(0, 1, 0), livre(0, 0, -1), livre(0, 0, 1)]]);
  }
  return r;
};

// ---------------------------------------------------------------- a cena (entity/Ragdoll.java)

const VIRA = 8, LEVANTA = 37, TROCA = 3;
const DEITADO = 30, SOZINHO = 160, DEPOIS_DA_FALA = 100, DEPOIS_DO_TIRO = 50, NO_MAXIMO = 600, TIROS = 10, OUVE = 12;
const DE_TIRO = /:(bow|crossbow|trident)$/;

export class Mole {
  /** quem = a pessoa que derrubou ele; tiro = voa longe (senão, pouco). */
  constructor(sapo, quem, tiro) {
    this.sapo = sapo;
    this.quem = quem;
    const o = (this.o = { ...sapo.e.location }), a = Math.random() * Math.PI * 2, d = rumo(quem.location, o, { x: Math.cos(a), y: 0, z: Math.sin(a) });
    const forca = tiro ? 1.55 * (0.9 + 0.2 * Math.random()) : 0.62, sobe = tiro ? 0.46 : 0.34;
    this.chao = new Chao(sapo.dim);
    this.caixas = caixasEm(this.chao, o);
    this.corpo = new Corpo(sapo.e.getRotation().y, d, forca, sobe);
    this.t = this.caiuEm = this.sobeEm = -1;
    this.tiros = this.fala = this.falouEm = 0;
    this.ultimo = this.armado = -1e9;
    this.soco = false;
    this.som = new Array(N).fill(-100);
    this.es = PARTES.map(({ p }) => {
      const e = tenta(() => sapo.dim.spawnEntity("froggydude:pedaco", o, { initialRotation: 0 }));
      tenta(() => e.setProperty("froggydude:parte", p));
      tenta(() => e.setProperty("froggydude:skin", sapo.peleAgora ?? 0));
      return { e, vez: 0 };
    });
    this.desenha(this.corpo.partes());
    tenta(() => sapo.e.setProperty("froggydude:pecas", 2)); // 2 = o corpo mole: todo mundo vê, com ou sem gore
    this.voo = { d, v: forca, antes: o };
    sapo.joga({ x: d.x * forca, y: sobe, z: d.z * forca });
  }
  desenha(partes) {
    const { o } = this, c = [o.x, o.y, o.z];
    partes.forEach((q, i) => manda(Object.assign(this.es[i], { rot: q.rot, pos: q.pos.map((v, k) => v + c[k]) }), c));
  }
  limpa() {
    for (const q of this.es) tenta(() => q.e.remove());
    this.es = [];
    tenta(() => this.sapo.e.setProperty("froggydude:pecas", 0));
  }
  get caido() {
    return this.caiuEm >= 0 && this.sobeEm < 0;
  }
  /** Machucaram ele: tiro nele caído conta; golpe de perto levanta ele na hora. */
  apanhou(fonte) {
    if (!this.caido) return;
    const p = fonte.damagingEntity;
    if (ehJogador(p)) this.quem = p;
    if (fonte.damagingProjectile) {
      this.tiros++;
      this.ultimo = this.t;
      this.corpo.tranco(p ? rumo(p.location, this.sapo.e.location) : { x: 0, z: 0 });
    } else if (ehJogador(p)) this.soco = true;
  }
  /** Quem chegou perto com arco, besta ou tridente na mão, à vista dele. */
  atirador() {
    const { sapo } = this, eu = sapo.e.location, olho = { x: eu.x, y: eu.y + 0.5, z: eu.z };
    return sapo.dim.getPlayers({ location: eu, maxDistance: OUVE }).filter((p) => vivo(p) && DE_TIRO.test(tenta(() => p.getComponent("minecraft:equippable").getEquipment("Mainhand")?.typeId) ?? "") && ve(sapo.dim, olho, p.getHeadLocation()))[0];
  }
  /** Devolve true quando está de pé de novo. */
  tick() {
    const t = ++this.t, { sapo, corpo, o } = this, e = sapo.e, l = e.location;
    if (this.sobeEm >= 0) return this.levanta(t - this.sobeEm);
    corpo.passo({ x: l.x - o.x, y: l.y - o.y, z: l.z - o.z }, this.caido, this.caixas);
    this.desenha(corpo.partes());
    this.baques(t);
    if (!this.caido) {
      if (e.isInWater) return this.comecaLevantar(); // na água não fica boiando mole
      this.voa(l);
      if ((e.isOnGround && t >= 3) || t > 100) {
        this.caiuEm = t;
        toca(sapo.dim, l, "froggydude.tombo", { volume: 1.3 });
      }
      return false;
    }
    sapo.para();
    const caido = t - this.caiuEm, p = this.atirador(), { voz } = sapo;
    if (p) this.armado = t;
    if (caido >= DEITADO && p && !voz.falando) {
      // a conversa do vídeo: chegou perto armado, "Yeah, I love pain"; uns segundos depois, "Yeah, shoot me..."
      if (this.fala === 0 && voz.fala("DOWN_LOVE_PAIN")) (this.fala = 1), (this.falouEm = t);
      else if (this.fala === 1 && t - this.falouEm >= 78 && voz.fala("DOWN_SHOOT_ME")) (this.fala = 2), (this.falouEm = t);
    }
    const quieto = t - Math.max(this.caiuEm, this.armado, this.falouEm);
    if (this.soco || (this.tiros >= TIROS && t - this.ultimo >= 8) || (this.tiros > 0 && t - this.ultimo >= DEPOIS_DO_TIRO && !voz.falando)
      || (this.fala === 2 && !this.tiros && t - this.falouEm >= 68 + DEPOIS_DA_FALA) || (caido >= DEITADO && !this.tiros && quieto >= SOZINHO) || caido >= NO_MAXIMO) this.comecaLevantar();
    return false;
  }
  /** Quem manda no voo é a conta do Java (perde 9% por tick): o atrito do Bedrock muda se ele saiu do chão ou já estava no ar. */
  voa(l) {
    const v = this.voo;
    if (!v) return;
    if (this.t > 1 && Math.hypot(l.x - v.antes.x, l.z - v.antes.z) < v.v * 0.4) return void (this.voo = null); // bateu numa parede
    v.antes = { ...l };
    v.v *= 0.91;
    const { e } = this.sapo, a = e.getVelocity();
    e.applyImpulse({ x: v.d.x * v.v - a.x, y: 0, z: v.d.z * v.v - a.z });
  }
  /** O barulho de cada batida forte. */
  baques(t) {
    let n = 0;
    for (let i = 0; i < N && n < 3; i++) {
      const f = this.corpo.bate[i];
      if (f < 0.22 || t - this.som[i] < 6) continue;
      this.som[i] = t;
      n++;
      const { x } = this.corpo;
      toca(this.sapo.dim, { x: x[i * 3] + this.o.x, y: x[i * 3 + 1] + this.o.y, z: x[i * 3 + 2] + this.o.z }, "froggydude.baque", { volume: cl(f * 1.4, 0.25, 1), pitch: 0.9 + Math.random() * 0.2 });
    }
  }
  comecaLevantar() {
    const { sapo, corpo, o } = this, b = (this.b = corpo.debrucos()), l = sapo.e.location;
    this.sobeEm = this.t;
    this.de = corpo.partes();
    this.ate = PARTES.map(({ p }) => ({ rot: b.rot, pos: gira(b.rot, MOLE.centros[p].map((v) => v * PX)).map((v, k) => v + [b.x, l.y - o.y + 2 * PX, b.z][k]) }));
    // ele de verdade vai pro lugar dos pés, de bruços; o mortal só com espaço em cima
    this.pes = { x: o.x + b.x, y: l.y, z: o.z + b.z };
    const { x, y, z } = this.pes, c = this.chao;
    c.b.clear();
    if (c.bate(x - 0.29, y + 0.05, z - 0.29, x + 0.29, y + 1.9, z + 0.29)) this.pes = { ...l }; // caiu encostado numa parede: levanta onde ele cabe
    const q = this.pes;
    this.mortal = !c.bate(q.x - 0.3, q.y + 1.9, q.z - 0.3, q.x + 0.3, q.y + 3.55, q.z + 0.3);
    if (this.tiros || this.soco) sapo.voz.ribbit();
    return false;
  }
  levanta(u) {
    const { sapo } = this, e = sapo.e;
    if (u <= VIRA) {
      const k = macio(u / VIRA);
      this.desenha(this.de.map((q, i) => ({ rot: slerp(q.rot, this.ate[i].rot, k), pos: q.pos.map((v, j) => v + (this.ate[i].pos[j] - v) * k) })));
    }
    if (u === 1) e.clearVelocity(), e.teleport(this.pes, { rotation: { x: 0, y: this.b.yaw } });
    // a pose troca escondida (a mistura dela acaba antes de ele aparecer), e os pedaços somem depois que ele apareceu
    if (u === VIRA - TROCA) sapo.pose(this.mortal ? "ragdoll_flip" : "ragdoll_getup");
    if (u === VIRA + 1) tenta(() => e.setProperty("froggydude:pecas", 0));
    if (u === VIRA + 2) this.limpa();
    if (this.mortal && u === VIRA + 10) toca(sapo.dim, e.location, "froggydude.leap", { volume: 0.8, pitch: 0.9 });
    sapo.para();
    if (u > VIRA + 14 && vivo(this.quem) && dist(this.quem.location, e.location) < 64) sapo.viraAosPoucos(rumo(e.location, this.quem.location), 14);
    return u >= VIRA + LEVANTA;
  }
}
