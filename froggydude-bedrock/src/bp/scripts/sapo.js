// O FroggyDude: estados, caça e golpes. Os tempos (em ticks), alcances e danos são os do mod Java
// (FroggyState, FroggyCombatGoal, FroggyFrenzyGoal).
import { GameMode, EntityDamageCause } from "@minecraft/server";
import { ANIM } from "./gerado.js";
import { Voz, toca } from "./som.js";
import { fere, jato, poca, sangra } from "./sangue.js";
import { Gancho, camera, derruba, ponto, presoPor, solta, treme } from "./presa.js";
import {
  altura, ceu, chance, cl, dist, ehJogador, entre, giro, inteiro, livre, peito, plano, rumo, soma, sub, tam, tenta, ve, vezes, vida, vidaMax, vivo,
} from "./util.js";

export const ALVO = "froggydude_alvo";
const VER = 48;
const DURA = { BITE: 12, TONGUE_WHIP: 14, TONGUE_GRAB: 16, TONGUE_CAPTURE: 70, JUMP_PIN: 20, HIGH_JUMP: 32, SKY_DROP: 80 };
const DESCANSO = { BITE: 25, TONGUE_WHIP: 140, TONGUE_GRAB: 220, TONGUE_CAPTURE: 320, JUMP_PIN: 180, HIGH_JUMP: 240, SKY_DROP: 500 };
const PESO = { BITE: 3, JUMP_PIN: 3, HIGH_JUMP: 2, SKY_DROP: 2, TONGUE_WHIP: 1, TONGUE_GRAB: 1, TONGUE_CAPTURE: 1 };
export const GOLPES = Object.keys(DURA);
const POSE = {
  BITE: "bite", TONGUE_WHIP: "tongue_whip", TONGUE_GRAB: "tongue_grab", TONGUE_CAPTURE: "tongue_capture", JUMP_PIN: "jump_pin",
  HIGH_JUMP: "high_jump", SKY_DROP: "sky_drop", PIN_HOLD: "pin_hold", SMASH: "smash", CONTORTING: "contort", ROAR: "roar", FEAST: "feed_mob", FLIP_UP: "feast_flip", ESCALA: "climb",
};
const lingua = (s) => s.startsWith("TONGUE");
const golpe = (s) => s in DURA;
// o bote baixo e o alto: impulso pra cima, ticks no ar, tick em que sai do chão
const BOTE = { JUMP_PIN: { vy: 0.4, ar: 11, sai: 4, min: 2.5, max: 7.5 }, HIGH_JUMP: { vy: 0.62, ar: 16, sai: 6, min: 3.5, max: 10 } };
const CEU = { vy: 2.8, sai: 11, min: 7, max: 20 };
const LONGE_PIN = 1.9, LONGE_SMASH = 1.5;
const PIN = 100, SMASH = 132;
const RAIVA = 1.6, FASE2 = 600;
const COMIDA = ["villager", "villager_v2", "pig", "cow", "sheep", "chicken", "panda", "rabbit", "goat", "horse", "donkey", "zombie", "husk", "blaze", "llama", "wolf", "fox"].map((x) => "minecraft:" + x);

export class Sapo {
  constructor(e) {
    this.e = e;
    this.idade = 0;
    this.estado = "IDLE";
    this.t = 0;
    this.voz = new Voz(this);
    this.pronto = {};
    this.ataqueEm = 0;
    this.linguaEm = 0;
    this.ultimo = null;
    this.alvo = null;
    this.perdeu = 0;
    this.velAlvo = { x: 0, y: 0, z: 0 };
    this.andando = 0;
    this.cacando = 0;
    this.raiva = 0; // ticks que faltam da fase 2
    this.cansado = 0;
    this.raivaEm = 0;
    this.fase2 = !!tenta(() => e.getDynamicProperty("fase2"), false);
    this.boca_ = 0;
    this.tipo = 0;
    this.tipoAte = 0;
    this.semQueda = 0;
    this.fome = 1200; // com quantos ticks de vida ele volta a caçar bicho
    this.faminto = () => this.idade >= this.fome || !!tenta(() => e.hasTag("froggydude_fome"));
    this.forcado = null;
    this.batendo = false;
    this.barrado = 0;
    this.falaCaca = 0;
    this.dor = 0;
  }
  get dim() {
    return this.e.dimension;
  }
  get livreAgora() {
    return this.estado === "IDLE" || this.estado === "CHASE";
  }
  boca() {
    const l = this.e.location;
    return { x: l.x, y: l.y + 1.7, z: l.z };
  }
  abre(ticks) {
    this.boca_ = Math.max(this.boca_, this.idade + ticks);
  }
  muda(estado) {
    this.estado = estado;
    this.t = 0;
    this.fez1 = this.fez2 = this.saiu = false;
    this.modo(estado === "CHASE" ? "caca" : estado === "IDLE" ? "livre" : "cena");
    if (POSE[estado]) this.pose(POSE[estado]);
    if (!lingua(estado)) this.lingua(0);
  }
  modo(m) {
    if (m === "cena") this.corre(0); // nas cenas ele nem tem navegação (entities/froggydude.json): senão terminava o caminho deslizando
    if (m === this.modoAgora) return;
    this.modoAgora = m;
    this.e.triggerEvent("froggydude:" + m);
  }
  pose(nome) {
    if (nome === this.poseAgora) return;
    this.poseAgora = nome;
    this.e.setProperty("froggydude:anim", ANIM[nome]);
  }
  lingua(blocos) {
    const v = cl(blocos, 0, 14);
    if (Math.abs(v - (this.linguaAgora ?? -1)) < 0.02) return;
    this.linguaAgora = v;
    this.e.setProperty("froggydude:lingua", v);
  }
  ritmo(v) {
    if (Math.abs(v - (this.ritmoAgora ?? 1)) < 0.01) return;
    this.ritmoAgora = v;
    this.e.setProperty("froggydude:ritmo", v);
  }
  vira(d) {
    this.e.setRotation({ x: 0, y: giro(d) });
  }
  encara(a) {
    this.vira(rumo(this.e.location, a.location));
  }
  para() {
    const v = this.e.getVelocity();
    this.e.clearVelocity();
    if (v.y < 0) this.e.applyImpulse({ x: 0, y: Math.max(v.y, -0.6), z: 0 });
  }
  joga(v) {
    this.e.clearVelocity();
    this.e.applyImpulse(v);
    this.semQueda = this.idade + 200;
  }
  /** "bpt" blocos por tick no chão. A conta é a mesma do Java: velocidade = 2,15 x atributo² (medida no servidor). */
  corre(bpt) {
    const v = Math.sqrt(bpt / 2.15);
    if (Math.abs(v - (this.velAgora ?? -1)) < 0.004) return;
    this.velAgora = v;
    this.e.getComponent("minecraft:movement").setCurrentValue(v);
  }

  // ---------------------------------------------------------------- cada tick

  tick() {
    this.idade++;
    this.t++;
    if (vida(this.e) <= 0) return;
    this.pele();
    if (this.raiva > 0 && --this.raiva === 0) this.cansa();
    if (this.cansado > 0) this.cansado--;
    this.medeAlvo();
    switch (this.estado) {
      case "IDLE":
        return this.aToa();
      case "CHASE":
        return this.caca();
      case "PIN_HOLD":
        return this.come();
      case "SMASH":
        return this.marreta();
      case "CONTORTING":
      case "ROAR":
        return this.muda2();
      case "FEAST":
      case "FLIP_UP":
        return this.banquete();
      case "ESCALA":
        return this.escala();
      default:
        return this.ataca();
    }
  }

  /** Sangue pela vida, o tipo do estrago e a boca aberta (updateGoreStage, SkinVariant). */
  pele() {
    const pct = vida(this.e) / vidaMax(this.e);
    const g = Math.max(pct > 0.75 ? 0 : pct > 0.5 ? 1 : pct > 0.25 ? 2 : 3, this.tipo === 2 ? 1 : 0);
    if (this.tipo && this.idade > this.tipoAte) this.tipo = 0;
    const aberta = this.idade < this.boca_ || (this.raiva > 0 && this.estado === "CHASE") ? 1 : 0;
    const n = this.tipo * 8 + g * 2 + aberta;
    if (n === this.peleAgora) return;
    this.peleAgora = n;
    this.e.setProperty("froggydude:skin", n);
  }
  estraga(tipo) {
    this.tipo = tipo;
    this.tipoAte = this.idade + 1200;
  }

  // ---------------------------------------------------------------- quem ele caça

  serve(p) {
    if (!vivo(p) || p.dimension.id !== this.dim.id) return false;
    if (!ehJogador(p)) return true;
    const m = p.getGameMode();
    return m === GameMode.Survival || m === GameMode.Adventure;
  }
  procura() {
    const eu = this.e.location, olho = this.e.getHeadLocation();
    let melhor = null, d0 = VER;
    for (const p of this.dim.getPlayers({ location: eu, maxDistance: VER })) {
      const d = dist(p.location, eu);
      if (d >= d0 || !this.serve(p)) continue;
      if (d > 14 && !ve(this.dim, olho, p.getHeadLocation())) continue; // de perto ele sente o cheiro
      melhor = p;
      d0 = d;
    }
    if (melhor || !this.faminto()) return melhor;
    // sem ninguém e com fome: um bicho
    for (const type of COMIDA) {
      const b = this.dim.getEntities({ type, location: eu, maxDistance: 16, closest: 1 })[0];
      if (b && dist(b.location, eu) < d0 && ve(this.dim, olho, peito(b))) {
        melhor = b;
        d0 = dist(b.location, eu);
      }
    }
    return melhor;
  }
  mira(a) {
    if (this.alvo === a) return;
    if (this.alvo) tenta(() => this.alvo.removeTag(ALVO));
    this.alvo = a;
    this.antes = null;
    this.velAlvo = { x: 0, y: 0, z: 0 };
    if (a) {
      tenta(() => a.addTag(ALVO));
      this.perdeu = this.idade;
    }
  }
  medeAlvo() {
    const a = this.alvo;
    if (!a) return;
    if (!this.serve(a) || dist(a.location, this.e.location) > 90) {
      this.mira(null);
      return;
    }
    const l = a.location;
    if (this.antes) {
      const v = sub(l, this.antes);
      if (tam(v) < 4) this.velAlvo = soma(vezes(this.velAlvo, 0.7), vezes(v, 0.3));
    }
    this.antes = { ...l };
  }

  aToa() {
    const v = plano(this.e.getVelocity());
    if (v > 0.02) this.andando = 8;
    else if (this.andando > 0) this.andando--;
    this.corre(0.11);
    this.pose(this.andando > 0 ? "walk" : "idle");
    if (this.idade % 10 === 0) {
      const a = this.procura();
      if (a) {
        this.mira(a);
        this.muda("CHASE");
        this.ataqueEm = this.idade + 12;
        if (ehJogador(a)) this.voz.fala("SPOT") || this.voz.ribbit();
        return;
      }
    }
    if (this.idade % 160 === 0 && chance(0.4)) chance(0.3) ? this.voz.fala("HUNGRY") : this.voz.som("froggydude.ambient", 40) || this.voz.ribbit();
  }

  // ---------------------------------------------------------------- a caçada

  caca() {
    const a = this.alvo;
    if (!a) {
      this.voz.fala("WANTS_MORE");
      return this.muda("IDLE");
    }
    if (this.querFase2()) return this.comecaFase2();
    const eu = this.e.location, l = a.location, d = dist(eu, l);
    const vejo = ve(this.dim, this.e.getHeadLocation(), peito(a));
    if (vejo || d < 16) this.perdeu = this.idade;
    else if (this.idade - this.perdeu > 400) {
      this.mira(null);
      return;
    }
    // mais rápido que ela sempre, só um pouco (na fase 2, bem mais): FroggyCombatGoal.chaseSpeed
    const dela = plano(this.velAlvo);
    let v = Math.min(1, Math.max(0.355, dela) * (this.raiva > 0 ? 1.5 : 1.25));
    if (this.cansado > 0) v *= 0.6;
    this.corre(d > 2 ? v : 0); // colado nela ele para (senão entrava dentro dela)
    const meu = plano(this.e.getVelocity());
    if (meu > 0.02) this.andando = 8;
    else if (this.andando > 0) this.andando--;
    // parou de andar e tem parede na frente: sobe por ela
    if (d > 2 && meu < 0.05 && this.t > 12 && this.idade >= (this.escalaEm ?? 0)) {
      if (++this.barrado > 5) {
        this.barrado = 0;
        this.rumoParede = this.parede(rumo(eu, l));
        if (this.rumoParede) return this.muda("ESCALA");
      }
    } else this.barrado = 0;
    if (this.cansado > 0) this.pose("tired");
    else if (this.andando > 0) this.pose(this.raiva > 0 ? "run_frenzy" : "run");
    else this.pose(this.raiva > 0 ? "frenzy_idle" : "crouch_idle");

    const foge = this.chegando(a) < -0.12;
    if (this.idade >= this.ataqueEm && this.cansado <= 0) {
      const g = this.escolhe(a, d, vejo);
      if (g) return this.comeca(g, a);
    }
    if (d > 6 && foge && ehJogador(a)) {
      if (this.idade >= this.falaCaca) this.falaCaca = this.idade + (this.voz.fala("CHASE") ? 200 + inteiro(200) : 20);
      else if (this.idade % 50 === 0 && chance(0.5)) this.voz.ribbit();
    }
    if (this.raiva > 0 && --this.dor <= 0) {
      this.dor = 50 + inteiro(50);
      this.voz.som("froggydude.pain", 25) && this.abre(20);
    }
  }
  /** A parede encostada nele no rumo dela (um dos 4 lados), ou nada. */
  parede(d) {
    const x = { x: Math.sign(d.x), y: 0, z: 0 }, z = { x: 0, y: 0, z: Math.sign(d.z) };
    const lados = Math.abs(d.x) > Math.abs(d.z) ? [x, z] : [z, x];
    const eu = this.e.location;
    return lados.find((k) => plano(k) > 0 && !livre(this.dim, soma(eu, { x: k.x * 0.7, y: 1.1, z: k.z * 0.7 })));
  }
  /** De quatro, parede acima (FroggyCombatGoal.climbStep): enquanto tem parede ele sobe; acabou, pula pra cima dela. */
  escala() {
    const k = this.rumoParede, eu = this.e.location;
    this.vira(k);
    const tem = (y) => !livre(this.dim, soma(eu, { x: k.x * 0.7, y, z: k.z * 0.7 }));
    if (this.t > 220 || !this.alvo || (this.t > 3 && !livre(this.dim, soma(eu, { x: 0, y: 2.1, z: 0 })))) {
      this.escalaEm = this.idade + 60; // bateu a cabeça ou é alta demais: outro caminho
      return this.muda("CHASE");
    }
    if (tem(0.05) || tem(1.1)) {
      this.joga({ x: k.x * 0.06, y: 0.3, z: k.z * 0.06 });
      return;
    }
    this.joga({ x: k.x * 0.32, y: 0.16, z: k.z * 0.32 });
    this.escalaEm = this.idade + 8;
    this.muda("CHASE");
  }
  /** Velocidade dela na direção dele (positivo = vindo). */
  chegando(a) {
    const r = rumo(a.location, this.e.location);
    return this.velAlvo.x * r.x + this.velAlvo.z * r.z;
  }
  escolhe(a, d, vejo) {
    const forcado = this.forcado;
    if (!vejo) return null;
    const alto = a.location.y - this.e.location.y > 2.5 || !this.e.isOnGround;
    let ok = GOLPES.filter((g) => {
      if (forcado) return g === forcado && this.alcanca(g, a, d);
      if (alto && g !== "BITE") return false;
      if (lingua(g) && this.idade < this.linguaEm) return false;
      return this.idade >= (this.pronto[g] ?? 0) && this.alcanca(g, a, d);
    });
    if (ok.length > 1) ok = ok.filter((g) => g !== this.ultimo);
    if (!ok.length) return null;
    let r = Math.random() * ok.reduce((s, g) => s + PESO[g], 0);
    for (const g of ok) if ((r -= PESO[g]) <= 0) return g;
    return ok[ok.length - 1];
  }
  alcanca(g, a, d) {
    switch (g) {
      case "BITE":
        return d <= 2.6;
      case "TONGUE_WHIP":
        return d >= 2.8 && d <= 8;
      case "TONGUE_GRAB":
        return d >= 4 && d <= 8;
      case "TONGUE_CAPTURE":
        return d >= 5 && d <= 10 && a.isOnGround && ehJogador(a);
      case "JUMP_PIN":
        return d >= 3.5 && d <= 7 && this.daPraPular(a, 15, 7.5);
      case "HIGH_JUMP":
        return d >= 5 && d <= 9 && this.daPraPular(a, 22, 10);
      case "SKY_DROP":
        return d >= CEU.min && d <= CEU.max && ehJogador(a) && this.daPraVoar(a);
    }
    return false;
  }
  daPraPular(a, ticks, max) {
    if (!a.isOnGround || Math.abs(a.location.y - this.e.location.y) > 1.4) return false;
    const r = rumo(this.e.location, a.location);
    if (this.velAlvo.x * r.x + this.velAlvo.z * r.z > 0.25) return false;
    return plano(sub(soma(a.location, vezes(this.velAlvo, ticks)), this.e.location)) <= max;
  }
  daPraVoar(a) {
    return this.e.isOnGround && !this.e.isInWater && a.isOnGround && Math.abs(a.location.y - this.e.location.y) <= 3
      && ceu(this.dim, this.e.location) && ceu(this.dim, a.location);
  }

  // ---------------------------------------------------------------- os golpes

  comeca(g, a) {
    this.acertou = false;
    this.encara(a);
    this.muda(g);
    this.para();
    if (lingua(g)) {
      this.abre(DURA[g] + 4);
      this.lingua(this.ateEla(a, g === "TONGUE_CAPTURE" ? 10 : 8));
      toca(this.dim, this.boca(), "froggydude.tongue", { pitch: entre(0.9, 1.1) });
    }
  }
  ateEla(a, max) {
    return Math.min(dist(this.boca(), peito(a)), max) + 0.25;
  }
  dano(base) {
    return base * (this.raiva > 0 ? RAIVA : 1);
  }
  /** Bate de verdade. "seco" = sem empurrar (quem está no chão fica no chão). */
  bate(a, quanto, seco = false) {
    if (!vivo(a)) return false;
    this.batendo = true;
    const fim = vida(a) <= quanto;
    // sem dizer quem bateu não empurra; o golpe que mata diz (a mensagem de morte sai com o nome dele)
    const r = tenta(() => a.applyDamage(quanto, seco && !fim ? { cause: EntityDamageCause.entityAttack } : { cause: EntityDamageCause.entityAttack, damagingEntity: this.e }), false);
    this.batendo = false;
    if (r) this.acertou = true;
    if (r && !vivo(a)) this.matou(a);
    return r;
  }
  empurra(a, frente, cima) {
    const r = rumo(this.e.location, a.location);
    if (ehJogador(a)) tenta(() => a.applyKnockback({ x: r.x * frente, z: r.z * frente }, cima));
    else tenta(() => a.applyImpulse({ x: r.x * frente, y: cima, z: r.z * frente }));
  }
  encosta(a, folga) {
    const e = this.e.location, l = a.location, w = 0.6 + folga;
    return Math.abs(e.x - l.x) < w && Math.abs(e.z - l.z) < w && e.y < l.y + altura(a) + 0.2 && e.y + 2.15 > l.y;
  }
  linguaPega(a, max) {
    if (dist(a.location, this.e.location) > max || !ve(this.dim, this.boca(), peito(a))) return false;
    const y = (this.e.getRotation().y * Math.PI) / 180, r = rumo(this.e.location, a.location);
    return -Math.sin(y) * r.x + Math.cos(y) * r.z > 0.7;
  }

  ataca() {
    const a = this.alvo, g = this.estado, t = this.t;
    if (!a) {
      this.gancho?.larga();
      this.gancho = null;
      return this.fim(g);
    }
    const d = dist(a.location, this.e.location);
    switch (g) {
      case "BITE":
        if (t < 6) this.encara(a);
        if (!this.fez1 && t >= 6) {
          this.fez1 = true;
          if (d <= 3) {
            this.bate(a, this.dano(8));
            fere(this, a, 8);
            toca(this.dim, this.boca(), "froggydude.bite", { pitch: entre(0.9, 1.1) });
          }
        }
        break;
      case "TONGUE_WHIP":
      case "TONGUE_GRAB": {
        const puxa = g === "TONGUE_GRAB", hora = puxa ? 10 : 8;
        if (t < hora) this.miraLingua(a, 8);
        if (!this.fez1 && t >= hora) {
          this.fez1 = true;
          if (this.linguaPega(a, 8.5)) {
            this.bate(a, 1, puxa);
            this.empurra(a, puxa ? -1.3 : 1.4, puxa ? 0.1 : 0.3);
            if (!puxa) fere(this, a, 6);
            if (chance(0.5)) this.voz.fala("TONGUE_HIT");
          } else if (chance(1 / 3)) this.voz.fala("TONGUE_DODGED");
        }
        break;
      }
      case "TONGUE_CAPTURE":
        if (this.captura(a, t)) return;
        break;
      case "JUMP_PIN":
      case "HIGH_JUMP":
        if (this.bote(a, g, t, d)) return;
        break;
      case "SKY_DROP":
        if (this.pulaoDoCeu(a, t)) return;
        if (this.saiu && t < 200 && !this.e.isInWater) return;
        break;
    }
    if (t >= DURA[g]) this.fim(g);
  }
  miraLingua(a, max) {
    this.encara(a);
    this.lingua(this.ateEla(a, max));
  }
  fim(g) {
    const meio = this.raiva > 0 ? 0.5 : 1;
    this.ultimo = g;
    this.forcado = null;
    this.pronto[g] = this.idade + (DESCANSO[g] ?? 40) * meio;
    if (lingua(g)) this.linguaEm = this.idade + (160 + inteiro(100)) * meio;
    this.ataqueEm = this.idade + (12 + inteiro(10)) * meio;
    this.muda("CHASE");
  }

  bote(a, g, t, d) {
    const b = BOTE[g], alto = g === "HIGH_JUMP";
    if (!this.saiu && t < b.sai) {
      this.encara(a);
      if (this.encosta(a, 0.6)) {
        this.pegou(a, g); // veio pra cima dele: nem pula, derruba na hora
        return true;
      }
      return false;
    }
    if (!this.saiu) {
      this.saiu = true;
      if (this.lanca(a, b)) {
        if (ehJogador(a) && inteiro(5) < 2) this.voz.fala("POUNCE") && this.abre(20);
        return false;
      }
      if (d <= 3) this.pegou(a, g);
      else this.fim(g);
      return true;
    }
    if (this.fez1) return false;
    const trombou = t > b.sai && this.encosta(a, 0.45);
    if (trombou || (this.e.isOnGround && t >= b.sai + 5) || t >= DURA[g] - 1) {
      this.fez1 = true;
      if (trombou || d <= (alto ? 3.4 : 3)) {
        this.para();
        this.pegou(a, g);
      } else this.fim(g);
      return true;
    }
    return false;
  }
  /** Um arco que cai na frente de onde ela VAI estar, na distância de montar nela. */
  lanca(a, b) {
    if (!a.isOnGround || Math.abs(a.location.y - this.e.location.y) > 1.4) return false;
    const la = soma(a.location, vezes({ x: this.velAlvo.x, y: 0, z: this.velAlvo.z }, b.ar));
    const d = plano(sub(la, this.e.location));
    if (d < b.min || d > b.max) return false;
    const r = rumo(this.e.location, la);
    const vh = Math.max(1, d - LONGE_PIN) / fatorAr(b.ar);
    this.vira(r);
    this.joga({ x: r.x * vh, y: b.vy, z: r.z * vh });
    return true;
  }
  pegou(a, g) {
    const alto = g === "HIGH_JUMP";
    this.bate(a, this.dano(alto ? 7 : 5), true);
    fere(this, a, alto ? 6 : 5);
    if (!vivo(a)) return;
    this.fim(g);
    if (!ehJogador(a)) {
      this.ataqueEm = this.idade + 5;
      return;
    }
    if (!alto && chance(0.5)) this.comecaMarreta(a, 1.4);
    else this.comecaComer(a, alto ? 1.6 : 1.2, true);
  }

  // ---------------------------------------------------------------- a língua que ergue

  captura(a, t) {
    if (!this.fez1) {
      if (t < 6) {
        this.miraLingua(a, 10);
        return false;
      }
      this.fez1 = true;
      if (this.linguaPega(a, 10.5)) {
        const base = this.e.location, dir = rumo(base, a.location);
        this.cap = { dir, longe: Math.max(2.4, plano(sub(a.location, base))), y0: a.location.y, sobe: 4, ultimo: a.location };
        while (this.cap.sobe > 1 && !this.cabe(ponto(base, dir, 2.4, this.cap.y0 + this.cap.sobe))) this.cap.sobe -= 0.5;
        this.gancho = new Gancho(this, a);
        if (this.gancho.ok) {
          this.acertou = true;
          fere(this, a, 4);
          treme(a, 0.6, 14);
          if (chance(0.5)) this.voz.fala("TONGUE_HIT");
          return false;
        }
        this.gancho = null;
      }
      this.fez2 = true;
      if (chance(1 / 3)) this.voz.fala("TONGUE_DODGED");
      return false;
    }
    if (this.fez2) {
      if (t < 12) return false;
      this.fim("TONGUE_CAPTURE");
      return true;
    }
    if (!this.gancho?.segura()) {
      this.gancho?.larga();
      this.gancho = null;
      this.fim("TONGUE_CAPTURE");
      return true;
    }
    const c = this.cap, base = this.e.location;
    let longe, y;
    if (t <= 20) {
      const k = 1 - (1 - (t - 6) / 14) ** 3;
      longe = c.longe + (2.4 - c.longe) * k;
      y = c.y0 + c.sobe * k;
    } else if (t <= 58) {
      const s = Math.sin(((t - 20) * Math.PI * 2) / 26);
      longe = 2.4 + 0.05 * s;
      y = c.y0 + c.sobe + 0.1 * s;
    } else {
      const k = Math.min(1, (t - 58) / 8) ** 3;
      longe = 2.4 - 1.5 * k;
      y = c.y0 + c.sobe + (base.y + 0.4 - c.y0 - c.sobe) * k;
    }
    const quer = ponto(base, c.dir, longe, y);
    if (this.cabe(quer)) c.ultimo = quer;
    this.gancho.leva(c.ultimo);
    this.vira(c.dir);
    this.lingua(dist(this.boca(), soma(c.ultimo, { x: 0, y: 1, z: 0 })) + 0.25);
    if (t < 67) return false;
    // puxou pra boca: morde, e metade das vezes já derruba e come vivo
    this.gancho.larga(ponto(base, c.dir, 1.6, base.y + 0.1));
    this.gancho = null;
    this.bate(a, this.dano(5), true);
    fere(this, a, 6);
    toca(this.dim, this.boca(), "froggydude.bite", { pitch: entre(0.9, 1.1) });
    if (!vivo(a)) return true;
    this.fim("TONGUE_CAPTURE");
    if (chance(0.5)) this.comecaComer(a, 1, true);
    return true;
  }
  cabe(p) {
    return livre(this.dim, p) && livre(this.dim, soma(p, { x: 0, y: 1, z: 0 })) && livre(this.dim, soma(p, { x: 0, y: 1.8, z: 0 }));
  }

  // ---------------------------------------------------------------- o pulo que some no céu

  pulaoDoCeu(a, t) {
    if (!this.saiu) {
      this.encara(a);
      if (t === 1) this.voz.som("froggydude.sky_drop", 70, { forca: true }) && this.abre(70);
      if (t < CEU.sai) return false;
      this.saiu = true;
      if (!this.daPraVoar(a)) {
        this.voz.para();
        this.fim("SKY_DROP");
        return true;
      }
      const r = rumo(this.e.location, a.location);
      this.vy = CEU.vy;
      this.joga({ x: r.x * 0.15, y: this.vy, z: r.z * 0.15 });
      return false;
    }
    if (t > CEU.sai && !this.e.isOnGround) {
      // subindo, quase reto; caindo, mira em cheio do lado dela
      const lado = rumo(a.location, this.e.location);
      const quer = sub(soma(a.location, vezes(lado, LONGE_SMASH)), this.e.location);
      const d = plano(quer);
      // a velocidade pra cima é contada aqui: trocar o rumo a cada tick apagava a gravidade (ele subia 120 blocos)
      const vy = (this.vy = (this.vy - 0.08) * 0.98);
      const v = vy > 0 ? Math.min(d * 0.08, 0.3) : Math.min(d * 0.2, 1);
      this.joga(d > 0.01 ? { x: (quer.x / d) * v, y: vy, z: (quer.z / d) * v } : { x: 0, y: vy, z: 0 });
      this.encara(a);
    }
    if (this.e.isOnGround && t >= CEU.sai + 6) {
      this.caiuDoCeu(a);
      return true;
    }
    return false;
  }
  caiuDoCeu(a) {
    const l = this.e.location;
    if (this.voz.falando) this.voz.para();
    else toca(this.dim, l, "froggydude.sky_land", { pitch: entre(0.85, 0.95) });
    for (let i = 0; i < 6; i++) tenta(() => this.dim.spawnParticle("froggydude:poeira", soma(l, { x: entre(-1.2, 1.2), y: 0.1, z: entre(-1.2, 1.2) })));
    for (const p of this.dim.getPlayers({ location: l, maxDistance: 16 })) treme(p, 1.6 * (1 - dist(p.location, l) / 16), 16);
    for (const o of this.dim.getEntities({ location: l, maxDistance: 3 })) if (o.id !== this.e.id && o.id !== a.id && vivo(o)) this.empurra(o, 1.2, 0.4);
    if (dist(l, a.location) <= 2.6 && Math.abs(l.y - a.location.y) < 1.5) {
      this.bate(a, this.dano(6), true);
      fere(this, a, 6);
      if (!vivo(a)) return;
      this.fim("SKY_DROP");
      this.comecaMarreta(a, 1.8);
    } else this.fim("SKY_DROP");
  }

  // ---------------------------------------------------------------- em cima dela

  doLado(a, longe) {
    const r = rumo(a.location, this.e.location);
    const p = soma(a.location, vezes(r, longe));
    this.e.clearVelocity();
    this.e.teleport(p, { rotation: { x: 0, y: giro(vezes(r, -1)) } });
  }
  segue(a, longe) {
    const r = rumo(a.location, this.e.location), d = plano(sub(this.e.location, a.location));
    this.vira(vezes(r, -1));
    if (Math.abs(d - longe) < 0.12) return;
    const p = soma(a.location, vezes(r, longe));
    this.e.teleport({ x: p.x, y: this.e.location.y, z: p.z }, { rotation: { x: 0, y: giro(vezes(r, -1)) } });
  }
  presaOk(a) {
    return vivo(a) && a === this.alvo && dist(a.location, this.e.location) <= 2.8 && (!ehJogador(a) || presoPor(a, this));
  }
  comecaMarreta(a, tremor) {
    this.doLado(a, LONGE_SMASH);
    this.muda("SMASH");
    derruba(a, this, "smash");
    treme(a, tremor, 18);
    this.socos = 0;
    this.falou = false;
  }
  marreta() {
    const a = this.alvo, t = this.t;
    if (!this.presaOk(a)) return this.larga();
    if (t >= SMASH) return this.comecaComer(a, 0.8, false); // esmagou: agora come vivo
    this.segue(a, LONGE_SMASH);
    if (t < 5 || (t - 5) % 5 || this.socos >= 24) return;
    this.socos++;
    if (this.socos === 1) this.voz.som("froggydude.smash_chant", 118, { forca: true });
    this.abre(4);
    // 24 socos de 0,2: o Bedrock só deixa entrar um dano a cada 10 ticks, então um sim, um não, com o dobro
    if (this.socos % 2) this.bate(a, this.dano(0.4), true);
    fere(this, a, 5);
    treme(a, 1.1, 4);
    if (!this.voz.falando) toca(this.dim, this.e.location, "froggydude.smash", { pitch: entre(0.8, 1.05) });
  }
  comecaComer(a, tremor, fala) {
    this.voz.tocando === "froggydude.smash_chant" && this.voz.para();
    this.doLado(a, LONGE_PIN);
    this.muda("PIN_HOLD");
    derruba(a, this, "pin");
    treme(a, tremor, 18);
    this.ritmo(cl(0.95 + (this.raiva > 0 ? 0.3 : 0) + entre(0, 0.15), 0.8, 1.4));
    this.fase = 0;
    this.mordidas = 0;
    this.falou = false;
    this.voz.fala("PIN", fala) && this.abre(20);
  }
  come() {
    const a = this.alvo, t = this.t;
    if (!this.presaOk(a) || t >= PIN) return this.larga();
    this.segue(a, LONGE_PIN);
    if (!this.falou && t >= 15) this.falou = this.voz.fala(vida(a) <= 6 ? "LAST_BITE" : "ON_TOP");
    // a cabeça bate embaixo uma vez por volta da flexão (7 ticks na velocidade 1); a que tira vida é uma sim, uma não
    const antes = this.fase;
    this.fase = (this.ritmoAgora ?? 1) * (t - 3);
    if (t < 9 || Math.floor((this.fase - 3) / 7) <= Math.floor((antes - 3) / 7)) return;
    const doi = ++this.mordidas % 2 === 1;
    if (doi) this.bate(a, this.dano(1.05), true);
    if (!vivo(a)) return;
    fere(this, a, doi ? 3 : 1);
    this.abre(3);
    toca(this.dim, this.boca(), doi ? "froggydude.bite" : "froggydude.chew", { volume: doi ? 0.85 : 0.7, pitch: entre(0.9, 1.15) });
    treme(a, doi ? 0.6 : 0.35, 4);
  }
  larga() {
    if (this.voz.tocando === "froggydude.smash_chant") this.voz.para();
    solta(this.alvo);
    this.ataqueEm = this.idade + 20;
    this.muda("CHASE");
  }

  // ---------------------------------------------------------------- matou: o banquete

  matou(a) {
    const onde = tenta(() => ({ ...a.location }), this.e.location);
    const jog = ehJogador(a);
    if (this.gancho) {
      this.gancho.larga();
      this.gancho = null;
    }
    solta(a);
    this.voz.para();
    if (sangra(a)) {
      jato(this.dim, soma(onde, { x: 0, y: 0.8, z: 0 }), { x: 0, y: 1.2, z: 0 }, 60, 5);
      poca(this.dim, onde, 1.3);
    }
    this.fome = this.idade + 1800;
    this.estraga(2);
    this.mira(null);
    this.festa = { onde, ate: 60 + inteiro(80), jog, n: 0 };
    this.muda("FEAST");
    this.ritmo(1.4);
  }
  banquete() {
    const f = this.festa, t = this.t;
    if (this.estado === "FLIP_UP") {
      if (t >= 37) this.muda("IDLE");
      return;
    }
    if (t % 5 === 0) {
      const boca = soma(this.e.location, vezes(rumo(this.e.location, f.onde), 1.2));
      if (++f.n % 2) toca(this.dim, boca, "froggydude.chew", { volume: 0.8, pitch: entre(0.9, 1.2) });
      jato(this.dim, soma(boca, { x: 0, y: 0.2, z: 0 }), { x: 0, y: 1, z: 0 }, 5, 2);
      const h = this.e.getComponent("minecraft:health");
      tenta(() => h.setCurrentValue(Math.min(h.effectiveMax, h.currentValue + h.effectiveMax * 0.006)));
    }
    if (t === 12) this.voz.fala("CHEWING");
    if (t < f.ate) return;
    this.voz.fala(f.jog ? "ATE_ARM" : "ATE");
    // às vezes levanta dando o mortal (o dobro de chance se foi um jogador)
    if (chance(f.jog ? 0.4 : 0.2)) this.muda("FLIP_UP");
    else this.muda("IDLE");
  }

  // ---------------------------------------------------------------- fase 2 (FroggyFrenzyGoal)

  querFase2() {
    if (this.raiva > 0 || this.cansado > 0) return false;
    const pct = vida(this.e) / vidaMax(this.e);
    if (this.pediuFase2 || (!this.fase2 && pct < 0.55)) return true;
    return this.fase2 && this.idade >= this.raivaEm && pct < 0.5 && inteiro(60) === 0;
  }
  comecaFase2() {
    this.pediuFase2 = false;
    this.fase2 = true;
    tenta(() => this.e.setDynamicProperty("fase2", true));
    this.muda("CONTORTING");
    this.para();
    this.trava = this.e.getRotation().y;
    this.estalo = 65;
    this.voz.mudo(98);
  }
  muda2() {
    const t = this.t;
    if (this.estado === "CONTORTING") {
      this.e.setRotation({ x: 0, y: this.trava });
      if (t === 8) toca(this.dim, this.boca(), "froggydude.contort");
      if (t === 59) this.pose("contort_hold");
      if (t === 98) {
        this.voz.mudoAte = 0;
        this.voz.som("froggydude.scream", 272, { forca: true });
      }
      if (t > 98) this.abre(6);
      if (t >= 165) this.muda("ROAR");
      return;
    }
    if (this.alvo) this.encara(this.alvo);
    this.abre(4);
    if (t >= 10) {
      this.raiva = FASE2;
      this.dor = 40;
      this.ataqueEm = this.idade + 5;
      this.muda("CHASE");
    }
  }
  cansa() {
    this.cansado = 200;
    this.raivaEm = this.idade + 1200 + inteiro(600);
  }

  // ---------------------------------------------------------------- apanhando

  /** Antes do dano entrar: devolve quanto entra (0 = nada). */
  antesDoDano(fonte, quanto) {
    const c = fonte.cause;
    if (c === EntityDamageCause.fall && this.idade < this.semQueda) return 0;
    if (this.raiva > 0 && c === EntityDamageCause.projectile) {
      toca(this.dim, this.boca(), "froggydude.escudo"); // à prova de bala na fase 2
      return 0;
    }
    if (c === EntityDamageCause.void || c === EntityDamageCause.selfDestruct || c === EntityDamageCause.override) return quanto;
    if (this.estado === "FEAST") quanto *= 1.5; // comendo ele fica mais vulnerável
    // a armadura do Java (10 de armadura, 4 de dureza)
    if (c === EntityDamageCause.entityAttack || c === EntityDamageCause.projectile || c === EntityDamageCause.entityExplosion || c === EntityDamageCause.blockExplosion)
      quanto *= 1 - Math.max(2, 10 - quanto / 3) * 0.04;
    return quanto;
  }
  apanhou(fonte, quanto) {
    const c = fonte.cause, q = fonte.damagingEntity;
    if (/fire|lava|magma/i.test(c)) this.estraga(1);
    else if (/xplosion|anvil/i.test(c) || (/fall/i.test(c) && quanto >= 4)) this.estraga(3);
    const r = Math.random();
    if (r < 0.35) this.voz.fala("PAIN") || this.voz.som("froggydude.hurt", 10);
    else if (r < 0.7) this.voz.ribbit();
    else this.voz.som("froggydude.hurt", 10);
    if (q && q.id !== this.e.id && this.livreAgora && this.serve(q) && (!this.alvo || (ehJogador(q) && !ehJogador(this.alvo)))) {
      this.mira(q);
      if (this.estado === "IDLE") this.muda("CHASE");
    }
  }
  /** Saiu do mundo ou morreu: ninguém fica preso. */
  acaba() {
    this.gancho?.larga();
    this.gancho = null;
    if (this.alvo) {
      solta(this.alvo);
      tenta(() => this.alvo.removeTag(ALVO));
    }
    this.voz.para();
  }
}

/** Quanto a velocidade horizontal inicial anda em n ticks no ar (o mesmo atrito do Java). */
const fatorAr = (n) => 1 + (0.546 * (1 - 0.91 ** (n - 1))) / 0.09;
