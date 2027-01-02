// A raiva do céu (entity/SkyRage e client/SkyRageClient do Java): morreu de verdade, sem renascer, e 30% das vezes ele não aceita. Sobe
// girando até 32 blocos acima de quem matou enquanto profetiza (17 s), avisa, e mergulha. Acertou, para na cara da pessoa e acabou pra ela;
// errou (dá pra desviar quando ele trava a mira), abre uma cratera e fica 4 s tonto: a única hora em que apanha.
import { world, EntityDamageCause, GameMode } from "@minecraft/server";
import { texto } from "./ajustes.js";
import { treme } from "./presa.js";
import { jato, poca } from "./sangue.js";
import { calaPra, toca, tocaPra } from "./som.js";
import { tinge } from "./tela.js";
import { fragil } from "./terreno.js";
import { ceu, cl, dist, giro, plano, soma, sub, tam, tenta, vazado, vezes, vivo } from "./util.js";

// ---------------------------------------------------------------- SkyRage.java (ticks e blocos)
export const CHANCE = 0.3;
const PARADO = 74, PROFECIA = 342, AVISO = 24, GRITO = 49, DEITA = 80, GIRA = (360 * 3.5) / (PROFECIA - PARADO), GIRA_LA = 1.6;
const ALTO = 32, LONGE = 24, MERGULHO = 20, RAPIDO = [1.2, 5], TRAVA = 5, TRAVA_TICKS = 6, PEGA = 1, MAX = 160, ONDA = 2.2, ONDA_T = 5;
const CARA = 24, AFUNDA = 0.15, POUSA = 6, POUSADO = 40, TONTO = 80, ALCANCE = 64, SUMIU = 160, COMIDA = 7;
const ALERTA = String.fromCharCode(0xec00);

const som3 = (p, nome) => tenta(() => p.getComponent("minecraft:player." + nome));
const jogando = (p) => tenta(() => p.getGameMode()) !== GameMode.Spectator;

/** Dá pra começar aqui? (céu de verdade em cima dele e quem matou por perto) */
export function da(sapo, p) {
  const l = sapo.e.location;
  return sapo.serve(p) && dist(p.location, l) <= ALCANCE && ceu(sapo.dim, { ...l, y: l.y + 1 });
}

/** Volta a cair e a bater nas coisas. */
export function pesa(e) {
  e.setDynamicProperty("voando", undefined);
  e.triggerEvent("froggydude:pousa");
}

export class RaivaDoCeu {
  constructor(sapo, p) {
    this.sapo = sapo;
    this.p = p;
    this.t = 0;
    this.fase = "sobe";
    this.onde = { ...sapo.e.location };
    this.rodou = sapo.e.getRotation().y;
    this.fogem = sapo.dim.getPlayers().filter((q) => jogando(q) && (q.id === p.id || dist(q.location, this.onde) <= ALCANCE));
    // a profecia toca dentro da cabeça de cada um: correndo, ela não fica pra trás
    for (const q of this.fogem) tocaPra(q, "froggydude.sky_prophecy");
    toca(sapo.dim, soma(this.onde, { x: 0, y: 1, z: 0 }), "froggydude.contort_crack", { volume: 3, pitch: 0.8 });
    sapo.e.setDynamicProperty("voando", true); // (se o mundo fechar agora, ele volta a ter peso ao abrir)
    sapo.e.triggerEvent("froggydude:voa");
    sapo.pose("sky_tip");
  }
  /** Só tonto ele apanha. */
  get apanha() {
    return this.fase === "tonto";
  }
  vale() {
    const { p, sapo } = this;
    return vivo(p) && sapo.serve(p) && dist(p.location, sapo.e.location) < SUMIU;
  }
  /** Devolve true quando acabou. */
  tick() {
    const t = ++this.t;
    if (this.acertou === undefined && this.avisou) this.folego();
    if (this.acertou === undefined && this.fase !== "tonto" && this.fase !== "desce" && !this.vale()) {
      this.para();
      this.fase = "desce";
      this.sapo.pose("sky_rise");
    }
    if (this.avisou && this.avisa > 0) this.escreve(--this.avisa);
    return this[this.fase](t);
  }

  // ---------------------------------------------------------------- subindo

  sobe(t) {
    const { sapo, p } = this;
    if (t < DEITA) sapo.pose("sky_tip");
    else sapo.pose("sky_rise");
    if (t < PARADO) return void this.vai(this.onde, this.rodou);
    if (!this.de) {
      this.de = { ...this.onde };
      const v = p.getViewDirection(), l = plano(v);
      this.lado = l < 0.01 ? { x: 0, y: 0, z: 1 } : { x: v.x / l, y: 0, z: v.z / l };
    }
    const l = p.location, k = cl((t - PARADO) / (PROFECIA - PARADO), 0, 1), e = k * k * (3 - 2 * k);
    const la = { x: l.x + this.lado.x * LONGE, y: Math.min(l.y + ALTO, sapo.dim.heightRange.max - 8), z: l.z + this.lado.z * LONGE };
    this.rodou += t < PROFECIA ? GIRA : GIRA_LA;
    this.vai(soma(this.de, vezes(sub(la, this.de), e)), this.rodou);
    if (t >= PROFECIA && !this.avisou) {
      this.avisou = true;
      this.avisa = AVISO + GRITO;
    }
    if (t >= PROFECIA + AVISO) this.desaba();
  }
  /** Subindo ele vai por velocidade (o cliente alisa); se um bloco ou o jogo segurou, vai no lugar certo na marra. */
  vai(onde, y) {
    const { e } = this.sapo, falta = sub(onde, e.location);
    this.onde = onde;
    e.clearVelocity();
    if (tam(falta) > 0.9) tenta(() => e.teleport(onde));
    else e.applyImpulse(falta);
    e.setRotation({ x: 0, y: ((y + 540) % 360) - 180 });
  }
  poe(onde, y) {
    const { e } = this.sapo;
    this.onde = onde;
    e.clearVelocity();
    tenta(() => e.teleport(onde, { rotation: { x: 0, y } }));
  }
  praEla(de) {
    const d = sub(this.p.location, de);
    return plano(d) < 0.01 ? this.p.getRotation().y + 180 : giro(d);
  }

  // ---------------------------------------------------------------- mergulhando

  desaba() {
    const { sapo, p } = this;
    this.fase = "mergulha";
    this.m = 0;
    this.base = { ...this.onde };
    this.rapidez = cl(dist(this.base, soma(p.location, { x: 0, y: 1, z: 0 })) / MERGULHO, ...RAPIDO);
    sapo.pose("sky_dive");
    sapo.abre(60);
    if (sapo.raiva <= 0) sapo.raiva = 400;
    for (const q of sapo.dim.getPlayers()) if (q.id === p.id || dist(q.location, this.onde) < 128) tocaPra(q, "froggydude.sky_scream");
  }
  mergulha() {
    const { sapo, p } = this, m = ++this.m, k = p.location;
    let v = this.antes ? { x: k.x - this.antes.x, y: 0, z: k.z - this.antes.z } : { x: 0, y: 0, z: 0 };
    this.antes = { ...k };
    if (plano(v) > 0.6) v = vezes(v, 0.6 / plano(v));
    const peito = soma(k, { x: 0, y: 1, z: 0 }), la = soma(peito, vezes(v, Math.min(30, dist(this.base, peito) / this.rapidez)));
    const perto = Math.max(TRAVA, this.rapidez * TRAVA_TICKS);
    if (!this.trava && dist(this.base, la) <= perto) this.trava = la; // daqui em diante dá pra desviar
    const mira = this.trava ?? la, d = sub(mira, this.base), n = tam(d);
    if (this.trava && n <= this.rapidez * 1.5) {
      this.m = 0;
      if (Math.hypot(k.x - mira.x, k.z - mira.z) <= PEGA && Math.abs(k.y + 1 - mira.y) < 2.5) return this.achou();
      this.fase = "errou";
      return;
    }
    if (n > 1e-4) this.rumo = vezes(d, 1 / n);
    this.base = soma(this.base, vezes(this.rumo, Math.min(n, this.rapidez)));
    // a onda: ele vem serpenteando, e endireita perto
    const r = this.rumo, sobe = { x: -r.x * r.y, y: 1 - r.y * r.y, z: -r.z * r.y }, s = tam(sobe);
    const onda = ONDA * Math.sin((2 * Math.PI * m) / ONDA_T) * cl((dist(this.base, mira) - perto) / 4, 0, 1);
    const onde = soma(this.base, s < 0.01 ? { x: 0, y: onda, z: 0 } : vezes(sobe, onda / s));
    this.poe(onde, this.praEla(this.base));
    const b = tenta(() => sapo.dim.getBlock(soma(onde, { x: 0, y: 1, z: 0 })));
    if (b && !vazado(b)) tenta(() => sapo.dim.spawnParticle("froggydude:poeira", b.center()));
  }
  achou() {
    this.fase = "cola";
    this.sapo.pose("run_frenzy");
    this.avisa = 0;
    tenta(() => this.p.onScreenDisplay.setActionBar("§r"));
    tenta(() => this.p.teleport(this.p.location, { rotation: { x: 0, y: this.p.getRotation().y }, keepVelocity: true })); // olhando reto: a cara dele
    tinge(this.p, 26);
  }
  /** Na cara dela: um tico pro lado, afundado. */
  cara() {
    const { p } = this, v = p.getViewDirection(), l = plano(v), f = l < 0.01 ? { x: 0, z: 1 } : { x: v.x / l, z: v.z / l }, o = p.location;
    return { x: o.x + f.x * 0.45 + f.z * 0.12, y: o.y - AFUNDA, z: o.z + f.z * 0.45 - f.x * 0.12 };
  }
  cola() {
    const c = this.cara(), d = sub(c, this.base), n = tam(d), passo = Math.max(1.2, this.rapidez * 1.5);
    if (++this.m > MAX || n <= passo) {
      this.fase = "encara";
      this.m = 0;
      return void this.poe(c, this.praEla(c));
    }
    this.base = soma(this.base, vezes(d, passo / n));
    this.poe(this.base, this.praEla(this.base));
  }
  encara() {
    const c = this.cara(), m = ++this.m;
    this.poe(c, this.praEla(c));
    if (m % 4 === 1) treme(this.p, 0.6 + (2.4 * m) / CARA, 5); // a câmera treme cada vez mais
    if (m >= CARA) this.mata();
  }
  mata() {
    const { sapo, p } = this, onde = { ...p.location };
    this.fase = "pousa";
    this.acertou = this.t;
    this.m = 0;
    this.para(p);
    toca(sapo.dim, onde, "froggydude.sky_land", { volume: 3 });
    toca(sapo.dim, onde, "froggydude.crack", { volume: 2.5, pitch: 0.9 });
    jato(sapo.dim, soma(onde, { x: 0, y: 0.8, z: 0 }), { x: 0, y: 1.2, z: 0 }, 60, 5);
    poca(sapo.dim, onde, 1.3);
    sapo.batendo = true; // (um totem na mão ainda salva, como no Java)
    tenta(() => p.applyDamage(100000, { cause: EntityDamageCause.entityAttack, damagingEntity: sapo.e }));
    sapo.batendo = false;
  }
  pousa() {
    const m = ++this.m;
    if (m < POUSA) return void this.poe(this.onde, this.sapo.e.getRotation().y);
    if (m === POUSA) {
      this.poe(this.chao(this.onde), this.sapo.e.getRotation().y);
      pesa(this.sapo.e);
      this.sapo.pose("rage_idle");
    }
    return m >= POUSA + POUSADO;
  }
  /** O chão embaixo, até 6 blocos. */
  chao(l, max = 6) {
    const r = tenta(() => this.sapo.dim.getBlockBelow({ x: l.x, y: l.y + 0.6, z: l.z }, { maxDistance: max + 1, includePassableBlocks: false }));
    return r ? { x: l.x, y: r.y + 1, z: l.z } : l;
  }

  // ---------------------------------------------------------------- errou

  /** Ela desviou: segue reto até bater no chão. */
  errou() {
    const { sapo } = this, n = soma(this.base, vezes(this.rumo, Math.max(1.2, this.rapidez * 1.5)));
    // de 1 em 1 bloco: a 7 por tick ele passava por dentro de uma laje sem ver
    const d = sub(n, this.base), passos = Math.ceil(tam(d));
    for (let i = 1; i <= passos; i++) {
      const q = soma(this.base, vezes(d, i / passos)), b = tenta(() => sapo.dim.getBlock(q));
      if ((b && !vazado(b)) || q.y <= sapo.dim.heightRange.min + 1 || ++this.m > MAX * 6) return this.espatifa(soma(this.base, vezes(d, (i - 1) / passos)));
    }
    this.base = n;
    this.poe(n, sapo.e.getRotation().y);
  }
  espatifa(em) {
    const { sapo } = this, { dim } = sapo, b = this.chao(em), c = { x: Math.floor(b.x), y: Math.floor(b.y + 0.01), z: Math.floor(b.z) };
    if (tenta(() => world.gameRules.mobGriefing, true)) {
      for (let x = -2; x <= 2; x++) for (let z = -2; z <= 2; z++) {
        const q = x * x + z * z;
        if (q <= 5) for (let y = 1; y <= (q <= 1 ? 2 : 1); y++) {
          const k = tenta(() => dim.getBlock({ x: c.x + x, y: c.y - y, z: c.z + z }));
          if (fragil(k)) tenta(() => k.setType("minecraft:air"));
        }
      }
    }
    const onde = this.chao({ ...b, y: b.y + 0.1 });
    this.poe(onde, sapo.e.getRotation().y);
    tenta(() => dim.spawnParticle("minecraft:huge_explosion_emitter", soma(onde, { x: 0, y: 0.5, z: 0 })));
    for (let i = 0; i < 10; i++) tenta(() => dim.spawnParticle("froggydude:poeira", soma(onde, { x: Math.random() * 4 - 2, y: 0.1, z: Math.random() * 4 - 2 })));
    for (let i = 0; i < 12; i++) tenta(() => dim.spawnParticle("minecraft:campfire_smoke_particle", soma(onde, { x: Math.random() * 3 - 1.5, y: 0.3, z: Math.random() * 3 - 1.5 })));
    toca(dim, onde, "froggydude.sky_land", { volume: 4, pitch: 0.8 });
    toca(dim, onde, "froggydude.estouro", { volume: 3, pitch: 0.7 });
    for (const q of dim.getPlayers({ location: onde, maxDistance: 6 })) {
      const d = sub(q.location, onde), l = plano(d), r = l < 0.01 ? { x: 1, z: 0 } : { x: d.x / l, z: d.z / l };
      if (jogando(q)) tenta(() => q.applyKnockback({ x: r.x * 0.9, z: r.z * 0.9 }, 0.45));
    }
    this.para();
    this.fase = "tonto";
    this.m = 0;
    pesa(sapo.e);
    sapo.pose("tired");
  }
  tonto() {
    return ++this.m >= TONTO;
  }
  /** Quem matou ele morreu, saiu ou virou criativo: desce de volta. */
  desce() {
    const l = this.onde, c = tenta(() => this.sapo.dim.getBlockBelow({ x: l.x, y: l.y + 0.1, z: l.z }, { includePassableBlocks: false })), y = Math.max(c ? c.y + 1 : l.y - 60, l.y - 0.9);
    this.vai({ x: l.x, y, z: l.z }, this.rodou);
    return !c ? ++this.m > MAX : y <= c.y + 1.01;
  }

  // ---------------------------------------------------------------- quem foge

  /** Ninguém cansa de correr enquanto ele vem. */
  folego() {
    for (const q of this.fogem) {
      if (!vivo(q)) continue;
      tenta(() => som3(q, "exhaustion").setCurrentValue(0));
      const c = som3(q, "hunger");
      if (c && c.currentValue < COMIDA) tenta(() => c.setCurrentValue(COMIDA));
    }
  }
  escreve(falta) {
    if (falta % 5 && falta !== AVISO + GRITO - 1) return;
    const cor = Math.floor(falta / 5) % 2 ? "§c" : "§4";
    for (const q of this.fogem) if (tenta(() => q.isValid, false)) tenta(() => q.onScreenDisplay.setActionBar(falta ? { rawtext: [{ text: `§f${ALERTA} §c` }, texto(q, "skyrage.title"), { text: ` §f${ALERTA}\n§l${cor}` }, texto(q, "skyrage.run")] } : "§r"));
  }
  /** Cala a profecia e apaga o aviso. */
  para(menos) {
    this.avisa = 0;
    for (const q of this.fogem) {
      if (!tenta(() => q.isValid, false)) continue;
      calaPra(q, "froggydude.sky_prophecy");
      if (q.id !== menos?.id) tenta(() => q.onScreenDisplay.setActionBar("§r"));
    }
  }
  /** Acabou (bem ou no meio): volta a ter peso. */
  limpa() {
    if (this.fase !== "tonto" && this.fase !== "pousa") this.para();
    tenta(() => pesa(this.sapo.e));
  }
}
