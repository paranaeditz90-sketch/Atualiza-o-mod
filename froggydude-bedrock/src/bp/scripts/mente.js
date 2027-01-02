// O que ele sabe de quem caça (mind/Senses, Belief e Mind do Java). Ele só sabe o que viu, ouviu ou farejou: um cone de 65 graus que
// encurta no escuro e com a pessoa agachada, e, quando ela some, um mapa de onde ela pode estar, que vai se espalhando.
import { dist, ehJogador, plano, rumo, soma, sub, tam, tenta, vazado, vezes, vivo } from "./util.js";
import { IA, ia } from "./ajustes.js";
import { semBraco } from "./braco.js";

// ---------------------------------------------------------------- os olhos (Senses)

const CONE = Math.cos((65 * Math.PI) / 180), TOCA = 2.5, LONGE = 96, BASE = 48;
const CORES = ["white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"];
/** O que tem corpo mas deixa ver através. */
const VIDRO = ["glass", "tinted_glass", "glass_pane", "iron_bars", ...CORES.flatMap((c) => [`${c}_stained_glass`, `${c}_stained_glass_pane`])].map((x) => "minecraft:" + x);
/** Nada tapando de a até b? (vidro e grade não tapam; lugar que não está carregado, tapa) */
export function claro(dim, a, b) {
  const d = sub(b, a), l = tam(d);
  if (l < 0.6) return true;
  try {
    return !dim.getBlockFromRay(a, vezes(d, 1 / l), { maxDistance: l - 0.3, includePassableBlocks: false, includeLiquidBlocks: false, excludeTypes: VIDRO });
  } catch {
    return false;
  }
}
export const luz = (dim, p) => tenta(() => dim.getLightLevel({ x: Math.floor(p.x), y: Math.floor(p.y), z: Math.floor(p.z) }), 15) ?? 15;
const PECAS = ["Head", "Chest", "Legs", "Feet"];
const deArmadura = (p) => PECAS.some((s) => tenta(() => p.getComponent("minecraft:equippable").getEquipment(s)));
/** Até onde ele enxerga essa pessoa agora. */
export function alcance(p) {
  const n = ia(), base = IA.indexOf(n) < 2 ? Math.min(BASE * n.ve, LONGE) : LONGE; // (do Alto pra cima é a distância de desenhar do mundo, com teto de 96)
  let k = 0.22 + (0.78 * luz(p.dimension, p.getHeadLocation())) / 15;
  if (p.isSneaking) k *= 0.55;
  if (tenta(() => p.getEffect("invisibility"))) k *= deArmadura(p) ? 0.5 : 0.12;
  return Math.max(4, base * k);
}
function noCone(e, olho, onde) {
  const d = sub(onde, olho), l = tam(d);
  if (l < 1e-3) return true;
  const r = e.getRotation(), x = (r.x * 0.5 * Math.PI) / 180, y = (r.y * Math.PI) / 180, c = Math.cos(x);
  return (-Math.sin(y) * c * d.x - Math.sin(x) * d.y + Math.cos(y) * c * d.z) / l >= CONE;
}
export function enxerga(e, p) {
  const olho = e.getHeadLocation(), cara = p.getHeadLocation(), d = dist(olho, cara);
  if (d <= TOCA) return true;
  return d <= alcance(p) && noCone(e, olho, cara) && (claro(e.dimension, olho, cara) || claro(e.dimension, olho, soma(p.location, { x: 0, y: 0.9, z: 0 })));
}

// ---------------------------------------------------------------- onde ela pode estar (Belief)

const CELULAS = 220, ESPALHA = 0.3, meia = (v) => Math.floor(Math.floor(v) / 2), chave = (cx, cz) => cx * 67108864 + cz;
/** O chão dessa coluna mais perto dessa altura (2 de ar em cima de bloco firme), até 3 pra cima ou pra baixo. */
function chaoPerto(dim, x, z, y0) {
  const ar = (y) => vazado(dim.getBlock({ x, y, z }));
  try {
    for (let i = 0; i <= 6; i++) {
      const y = y0 + (i & 1 ? -(i + 1) / 2 : i / 2);
      if (ar(y) && ar(y + 1) && !ar(y - 1)) return y;
    }
  } catch {
    // não carregado
  }
}
/** Um mapa de quadradinhos de 2 por 2 blocos, cada um com a chance de ela estar ali. */
export class Crenca {
  constructor() {
    this.c = new Map();
    this.chao = new Map();
  }
  get vazia() {
    return !this.c.size;
  }
  limpa() {
    this.c.clear();
    this.chao.clear();
  }
  celula(dim, cx, cz, y0) {
    const k = chave(cx, cz);
    let c = this.c.get(k);
    if (c) return c;
    if (!this.chao.has(k)) this.chao.set(k, chaoPerto(dim, cx * 2 + 1, cz * 2 + 1, y0));
    const y = this.chao.get(k);
    if (y === undefined) return null;
    this.c.set(k, (c = { k, cx, cz, y, p: 0 }));
    return c;
  }
  poe(dim, pos, peso, raio) {
    const r = Math.ceil(raio / 2), x0 = meia(pos.x), z0 = meia(pos.z), y0 = Math.floor(pos.y), l = [];
    for (let dx = -r; dx <= r; dx++) for (let dz = -r; dz <= r; dz++) {
      const c = dx * dx + dz * dz <= r * r && this.celula(dim, x0 + dx, z0 + dz, y0);
      if (c) l.push(c);
    }
    if (!l.length) {
      const c = { k: chave(x0, z0), cx: x0, cz: z0, y: y0, p: 0 };
      this.c.set(c.k, c);
      l.push(c);
    }
    for (const c of l) c.p += peso / l.length;
    this.acerta();
  }
  tira(onde) {
    if (this.c.delete(chave(meia(onde.x), meia(onde.z)))) this.acerta();
  }
  junta(dim, pos) {
    this.c.clear();
    this.poe(dim, pos, 1, 0);
  }
  /** A cada segundo ela pode ter andado. */
  espalha(dim) {
    const mais = new Map();
    for (const c of [...this.c.values()]) {
      if (c.p < 1e-4) continue;
      const viz = [];
      for (let dx = -1; dx <= 1; dx++) for (let dz = -1; dz <= 1; dz++) {
        const o = (dx || dz) && this.celula(dim, c.cx + dx, c.cz + dz, c.y);
        if (o && Math.abs(o.y - c.y) <= 2) viz.push(o);
      }
      if (!viz.length) continue;
      const sai = c.p * ESPALHA;
      c.p -= sai;
      for (const o of viz) mais.set(o, (mais.get(o) ?? 0) + sai / viz.length);
    }
    for (const [o, q] of mais) o.p += q;
    if (this.c.size <= CELULAS) {
      for (const c of [...this.c.values()]) if (c.p < 1e-5) this.c.delete(c.k);
    } else this.c = new Map([...this.c.values()].sort((a, b) => b.p - a.p).slice(0, CELULAS).map((c) => [c.k, c]));
    this.acerta();
  }
  /** Está olhando pra lá e ela não está: risca. */
  riscaVisto(e, n) {
    const olho = e.getHeadLocation();
    let mudou = false;
    for (const c of [...this.c.values()].sort((a, b) => b.p - a.p).slice(0, n)) {
      const o = { x: c.cx * 2 + 1, y: c.y + 1, z: c.cz * 2 + 1 };
      if (dist(olho, o) <= 24 && noCone(e, olho, o) && claro(e.dimension, olho, o)) (c.p *= 0.02), (mudou = true);
    }
    if (mudou && this.massa() > 0.05) this.acerta();
  }
  melhor(de) {
    let m = null, n0 = -1;
    for (const c of this.c.values()) {
      const o = { x: c.cx * 2 + 1, y: c.y, z: c.cz * 2 + 1 }, n = c.p / (1 + dist(o, de) / 24);
      if (n > n0) (n0 = n), (m = o);
    }
    return m;
  }
  massa() {
    let s = 0;
    for (const c of this.c.values()) s += c.p;
    return s;
  }
  pico() {
    return Math.max(0, ...[...this.c.values()].map((c) => c.p));
  }
  /** Riscou tudo: ela está em algum ponto de um círculo em volta de onde foi vista. */
  anel(dim, meio, raio) {
    this.c.clear();
    const n = Math.max(8, Math.floor(raio * 1.2));
    for (let i = 0; i < n; i++) {
      const a = (Math.PI * 2 * i) / n, c = this.celula(dim, meia(meio.x + Math.cos(a) * raio), meia(meio.z + Math.sin(a) * raio), Math.floor(meio.y));
      if (c) c.p += 1;
    }
    this.acerta();
  }
  acerta() {
    const s = this.massa();
    if (s <= 1e-6) return this.c.clear();
    for (const c of this.c.values()) c.p /= s;
  }
}

// ---------------------------------------------------------------- a cabeça (Mind)

/** Por quanto tempo ele ainda sabe onde ela está depois de ver (2 s); quando desiste de procurar: 45 s, ou 20 s se foi só um barulho. */
const LEMBRA = 40, DESISTE = 900, DESISTE_BARULHO = 400;
const SANGUE = 64;
export const bloco = (v) => `${Math.floor(v.x)} ${Math.floor(v.y)} ${Math.floor(v.z)}`;

export class Mente {
  constructor(sapo) {
    this.sapo = sapo;
    this.crenca = new Crenca();
    this.certeza = new Map(); // id -> de 0 a 1: com 1 ele te viu de verdade
    this.vistoEm = new Map();
    this.foco = null; // o jogador que ele tem na cabeça
    this.viuEm = -100000;
    this.ondeViu = { x: 0, y: 0, z: 0 };
    this.velVista = { x: 0, y: 0, z: 0 };
    this.antes = null;
    this.quemViu = null;
    this.procuraDesde = -1;
    this.soBarulho = false;
    this.ouviuEm = this.boatoEm = -100000;
    this.pista = null;
    this.pensa = "calmo";
  }
  get agora() {
    return this.sapo.idade;
  }
  /** Em quem ele está pensando, se ainda está por aqui. */
  quem() {
    const p = this.foco;
    return p && this.sapo.serve(p) ? p : null;
  }
  viu(a) {
    return !ehJogador(a) || (this.certeza.get(a.id) ?? 0) >= 1;
  }
  /** Ele sabe onde ela está agora? */
  percebe(a) {
    if (!ehJogador(a)) return true;
    return dist(a.location, this.sapo.e.location) <= TOCA + 0.5 || this.agora - (this.vistoEm.get(a.id) ?? -1e9) <= LEMBRA;
  }
  tick() {
    const { sapo } = this, t = this.agora;
    if (t % 2 === 0) this.olha(t);
    const s = this.quem();
    if (!s) {
      if (this.foco && this.procuraDesde >= 0) this.esquece("sumiu");
    } else if (!this.percebe(s)) {
      if (this.procuraDesde < 0) this.comecaProcura(s, t);
      if (t % 10 === 0) this.crenca.riscaVisto(sapo.e, 6);
      if (t % 20 === 0) {
        this.crenca.espalha(sapo.dim);
        if (this.crenca.vazia || this.crenca.massa() < 0.2) {
          const r = Math.min(56, 4 + 0.2 * (t - Math.max(this.viuEm, this.procuraDesde)));
          this.crenca.anel(sapo.dim, this.origem(), r);
          this.pensa = `não está aqui: pode ter ido até ${Math.floor(r)} blocos de ${bloco(this.origem())}`;
        }
      }
    }
    if (t % 40 === 0) this.cheiraSangue();
  }
  olha(t) {
    const { sapo } = this, { e } = sapo, eu = e.location;
    for (const p of sapo.dim.getPlayers()) {
      if (!sapo.serve(p)) {
        this.certeza.delete(p.id);
        this.vistoEm.delete(p.id);
        continue;
      }
      const d = dist(eu, p.location);
      let a = this.certeza.get(p.id) ?? 0;
      if (d < 100 && enxerga(e, p)) {
        a = Math.min(1, a + this.ganho(p, d));
        if (a >= 1) {
          this.vistoEm.set(p.id, t);
          if (!this.cacaOutra(p)) this.vendo(p, t);
        } else if (a >= 0.3 && !this.cacaOutra(p) && (p.id !== this.foco?.id || t - this.viuEm > LEMBRA)) {
          sapo.olhaPra(p.location);
          if (!this.foco) {
            this.foco = p;
            this.pista = { ...p.location };
            this.crenca.poe(sapo.dim, p.location, 0.6, 2);
          }
          this.pensa = `vi alguma coisa ali, perto de ${bloco(p.location)}`;
        }
      } else a = Math.max(0, a - (p.id === this.foco?.id && t - this.viuEm < 200 ? 0.01 : 0.04));
      a <= 0 ? this.certeza.delete(p.id) : this.certeza.set(p.id, a);
    }
  }
  /** O quanto cada olhada (a cada 2 ticks) convence: de perto, na hora; de longe, mais de 1 segundo. */
  ganho(p, d) {
    if (d < 6) return 1;
    return (0.07 + 0.45 * Math.max(0, 1 - d / alcance(p))) * (p.isSprinting ? 1.5 : 1);
  }
  cacaOutra(p) {
    const a = this.sapo.alvo;
    return ehJogador(a) && a.id !== p.id && this.percebe(a);
  }
  vendo(p, t) {
    this.vistoEm.set(p.id, t);
    const perdida = this.procuraDesde >= 0 || p.id !== this.foco?.id, pos = { ...p.location };
    if (this.antes && t - this.viuEm <= 4) this.velVista = vezes(sub(pos, this.antes), 1 / Math.max(1, t - this.viuEm));
    const v = tam(this.velVista);
    if (v > 0.4) this.velVista = vezes(this.velVista, 0.4 / v);
    this.antes = this.ondeViu = pos;
    this.foco = p;
    this.quemViu = p.id;
    this.viuEm = t;
    this.procuraDesde = -1;
    this.soBarulho = false;
    this.crenca.junta(this.sapo.dim, pos);
    if (perdida) this.pensa = `vendo ${p.name} em ${bloco(pos)}`;
  }
  comecaProcura(p, t) {
    this.procuraDesde = t;
    if (t - this.viuEm < 600 && p.id === this.quemViu) {
      // ela seguiu correndo: 1 e 2 segundos pra frente de onde sumiu
      const v = { x: this.velVista.x, y: 0, z: this.velVista.z }, c = this.crenca, { dim } = this.sapo;
      c.limpa();
      c.poe(dim, this.ondeViu, 0.35, 2);
      if (plano(v) > 0.01) {
        c.poe(dim, soma(this.ondeViu, vezes(v, 20)), 0.35, 3);
        c.poe(dim, soma(this.ondeViu, vezes(v, 45)), 0.3, 5);
      }
      this.pensa = `perdi ${p.name} de vista: foi pra ${bloco(soma(this.ondeViu, vezes(v, 20)))}`;
    } else this.pensa = `procurando ${p.name} (${this.soBarulho ? "ouvi" : "pista"})`;
  }
  cansou() {
    return this.procuraDesde >= 0 && this.agora - this.procuraDesde > (this.soBarulho ? DESISTE_BARULHO : DESISTE);
  }
  desiste() {
    this.pensa = `desisti de procurar ${this.foco?.name ?? ""}: perdi`;
    this.esquece("desisti");
  }
  esquece(porque) {
    this.foco = null;
    this.procuraDesde = -1;
    this.soBarulho = false;
    this.crenca.limpa();
    if (porque !== "desisti") this.pensa = `calmo (${porque})`;
  }
  origem() {
    return this.agora - this.viuEm < 1200 ? this.ondeViu : this.pista ?? this.sapo.e.location;
  }
  pensaEm(p, t, barulho) {
    if (p.id === this.foco?.id) return;
    this.foco = p;
    this.crenca.limpa();
    this.procuraDesde = t;
    this.soBarulho = barulho;
  }
  /** Um barulho que essa pessoa fez, perto o bastante (ouvido.js). */
  ouve(p, pos, oque) {
    const t = this.agora, outro = p.id !== this.foco?.id;
    if ((!outro && this.percebe(p)) || this.cacaOutra(p) || (this.foco && outro && t - this.ouviuEm < 100)) return;
    const erro = 1 + dist(this.sapo.e.location, pos) * 0.12;
    this.pensaEm(p, t, true);
    this.ouviuEm = t;
    this.pista = { ...pos };
    this.crenca.poe(this.sapo.dim, perto(pos, erro), 0.8, erro);
    this.sapo.olhaPra(pos);
    this.pensa = `ouvi ${oque} perto de ${bloco(pos)}`;
  }
  /** Sabe mais ou menos por onde ela anda, com esse erro em blocos (no mínimo). */
  boato(p, minimo, porque) {
    if (this.percebe(p) || (this.agora - this.boatoEm < 100 && p.id === this.foco?.id)) return;
    this.boatoEm = this.agora;
    const erro = Math.max(minimo, dist(p.location, this.sapo.e.location) * 0.25);
    this.pensaEm(p, this.agora, false);
    this.pista = perto(p.location, erro * 0.6);
    this.crenca.poe(this.sapo.dim, this.pista, 0.7, erro);
    this.pensa = `${porque} (pra ${bloco(p.location)}, +-${Math.floor(erro)} blocos)`;
  }
  doeu(p) {
    if (dist(p.location, this.sapo.e.location) <= 8) {
      this.certeza.set(p.id, 1);
      this.vendo(p, this.agora);
      return;
    }
    this.boato(p, 3, "me acertaram de longe");
    this.sapo.olhaPra(p.location);
  }
  /** Quem perdeu o braço cheira a sangue de longe. */
  cheiraSangue() {
    const s = this.quem();
    if (s && this.percebe(s)) return;
    for (const p of this.sapo.dim.getPlayers({ location: this.sapo.e.location, maxDistance: SANGUE * ia().ve })) {
      if (!semBraco(p) || !this.sapo.serve(p) || (this.foco && p.id !== this.foco.id)) continue;
      return this.boato(p, 4, `cheiro de sangue de ${p.name}`);
    }
  }
  descreve() {
    const s = this.quem();
    if (!s) return this.pensa;
    const procura = this.procuraDesde < 0 ? "" : `, procurando há ${Math.floor((this.agora - this.procuraDesde) / 20)} s, ${this.crenca.c.size} lugares possíveis (o mais provável ${Math.round(this.crenca.pico() * 100)}%)`;
    return `${this.pensa} | foco: ${s.name}, certeza ${Math.round((this.certeza.get(s.id) ?? 0) * 100)}%${procura}`;
  }
}
function perto(pos, erro) {
  const a = Math.random() * Math.PI * 2, r = Math.random() * erro;
  return soma(pos, { x: Math.cos(a) * r, y: 0, z: Math.sin(a) * r });
}
