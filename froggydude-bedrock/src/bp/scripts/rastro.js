// Sem ninguém à vista, ele procura: pelo cheiro (ai/FroggyTrackGoal) ou pelo que acha que sabe (ai/FroggySearchGoal). O caminho com volta é do
// jogo, atrás de um guia invisível; com o caminho limpo ele vai reto.
import { world } from "@minecraft/server";
import { ia } from "./ajustes.js";
import { forca, maisNova, maisPerto, ponta } from "./faro.js";
import { bloco } from "./mente.js";
import { portas } from "./terreno.js";
import { toca } from "./som.js";
import { cl, dist, entre, plano, rumo, soma, sub, vezes, tenta } from "./util.js";

// ---------------------------------------------------------------- andar até um lugar

/** O galope sem ninguém à vista: 15 blocos por segundo no Alto (caca_blocos_por_segundo), na conta do Sapo.corre. */
const galope = (k = 1) => 0.75 * (ia().corre * k) ** 2;
/** Uma velocidade do andar do Java (1 = o passo dele), na mesma conta. */
const andar = (k) => 2.15 * (0.28 * k) ** 2;
class Guia {
  constructor(sapo) {
    this.sapo = sapo;
  }
  /** Um tick indo pra lá. */
  vai(onde, bpt) {
    const { sapo } = this, eu = sapo.e.location, mudou = !this.onde || dist(this.onde, onde) > 0.3;
    sapo.modo("caca");
    if (!this.onde) sapo.t = 0; // saindo do lugar, o passo dele sobe em 4 ticks (Sapo.puxa)
    if (!tenta(() => this.g.isValid, false)) {
      this.g = tenta(() => sapo.dim.spawnEntity("froggydude:isca", onde));
      tenta(() => this.g.addTag(sapo.marcaDeAlvo));
    } else if (mudou) tenta(() => this.g.teleport(onde));
    this.onde = { ...onde };
    if (this.g && portas(sapo, this.g)) return sapo.corre(0);
    const d = dist(eu, onde);
    sapo.corre(bpt);
    if (plano(sub(onde, eu)) > 0.6 && Math.abs(onde.y - eu.y) < 1.7) sapo.reta(rumo(eu, onde), Math.min(8, d), bpt);
  }
  para() {
    this.sapo.modo("cena");
    this.larga();
  }
  larga() {
    tenta(() => this.g?.remove());
    this.g = this.onde = undefined;
  }
}
const gauss = () => Math.sqrt(-2 * Math.log(1 - Math.random())) * Math.cos(Math.PI * 2 * Math.random());
const torto = (pos, erro) => soma(pos, { x: gauss() * erro, y: 0, z: gauss() * erro });
function fareja(sapo) {
  toca(sapo.dim, sapo.boca(), "froggydude.sniff", { volume: 1.3, pitch: entre(0.85, 1.15) });
}

// ---------------------------------------------------------------- pelo cheiro

const CHEIRA = 24, CHEIRA_PERDIDA = 40, PERTO = 14, ACHA = 5, SEGUE = 1800, VARRE = 600, FUNGA = 40, PAUSA = 12, FALA_DE_NOVO = 1800;
const dono = (id) => world.getAllPlayers().find((p) => p.id === id);

/** Tem rastro pra seguir daqui? O de quem ele acabou de perder vale de mais longe. */
export function achaRastro(sapo) {
  const eu = sapo.e.location, dim = sapo.dim.id, n = ia().ve, vale = (id) => {
    const p = id && dono(id);
    return p && sapo.caca1(p) ? p : null;
  };
  const perdida = sapo.recemPerdida;
  const a = perdida && vale(perdida) && maisPerto(dim, eu, CHEIRA_PERDIDA * n, perdida);
  if (a) return vale(a.id);
  const b = maisPerto(dim, eu, CHEIRA * n);
  return b && vale(b.id);
}

export class Rastro {
  constructor(sapo, p) {
    this.sapo = sapo;
    this.p = p;
    this.guia = new Guia(sapo);
    this.t = this.tm = this.pausa = this.volta = this.preso = this.presoV = 0;
    this.varrendo = false;
    this.menor = this.menorV = Infinity;
    const u = ponta(p.id);
    sapo.mente.pensa = `farejando o rastro de ${p.name}${u ? ` (${Math.round((1 - forca(u)) * 60)}% frio)` : ""}`;
    fareja(sapo);
    if (ia().real && sapo.raiva <= 0 && sapo.idade >= (sapo.falaCheiro ?? 0) && sapo.voz.fala("SMELL")) sapo.falaCheiro = sapo.idade + FALA_DE_NOVO;
  }
  /** Devolve "achei", "perdi" ou nada. */
  tick() {
    const { sapo, p } = this, eu = sapo.e.location, n = ia().ve;
    if (!sapo.caca1(p)) return "perdi";
    this.t++;
    this.tm++;
    if (this.t >= SEGUE * n || (this.varrendo && this.tm >= VARRE * n)) return "perdi";
    const d = dist(eu, p.location);
    if (sapo.mente.viu(p) || d <= ACHA) return "achei";
    if (this.pausa > 0) {
      this.pausa--;
      sapo.viraAosPoucos(this.olhar, 20);
      if (!this.pausa) this.indo = this.depois && { onde: this.depois, v: galope(0.7) };
    } else if (this.varrendo ? this.varre(d) : this.segue()) return "achei";
    this.pausa || !this.indo ? this.guia.para() : this.guia.vai(this.indo.onde, this.indo.v);
  }
  segue() {
    const { sapo, p, t } = this, eu = sapo.e.location, dim = sapo.dim.id;
    if (t % 50 === 0) fareja(sapo);
    if (t % 10) return false;
    const s = maisNova(dim, eu, PERTO, p.id);
    if (!s) {
      const longe = maisNova(dim, eu, CHEIRA_PERDIDA * ia().ve, p.id);
      if (!longe) return this.comecaVarrer(this.ultimo ?? { ...eu });
      // de longe ele só sabe mais ou menos de onde vem
      if (!this.longe || t - this.longeEm >= 40) (this.longe = torto(longe.m.pos, dist(longe.m.pos, eu) * 0.25)), (this.longeEm = t);
      this.ultimo = this.longe;
      this.indo = { onde: this.longe, v: galope(0.8) };
      return false;
    }
    this.longe = null;
    const l = s.m.pos, h = plano(sub(l, eu));
    if (h < 2.5) return this.comecaVarrer(l);
    if (h < this.menor - 0.5) (this.menor = h), (this.preso = 0);
    else if ((this.preso += 10) >= 60) {
      if (h < 10) return this.comecaVarrer(l);
      sapo.mente.pensa = "rastro do outro lado de um obstáculo: vou pelo caminho dela";
      return true;
    }
    if (!this.ultimo || dist(this.ultimo, l) > 1) (this.menor = h), (this.preso = 0);
    this.ultimo = l;
    this.indo = { onde: l, v: galope(forca(s.m) > 0.75 ? 1 : 0.8) };
    return false;
  }
  /** O rastro acabou: fareja em volta, parando pra olhar. */
  varre(d) {
    const { sapo, p, tm } = this, raiva = sapo.raiva > 0;
    if (d <= PERTO) {
      if (d < this.menorV - 0.5) (this.menorV = d), (this.presoV = 0);
      else if (++this.presoV > 100) {
        sapo.mente.pensa = "cheiro forte, atrás da parede";
        return true;
      }
    }
    if (tm % 10 === 0) {
      const s = maisNova(sapo.dim.id, sapo.e.location, PERTO, p.id);
      if (s && s.m.em > this.marcaEm + 40) {
        this.varrendo = false;
        this.tm = this.preso = 0;
        this.menor = Infinity;
        return false;
      }
    }
    const funga = tm % FUNGA === 1;
    if (!funga && !(raiva && tm % 10 === 1 && this.indo && dist(sapo.e.location, this.indo.onde) < 1.5)) return false;
    if (funga) fareja(sapo);
    let pra;
    if (d <= PERTO) pra = torto(p.location, d * 0.3);
    else {
      const a = this.volta * 2.39996, r = this.volta < 6 ? 6 : 11;
      this.volta++;
      pra = soma(this.meio, { x: Math.cos(a) * r, y: 0, z: Math.sin(a) * r });
    }
    this.ultimo = pra;
    if (raiva) this.indo = { onde: pra, v: galope() };
    else {
      const a = Math.random() * Math.PI * 2;
      this.pausa = PAUSA;
      this.olhar = { x: Math.cos(a), y: 0, z: Math.sin(a) };
      this.depois = pra;
    }
    return false;
  }
  comecaVarrer(meio) {
    const { sapo, p } = this;
    this.varrendo = true;
    this.tm = this.volta = this.presoV = 0;
    this.menorV = Infinity;
    this.meio = { ...meio };
    this.marcaEm = ponta(p.id)?.em ?? 0;
    this.indo = null;
    sapo.mente.pensa = `o rastro de ${p.name} acabou em ${bloco(meio)}: varredura`;
    if (sapo.raiva <= 0) sapo.voz.fala("SEARCH");
    return false;
  }
  get correndo() {
    return true;
  }
  acaba() {
    this.guia.larga();
  }
}

// ---------------------------------------------------------------- pelo que ele acha que sabe

const PASSEIA = 30, CHEGOU = 2.2;
/** Dá pra procurar por palpite? (sem cheiro fresco de quem acabou de sumir, que aí é o rastro) */
export function temPalpite(sapo) {
  const m = sapo.mente, p = m.quem();
  if (!p || m.percebe(p) || m.procuraDesde < 0 || !sapo.caca1(p) || m.crenca.vazia) return false;
  return p.id !== sapo.recemPerdida || !maisPerto(sapo.dim.id, sapo.e.location, CHEIRA_PERDIDA * ia().ve, p.id);
}
export class Procura {
  constructor(sapo) {
    this.sapo = sapo;
    this.guia = new Guia(sapo);
    this.olha = this.conta = this.refaz = 0;
  }
  get correndo() {
    return this.fresco;
  }
  /** Devolve "desisti", "perdi" (não tem mais o que procurar) ou nada. */
  tick() {
    const { sapo } = this, m = sapo.mente, p = m.quem(), eu = sapo.e.location;
    if (!p || m.percebe(p) || m.procuraDesde < 0 || !sapo.caca1(p) || m.crenca.vazia) return "perdi";
    if (m.cansou()) {
      m.desiste();
      return "desisti";
    }
    if (this.olha > 0) {
      const g = ((this.base + (--this.olha > 20 ? -70 : this.olha > 10 ? 70 : 180)) * Math.PI) / 180;
      this.guia.para();
      return void sapo.viraAosPoucos({ x: -Math.sin(g), y: 0, z: Math.cos(g) }, 20);
    }
    if (this.onde && dist(eu, this.onde) < CHEGOU) {
      this.olha = PASSEIA;
      this.base = sapo.e.getRotation().y;
      this.onde = null;
      return;
    }
    if (this.onde && ++this.conta >= 40) {
      if (dist(eu, this.estava) < 0.5) {
        m.crenca.tira(this.onde); // não tem como chegar lá
        return void (this.onde = null);
      }
      this.estava = { ...eu };
      this.conta = 0;
    }
    if (!this.onde || --this.refaz <= 0) {
      const b = m.crenca.melhor(eu);
      if (!b) return;
      if (!this.onde || dist(b, this.onde) > 1) (this.estava = { ...eu }), (this.conta = 0);
      this.onde = b;
      this.refaz = 20;
      this.fresco = sapo.idade - m.procuraDesde < 200;
    }
    this.guia.vai(this.onde, andar(this.fresco ? 1.6 : 1.3));
  }
  acaba() {
    this.guia.larga();
  }
}
