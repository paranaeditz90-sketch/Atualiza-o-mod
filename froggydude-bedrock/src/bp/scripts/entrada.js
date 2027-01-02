// A entrada dele (FroggydudeEntity INTRO + client/cutscene/IntroCamera): na primeira vez neste mundo ele surge parado na frente de quem
// joga, olhando; aos 2,5 s a câmera corta pra trás dele, baixinha, e ele uiva pro céu. Depois disso, corre atrás de quem assistiu.
import { world, EasingType, HudVisibility } from "@minecraft/server";
import { diz } from "./ajustes.js";
import { posa, prende, solta } from "./presa.js";
import { toca } from "./som.js";
import { bateu, dist, entre, giro, rumo, soma, sub, tam, tenta, vazado, ve, vezes, vivo } from "./util.js";

const UIVO = 50, FIM = 84;
/** Quanto ele tem de altura, e onde fica a câmera do 2º plano (IntroCamera): atrás, do lado esquerdo, baixo; mirando na frente e no alto. */
const ALTO = 1.95, ATRAS = 1.5, LADO = 0.8, BAIXO = 0.35, FRENTE = 3, CIMA = 6.5;
/** Qual FroggyDude é o do mundo (main.js). */
export const REGISTRO = "froggydude:qual";
const FEITA = "froggydude:entrada", FALTA = "entrada";

/** Ele acabou de chegar neste mundo. A entrada é do primeiro (FroggyKeeper.onJoin); num mundo que já tinha ele antes da V8, não tem mais. */
export function chegou(e, jaTinha) {
  const feita = world.getDynamicProperty(FEITA) ?? jaTinha;
  world.setDynamicProperty(FEITA, feita);
  if (!feita) tenta(() => e.setDynamicProperty(FALTA, true));
}
export const falta = (e) => !!tenta(() => e.getDynamicProperty(FALTA), false);
/** O próximo que chegar vai fazer a entrada? (pro "entrou no jogo" sair na hora dela, e não duas vezes) */
export const vaiEntrar = () => !(world.getDynamicProperty(FEITA) ?? world.getDynamicProperty(REGISTRO));

/** Quem vai assistir: o mais perto (até 64 blocos), jogando de verdade e acordado. */
export function plateia(sapo) {
  const eu = sapo.e.location, l = sapo.dim.getPlayers({ location: eu, maxDistance: 64 }).filter((p) => sapo.serve(p) && !p.isSleeping);
  return l.sort((a, b) => dist(a.location, eu) - dist(b.location, eu))[0];
}

// ---------------------------------------------------------------- onde ele surge (FroggyKeeper.findSpot, à vista)

const FROUXO = /leaves|fence|wall$|_wall_|pane|bars|chain|slab|stairs|chest|_bed$|cactus|lantern|_door|trapdoor|magma|campfire|snow_layer|carpet/;
const vago = (b) => vazado(b) && !b.isLiquid;
const firme = (b) => !!b && !vazado(b) && !(FROUXO.test(b.typeId) && !/double_slab/.test(b.typeId));
/** Chão firme com 3 de ar em cima nessa coluna: de cima pra baixo ou, com ela embaixo da terra, do mais perto da altura dela. */
export function chao(dim, x, y, z, perto) {
  for (let i = 0; i <= 28; i++) {
    const dy = perto ? (i & 1 ? (i + 1) / 2 : -i / 2) : 10 - i;
    if (dy > 10 || dy < -14) continue;
    const b = tenta(() => dim.getBlock({ x, y: y + dy, z }));
    if (b && firme(tenta(() => b.below())) && [0, 1, 2].every((n) => vago(tenta(() => b.above(n))))) return { x: x + 0.5, y: b.y, z: z + 0.5 };
  }
  return null;
}
/** De 3,5 a 5 blocos dela, num leque de uns 70 graus na frente e sem nada tapando; sem lugar assim, qualquer lado serve. */
export function naFrente(p) {
  const l = p.location, dim = p.dimension, olho = p.getHeadLocation(), v = p.getViewDirection(), frente = Math.atan2(v.z, v.x);
  const coberta = !!tenta(() => dim.getBlockAbove(olho, { includePassableBlocks: false, maxDistance: 40 }));
  for (const livre of [false, true]) {
    for (let i = 0; i < 40; i++) {
      const a = livre ? entre(0, Math.PI * 2) : frente + entre(-0.6, 0.6), d = entre(3.5, 5);
      const c = chao(dim, Math.floor(l.x + Math.cos(a) * d), Math.floor(l.y), Math.floor(l.z + Math.sin(a) * d), coberta);
      if (!c) continue;
      const cara = soma(c, { x: 0, y: 1.4, z: 0 }), pra = sub(cara, olho);
      if (livre || ((pra.x * v.x + pra.y * v.y + pra.z * v.z) / tam(pra) >= 0.2 && ve(dim, olho, cara))) return c;
    }
  }
  return null;
}

// ---------------------------------------------------------------- a cena

export class Entrada {
  constructor(sapo, p) {
    this.sapo = sapo;
    this.p = p;
    this.t = 0;
    const onde = naFrente(p);
    // sem lugar na frente, só se já estiver perto; senão ele tenta de novo daqui a pouco
    this.ok = !!onde || dist(sapo.e.location, p.location) <= 24;
    if (!this.ok) return;
    if (onde) sapo.e.teleport(onde);
    world.setDynamicProperty(FEITA, true); // (se o mundo fechar no meio da cena, ele faz de novo: a marca nele só sai no fim)
    this.encara();
    if (prende(p, sapo)) tenta(() => p.onScreenDisplay.setHudVisibility(HudVisibility.Hide)); // a conversa fica: o "entrou no jogo" faz parte
    posa(p, "vitima_sumida", [p]);
    diz(p, "join");
  }
  encara() {
    this.sapo.vira((this.frente = rumo(this.sapo.e.location, this.p.location, this.frente)));
  }
  /** Devolve true quando acabou. */
  tick() {
    const { sapo, p } = this, t = this.t++;
    sapo.voz.mudo(10); // nenhuma fala solta por cima
    sapo.para();
    if (t >= FIM || !sapo.segura(p) || !vivo(p)) return true;
    if (t < UIVO) this.encara();
    if (t === UIVO) toca(sapo.dim, sapo.e.location, "froggydude.intro_howl", { volume: 1.8 });
    this.camera(t);
    return false;
  }
  camera(t) {
    const { sapo, p } = this, f = sapo.e.location;
    let onde, mira;
    if (t < UIVO) {
      // do olho dela (um pouco à frente), nele: a cara dele um pouco acima do meio da tela
      const olho = p.getHeadLocation();
      mira = soma(f, { x: 0, y: ALTO * 0.72, z: 0 });
      onde = soma(olho, vezes(rumo(olho, mira), 0.6));
    } else {
      const h = this.frente, de = soma(f, { x: 0, y: 1, z: 0 });
      mira = soma(soma(f, vezes(h, FRENTE)), { x: 0, y: CIMA, z: 0 });
      onde = soma(soma(f, vezes(h, -ATRAS)), { x: h.z * LADO, y: BAIXO, z: -h.x * LADO });
      const pra = sub(onde, de), n = tam(pra);
      const r = tenta(() => sapo.dim.getBlockFromRay(de, vezes(pra, 1 / n), { maxDistance: n, includePassableBlocks: false }));
      if (r) onde = soma(bateu(r), vezes(pra, -0.2 / n)); // parede no meio: para antes dela
    }
    // corte seco no começo dos dois planos; depois só acompanha se alguém saiu do lugar
    const corte = t === 0 || t === UIVO;
    if (!corte && dist(onde, this.onde) < 0.01 && dist(mira, this.mira) < 0.01) return;
    this.onde = onde;
    this.mira = mira;
    const d = sub(mira, onde), rotation = { x: (-Math.atan2(d.y, Math.hypot(d.x, d.z)) * 180) / Math.PI, y: giro(d) };
    tenta(() => p.camera.setCamera("minecraft:free", { location: onde, rotation, ...(corte ? {} : { easeOptions: { easeTime: 0.05, easeType: EasingType.Linear } }) }));
  }
  acaba() {
    if (!tenta(() => this.p.isValid, false)) return void (this.sapo.falta = true); // saiu do mundo no meio: fica pra próxima
    solta(this.p);
    tenta(() => this.sapo.e.setDynamicProperty(FALTA, undefined));
  }
}
