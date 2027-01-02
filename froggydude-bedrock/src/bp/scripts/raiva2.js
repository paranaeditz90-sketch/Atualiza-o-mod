// A raiva 2 (FroggydudeEntity.rage2Tick, startRage2Rush e client/Rage2Hud do Java): com a raiva no máximo ele trava se contorcendo por
// 14,6 s olhando pra pessoa, e a tela manda fugir. Quem ficou a até 12 blocos leva o pulo absurdo (voa reto nela e arranca o braço); de
// quem fugiu ele vai atrás disparado, gritando, por até 1 minuto.
import { texto } from "./ajustes.js";
import { toca } from "./som.js";
import { dist, ehJogador, soma, sub, tam, tenta, vezes, vivo } from "./util.js";

const CONTORCE = 32, SEGURA = 260, PERTO = 12, AVISA = 64;
export const PRIMEIRA = 2400, DE_NOVO = 18000, CHEIA = 0.95, LONGE = 32, SOBRA = 0.6;
const DISPARA = 1200, PERDEU = 60, LARGOU = 64;
const ALERTA = String.fromCharCode(0xec00);
/** O pulo: blocos por tick, e até quando ele insiste. */
const VOA = 1.6, VOA_MAX = 40;
const PEGOU = new Set(["PIN_HOLD", "SMASH", "ARM_RIP", "HEAD_GRAB", "FINISHER"]);

export class Raiva2 {
  constructor(sapo, p) {
    this.sapo = sapo;
    this.p = p;
    this.t = 0;
    toca(sapo.dim, soma(sapo.e.location, { x: 0, y: 1, z: 0 }), "froggydude.rage2", { volume: 3 });
  }
  /** Devolve "perto", "longe" ou "nada" quando acabou. */
  tick() {
    const { sapo, p } = this, t = ++this.t;
    sapo.voz.mudo(10);
    sapo.para();
    if (!vivo(p) || p.dimension.id !== sapo.dim.id) return this.limpa(), "nada";
    sapo.encara(p);
    if (t % 2 === 0) this.avisa(t);
    if (t < CONTORCE + SEGURA) return;
    this.limpa();
    return !sapo.serve(p) ? "nada" : dist(p.location, sapo.e.location) <= PERTO ? "perto" : "longe";
  }
  /** "FUJA! AGORA!" em cima da barra de itens, piscando (o sin(t * 0,8) de lá). */
  avisa(t) {
    const forte = Math.sin(t * 0.8), cor = forte > 0 ? "§c" : "§4", l = this.sapo.e.location;
    this.viram = this.sapo.dim.getPlayers({ location: l, maxDistance: AVISA });
    for (const q of this.viram) tenta(() => q.onScreenDisplay.setActionBar({ rawtext: [{ text: `§f${ALERTA} §l${cor}` }, texto(q, "rage2.run"), { text: `§r §f${ALERTA}` }] }));
  }
  limpa() {
    for (const q of this.viram ?? []) tenta(() => q.onScreenDisplay.setActionBar("§r"));
  }
}

/** O pulo absurdo: reto nela, corrigindo no ar. Devolve "pegou", "errou" ou nada. */
export function voaReto(sapo, a, t) {
  if (t < 2) return void sapo.encara(a);
  const sai = !sapo.saiu;
  if (!sai && (sapo.encosta(a, 0.7) || dist(a.location, sapo.e.location) <= 1.6)) return "pegou";
  if (t > VOA_MAX) return "errou";
  const d = sub(soma(a.location, { x: 0, y: 0.6, z: 0 }), sapo.e.location), v = vezes(d, VOA / Math.max(0.01, tam(d)));
  sapo.saiu = true;
  if (!sai) sapo.encara(a);
  sapo.joga(sai ? soma(v, { x: 0, y: 0.25, z: 0 }) : v);
}

/** A disparada: até pegar, até ela morrer, sumir por 3 s, ou 1 minuto. */
export class Disparada {
  constructor(sapo, p) {
    this.p = p;
    this.ate = sapo.idade + DISPARA;
    this.perdida = 0;
  }
  /** Devolve true quando acabou. */
  tick(sapo) {
    const { p } = this, ok = sapo.alvo?.id === p.id && sapo.serve(p) && dist(p.location, sapo.e.location) < LARGOU;
    this.perdida = ok ? 0 : this.perdida + 1;
    return PEGOU.has(sapo.estado) || !vivo(p) || this.perdida >= PERDEU || sapo.idade >= this.ate;
  }
}
export const podeAgora = (sapo) => sapo.livreAgora && sapo.raiva <= 0 && !sapo.irritado && !sapo.pediuFase2 && ehJogador(sapo.alvo) && dist(sapo.alvo.location, sapo.e.location) <= LONGE;
