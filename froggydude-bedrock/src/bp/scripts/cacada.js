// A caçada que não acaba (world/Hunt, FroggyKeeper.findSpot e a autocorreção do FroggyCombatGoal): foi longe demais, ele reaparece escondido
// perto dela; ficou empacado, sai de onde está e volta pelas costas. Nunca com alguém olhando.
import { world, system, Difficulty } from "@minecraft/server";
import { chao } from "./entrada.js";
import { claro, luz } from "./mente.js";
import { dist, entre, inteiro, rumo, soma, sub, tam, tenta, vida, vidaMax } from "./util.js";

const CHAVE = "froggydude:caca", MEMORIA = 12000, LONGE = 72, DEMORA = 1200, SORTEIO = 2400, VE = 128;

// ---------------------------------------------------------------- o que cada um está vendo

const jogando = (p) => tenta(() => p.getGameMode()) !== "Spectator";
/** Esse ponto está na tela dela, sem nada na frente? `canto` = o cosseno do canto da tela. */
function ve(p, onde, canto) {
  const olho = p.getHeadLocation(), d = sub(onde, olho), l = tam(d), v = p.getViewDirection();
  return l < 1e-3 || ((d.x * v.x + d.y * v.y + d.z * v.z) / l >= canto && claro(p.dimension, olho, onde));
}
/** Alguém está vendo ele? (no escuro e de longe, não: PlayerSight; no celular deitado a tela pega uns 60 graus pra cada lado) */
export function vistoPorAlguem(sapo) {
  const l = sapo.e.location, escuro = luz(sapo.dim, sapo.e.getHeadLocation()) <= 3;
  return sapo.dim.getPlayers({ location: l, maxDistance: VE }).some((p) => jogando(p) && !(escuro && dist(p.location, l) >= 6)
    && [0.3, 1, 1.8].some((y) => ve(p, soma(l, { x: 0, y, z: 0 }), 0.5)));
}
const lugarVisto = (dim, c) => dim.getPlayers({ location: c, maxDistance: VE }).some((p) => jogando(p) && [1.4, 2.4].some((y) => ve(p, soma(c, { x: 0, y, z: 0 }), 0.2)));

/** Um lugar no chão a essa distância dela que ninguém está vendo. `costas` = só no leque atrás dela e na mesma altura. */
export function esconderijo(p, min, max, costas = false) {
  const { dimension: dim, location: l } = p, v = p.getViewDirection(), atras = Math.atan2(-v.z, -v.x);
  const coberta = !!tenta(() => dim.getBlockAbove(p.getHeadLocation(), { includePassableBlocks: false, maxDistance: 60 }));
  for (let i = 0; i < 40; i++) {
    const a = costas ? atras + entre(-80, 80) * (Math.PI / 180) : entre(0, Math.PI * 2), d = entre(min, max);
    const c = chao(dim, Math.floor(l.x + Math.cos(a) * d), Math.floor(l.y), Math.floor(l.z + Math.sin(a) * d), coberta);
    if (c && !(costas && Math.abs(c.y - l.y) > 3) && !lugarVisto(dim, c)) return c;
  }
  return null;
}

// ---------------------------------------------------------------- de quem ele está atrás (Hunt)

let sumida = 0, demora = -1, guardaEm = 0;
let atual; // { id, resta, vida }
const le = () => (atual === undefined ? (atual = tenta(() => JSON.parse(world.getDynamicProperty(CHAVE)), null) ?? null) : atual);
const guarda = () => world.setDynamicProperty(CHAVE, atual ? JSON.stringify(atual) : undefined);
function zera() {
  sumida = 0;
  demora = -1;
}
export function esquece(id) {
  if (!le() || (id && atual.id !== id)) return;
  atual = null;
  guarda();
  zera();
}
/** A cada segundo com ela à vista dele: por 10 minutos ele não larga. */
export function viu(p) {
  const nova = le()?.id !== p.id;
  atual = { ...(atual ?? {}), id: p.id, resta: MEMORIA };
  if (nova) zera();
  if (nova || system.currentTick - guardaEm >= 600) (guardaEm = system.currentTick), guarda();
}
/** A cada segundo (main.js). */
export function segue(sapos) {
  const h = le();
  if (!h) return void (sumida = 0);
  if ((h.resta -= 20) <= 0) return esquece();
  const p = world.getAllPlayers().find((x) => x.id === h.id);
  if (!p || vida(p) <= 0 || !["Survival", "Adventure"].includes(p.getGameMode()) || world.getDifficulty() === Difficulty.Peaceful) return;
  const s = sapos.values().next().value;
  if (s) h.vida = vida(s.e);
  const longe = !s || s.dim.id !== p.dimension.id || dist(s.e.location, p.location) > LONGE;
  if (!longe) return zera();
  if (s && (s.idade < (s.cheio.get(p.id) ?? 0) || !s.livreAgora || (s.alvo && s.alvo.id !== p.id))) return;
  if (demora < 0) demora = DEMORA + inteiro(SORTEIO);
  if ((sumida += 20) < demora) return;
  zera();
  if (s && vistoPorAlguem(s)) return;
  const c = esconderijo(p, 28, 44);
  if (c) reaparece(s, p, c, h.vida, sapos);
}
/** Ele agora está ali, olhando pra ela e sabendo onde ela está. */
export function reaparece(s, p, c, v, sapos) {
  const r = rumo(c, p.location), rotation = { x: 0, y: (Math.atan2(-r.x, r.z) * 180) / Math.PI };
  if (s) {
    s.chegaEm(c, rotation, p.dimension);
    return s.acha(p);
  }
  const e = p.dimension.spawnEntity("froggydude:froggydude", c);
  system.runTimeout(() => tenta(() => {
    e.setRotation(rotation);
    if (v > 0) e.getComponent("minecraft:health").setCurrentValue(Math.min(vidaMax(e), v));
    sapos.get(e.id)?.acha(p);
  }), 2);
}

// ---------------------------------------------------------------- empacado (lateWatch e lateAct)

const MUDA = 500, FOGE = 400, DE_NOVO = 1200;
/** Um por caçada: 25 s sem chegar mais perto, muda o caminho; mais 20 s, sai escondido e volta nas costas dela. */
export class Demora {
  constructor() {
    this.a = null;
    this.pode = 0;
  }
  zera(a, d, t) {
    this.a = a;
    this.menor = d;
    this.em = t;
    this.fase = 0;
  }
  /** Devolve true se ele acabou de mudar de lugar. */
  tick(sapo, a, d) {
    const t = sapo.idade;
    if (a !== this.a) this.zera(a, d, t);
    if (t % 20 === 0 && (d <= 4 || d < this.menor - 2)) {
      if (d > 4) this.fase = 0;
      this.menor = Math.min(this.menor, d);
      this.em = t;
    }
    const passou = t - this.em;
    if (this.fase === 0) {
      if (passou < MUDA) return false;
      this.fase = 1;
      this.em = t;
      this.menor = d;
      sapo.caminho = null;
      sapo.escalaEm = sapo.barrado = 0;
      sapo.mente.pensa = `autocorreção: demorando demais pra chegar em ${a.name}: mudando o caminho`;
      return false;
    }
    if (passou < FOGE || t < this.pode || t % 20 || vistoPorAlguem(sapo)) return false;
    const c = esconderijo(a, 10, 18, true);
    if (!c) {
      this.pode = t + 100;
      return false;
    }
    const r = rumo(c, a.location);
    sapo.chegaEm(c, { x: 0, y: (Math.atan2(-r.x, r.z) * 180) / Math.PI }, a.dimension);
    this.zera(a, dist(c, a.location), t);
    this.pode = t + DE_NOVO;
    sapo.mente.pensa = `autocorreção: empacado longe de ${a.name}; saí escondido e voltei nas costas dela`;
    return true;
  }
}
