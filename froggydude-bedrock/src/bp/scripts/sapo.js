// O FroggyDude: estados, caça e golpes. Os tempos (em ticks), alcances e danos são os do mod Java
// (FroggyState, FroggyCombatGoal, FroggyFrenzyGoal).
import { system, EntityDamageCause, EquipmentSlot, GameMode } from "@minecraft/server";
import { ANIM } from "./gerado.js";
import { Voz, toca } from "./som.js";
import { corDe, corNaBoca, fere, jato, naCara, poca, sangra } from "./sangue.js";
import { Gancho, camera, derruba, ponto, presoPor, solta, soltaDe, treme } from "./presa.js";
import { arrebenta, nada, portas } from "./terreno.js";
import { Final } from "./golpe_final.js";
import { Entrada, falta, plateia } from "./entrada.js";
import { Cabeca, DE_NOVO, Raiva, da as daNaCabeca } from "./cabeca.js";
import { Mole } from "./mole.js";
import { arranca, daPraArrancar, ombro } from "./braco.js";
import { absorve, arrancaEscudo, escudoDe, resistencia, segurou } from "./golpe.js";
import { Isca, achaIsca } from "./fuga.js";
import { Renasce, plano as planoRenascer, planeja } from "./renasce.js";
import { CHANCE as CHANCE_CEU, RaivaDoCeu, da as daPraSubir, pesa } from "./raiva_ceu.js";
import * as raiva2 from "./raiva2.js";
import { Vontades } from "./vontades.js";
import { Mente } from "./mente.js";
import { Procura, Rastro, achaRastro, temPalpite } from "./rastro.js";
import * as cacada from "./cacada.js";
import { ia, mostra, some, ticks } from "./ajustes.js";
import {
  altura, ceu, chance, cl, dist, ehJogador, entre, giro, inteiro, livre, peito, plano, rumo, soma, sub, tam, tenta, vazado, ve, vezes, vida, vidaMax, vivo,
} from "./util.js";

export const ALVO = "froggydude_alvo";
// quem some da vista: solta com 3 s de parede no meio, ou 8 s sem ele saber onde ela está (a até 6 blocos, nunca); o cheiro dela vale por 1 minuto
const SEM_LINHA = 60, SEM_SABER = 160, NAO_PERDE = 6, FAREJA = 1200, ESQUECEU = 2400;
// o bote em quem vem pra cima, e em quem ele colou atrás (counterPounce e tail)
const CONTRA = 60, COLA = 8, COLADO = 3.4;
const DURA = { BITE: 12, TONGUE_WHIP: 14, TONGUE_GRAB: 16, TONGUE_CAPTURE: 70, JUMP_PIN: 20, HIGH_JUMP: 32, SKY_DROP: 80 };
const DESCANSO = { BITE: 25, TONGUE_WHIP: 140, TONGUE_GRAB: 220, TONGUE_CAPTURE: 320, JUMP_PIN: 180, HIGH_JUMP: 240, SKY_DROP: 500 };
const PESO = { BITE: 3, JUMP_PIN: 3, HIGH_JUMP: 2, SKY_DROP: 2, TONGUE_WHIP: 1, TONGUE_GRAB: 1, TONGUE_CAPTURE: 1 };
export const GOLPES = Object.keys(DURA);
const POSE = {
  BITE: "bite", TONGUE_WHIP: "tongue_whip", TONGUE_GRAB: "tongue_grab", TONGUE_CAPTURE: "tongue_capture", JUMP_PIN: "jump_pin",
  HIGH_JUMP: "high_jump", SKY_DROP: "sky_drop", PIN_HOLD: "pin_hold", SMASH: "smash", CONTORTING: "contort", ROAR: "roar", FEAST: "feed_mob", FINISHER: "finisher", FLIP_UP: "feast_flip", ESCALA: "climb", ARM_RIP: "arm_rip", ARM_EAT: "arm_eat", INTRO: "intro", HEAD_LEAP: "jump_pin", HEAD_GRAB: "head_grab", RAGDOLL: "revive_lie", RAGE2: "rage2",
};
const lingua = (s) => s.startsWith("TONGUE");
// quanto do empurrão no chão vira passo (medido no servidor: pedindo 0,435 bloco por tick saía 0,30)
const RENDE = 0.69;
const PERIGO = /magma|campfire|cactus|sweet_berry|powder_snow|fire|web/;
/** Quem está com arco, besta ou tridente pronto (main.js avisa). */
export const mirando = new Set();
/** As dimensões em que está chovendo (main.js avisa quando muda). */
export const chovendo = new Set();
// os estados em que ele tem alguém preso
const SEGURA = new Set(["SMASH", "PIN_HOLD", "TONGUE_CAPTURE", "FINISHER", "ARM_RIP", "INTRO", "HEAD_GRAB"]);
// a resistência dele (FroggydudeEntity.resist): machado bate como espada de pedra, transformado leva 30% a menos, um golpe não
// tira mais que 12% da vida (sorte de 1,1%), e o golpe que mataria de uma vez não faz nada e ele se adapta (dali em diante, 6%)
const MACHADO = 5, TRANSFORMADO = 0.7, TETO = 0.12, SORTE = 0.011, ADAPTADO = 0.06;
// o que ele diz depois de comer (afterMeal): gente e bicho de fazenda "delicious", panda tem a dele, o resto é "exotic meat"
const FAZENDA = /(villager|wandering_trader|vindicator|evocation_illager|pillager|witch|cow|mooshroom|pig|sheep|chicken|rabbit)/;
// o bote baixo e o alto: impulso pra cima, ticks no ar, tick em que sai do chão
const BOTE = { JUMP_PIN: { vy: 0.4, ar: 11, sai: 4, min: 2.5, max: 7.5 }, HIGH_JUMP: { vy: 0.62, ar: 16, sai: 6, min: 3.5, max: 10 } };
const CEU = { vy: 2.8, sai: 11, min: 7, max: 20 };
const LONGE_PIN = 1.9, LONGE_SMASH = 1.5, LONGE_RIP = 1.5;
const PIN = 100, SMASH = 132;
// o braço (FroggyCombatGoal): crava no 8, arranca no 22, larga ela no 32; depois come em 90 ticks, com 3 mordidas, e engole no 80
const RIP = 40, RIP_CRAVA = 8, RIP_ARRANCA = 22, RIP_LARGA = 32, COME = 90, MORDE = [6, 29, 52], ENGOLE = 80;
const RAIVA = 1.6, FASE2 = 600;
// o corpo na contorção (FroggyFrenzyGoal): os estalos e gemidos marcados, e do 65 até o grito um estalo de vez em quando
const ESTALOS = [3, 10, 12, 18, 22, 25, 31, 37, 45, 51], GEMIDOS = [11, 45];
// solta quem bater 5 ou mais nele de baixo; levantando do banquete, o mortal precisa deste tanto de ar em cima
const SOLTA = 5, TETO_MORTAL = 1.6;
// irritado do nada (irkNow): sorteia ao partir pra cima e no máximo a cada 30 s; os ribbits sobem nestes ticks e no 48 ele se transforma
const IRRITA = 0.25, IRRITA_LONGE = 32, RIBBITS = [0, 16, 28, 37, 43], IRRITADO = 48;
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
    this.iscaEm = 0; // antes disto ele não liga pra carne no chão
    this.irritaEm = 0;
    this.cabecaEm = 0; // antes disto não tem outro bote na cabeça
    this.sujo = tenta(() => e.getDynamicProperty("sujo")) ?? 0; // o sangue grudado nele, de 0 a 3,5 (goreSoak)
    this.mancha = tenta(() => JSON.parse(e.getDynamicProperty("boca")), null) ?? { cor: 0, q: 0 };
    this.falta = falta(e); // a entrada: é o primeiro deste mundo e ninguém viu ainda
    this.faminto = () => this.idade >= this.fome || !!tenta(() => e.hasTag("froggydude_fome"));
    this.forcado = null;
    this.batendo = false;
    this.barrado = 0;
    this.falaCaca = 0;
    this.dor = 0;
    this.cheio = new Map(); // quem ele acabou de devorar -> até quando deixa em paz (45 s)
    this.renasceu = !!tenta(() => e.getDynamicProperty("renasceu"), false); // já se remontou uma vez desde que apareceu
    this.vontades = new Vontades(e);
    this.mente = new Mente(this);
    this.demora = new cacada.Demora();
    this.passoDela = 0; // quanto ela corre por tick: sobe rápido, desce devagar (targetPace)
    this.semLinha = this.semSaber = this.colado = this.contraEm = 0;
    this.perdida = null; // a última que ele perdeu: { id, em }
    this.raiva2Em = raiva2.PRIMEIRA;
    this.moleEm = 0; // antes disto um golpe absurdo não derruba ele
    this.adaptado = new Set(tenta(() => JSON.parse(e.getDynamicProperty("adaptado")), []) ?? []);
    // salvo no meio de um golpe, o jogo guarda ele sem andar e com a língua pra fora: começa do zero
    this.modo("livre");
    this.lingua(0);
    this.ritmo(1);
    tenta(() => e.setProperty("froggydude:fita", 0));
    tenta(() => e.setProperty("froggydude:pecas", 0));
    this.carne(0);
    if (tenta(() => e.getDynamicProperty("voando"))) pesa(e); // o mundo fechou com ele no céu
    mostra(e); // quem desligou o gore não vê os tocos nem os pedaços dele
    // marca de alvo que ficou de outra vez (o mundo fechou no meio): ele andaria atrás dessa pessoa caçando outra
    for (const o of tenta(() => e.dimension.getEntities({ tags: [ALVO] }), []) ?? []) tenta(() => o.removeTag(ALVO));
  }
  /** Está segurando essa pessoa agora? */
  segura(p) {
    return SEGURA.has(this.estado) && this.alvo?.id === p.id;
  }
  get dim() {
    return this.e.dimension;
  }
  get marcaDeAlvo() {
    return ALVO;
  }
  get livreAgora() {
    return this.estado === "IDLE" || this.estado === "CHASE" || this.estado === "RASTRO";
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
    this.fez1 = this.fez2 = this.saiu = this.reto2 = false;
    if (this.mole && estado !== "RAGDOLL") {
      this.mole.limpa(); // tiraram ele do corpo mole no meio: os pedaços vão junto
      this.mole = null;
    }
    if (this.busca && estado !== "RASTRO") {
      this.busca.acaba();
      this.busca = null;
    }
    if (this.isca && estado !== "ISCA") {
      this.isca.larga();
      this.isca = null;
      if (this.alvo) tenta(() => this.alvo.addTag(ALVO));
    }
    this.modo(estado === "CHASE" || estado === "ISCA" || estado === "RASTRO" ? "caca" : estado === "IDLE" ? "livre" : "cena");
    if (POSE[estado]) this.pose(POSE[estado]);
    if (!lingua(estado)) this.lingua(0);
    if (estado !== "TONGUE_CAPTURE" && this.e.getProperty("froggydude:fita")) this.e.setProperty("froggydude:fita", 0);
    if (estado !== "ARM_EAT") this.naBoca(0);
    this.carne(0);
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
  /** Quanto do braço ainda está na boca dele (0 = nada). */
  naBoca(v) {
    if (v === (this.bracoAgora ?? -1)) return;
    this.bracoAgora = v;
    this.e.setProperty("froggydude:braco", v);
  }
  /** A carne da isca atravessada na boca (o número é o de CARNES; 0 = nada). */
  carne(n) {
    if (n === this.carneAgora) return;
    this.carneAgora = n;
    this.e.setProperty("froggydude:carne", n);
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
    const r = rumo(this.e.location, a.location), b = this.boca(), p = peito(a);
    this.e.setRotation({ x: (-Math.atan2(p.y - b.y, Math.max(0.3, plano(sub(p, b)))) * 180) / Math.PI, y: giro(r) });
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
    const eu = this.e.location;
    this.passada = this.estava ? plano(sub(eu, this.estava)) : 0; // quanto andou de verdade no último tick
    this.estava = { ...eu };
    this.seca();
    this.pele();
    if (this.pedeRenasce) this.comecaRenascer();
    if (this.pedeCeu) this.comecaCeu();
    if (this.estado === "REVIVE") {
      if (this.renasce.tick()) this.levantou();
      return;
    }
    if (this.idade % 20 === 0) this.cadaSegundo();
    if (this.emenda && this.idade >= this.emenda) (this.emenda = 0), this.livreAgora || this.estado === "FLIP_UP" ? this.voz.fala("WANTS_MORE") : 0;
    if (this.estado === "CEU") {
      if (this.raiva > 1) this.raiva--;
      if (this.noCeu.tick()) this.voltouDoCeu();
      return;
    }
    if (this.raiva > 0 && --this.raiva === 0) {
      // o fim da raiva é o bote na cabeça (FroggydudeEntity.endRage), se der nos próximos 3 s; senão ele só cansa
      if (ehJogador(this.alvo) && this.idade >= this.cabecaEm) this.querCabeca = this.idade + 60;
      else this.cansa();
    }
    if (this.cansado > 0) this.cansado--;
    if (this.irritado) this.irritando();
    arrebenta(this);
    if (this.pedeFinal) this.comecaFinal();
    if (this.pedeBraco) this.comecaPeloComando();
    if (this.pedeCabeca && this.livreAgora) this.comecaCabeca(this.pedeCabeca);
    if (this.pedeRaiva2 && this.livreAgora) this.comecaRaiva2(this.pedeRaiva2);
    if (this.pedeMole) this.tombaNaPancada();
    if (this.dispara?.tick(this)) {
      this.dispara = null;
      this.vontades.acalma(raiva2.SOBRA);
    }
    if (this.pedeEntrada || (this.falta && this.idade % 10 === 2)) this.comecaEntrada();
    this.mente.tick();
    this.medeAlvo();
    switch (this.estado) {
      case "FINISHER":
        return this.final.tick();
      case "INTRO":
        return this.entra();
      case "HEAD_LEAP":
      case "HEAD_GRAB":
        return this.naCabeca();
      case "RAGDOLL":
        return this.molenga();
      case "RAGE":
        return this.comRaiva();
      case "RAGE2":
        return this.comRaiva2();
      case "IDLE":
        return this.aToa();
      case "RASTRO":
        return this.buscando();
      case "CHASE":
        return this.caca();
      case "PIN_HOLD":
        return this.come();
      case "SMASH":
        return this.marreta();
      case "ARM_RIP":
        return this.rasga();
      case "ARM_EAT":
        return this.comeBraco();
      case "CONTORTING":
      case "ROAR":
        return this.muda2();
      case "FEAST":
      case "FLIP_UP":
        return this.banquete();
      case "ESCALA":
        return this.escala();
      case "ISCA":
        return this.naIsca();
      default:
        return this.ataca();
    }
  }

  /** Sangue pela vida, o tipo do estrago e a boca aberta (updateGoreStage, SkinVariant). */
  pele() {
    const pct = vida(this.e) / vidaMax(this.e);
    const g = Math.max(pct > 0.75 ? 0 : pct > 0.5 ? 1 : pct > 0.25 ? 2 : 3, Math.min(3, Math.floor(this.sujo)));
    if (this.tipo && this.idade > this.tipoAte) this.tipo = 0;
    const aberta = this.idade < this.boca_ ? 1 : 0; // só na língua (no Java também: fala, bote e marreta são de boca fechada)
    const n = this.tipo * 8 + g * 2 + aberta;
    if (n === this.peleAgora) return;
    this.peleAgora = n;
    this.e.setProperty("froggydude:skin", n);
  }
  /** Mais sangue grudado nele (addGore): um tico a cada soco e mordida, muito quando arranca ou devora. A cada ponto a pele muda. */
  suja(q) {
    this.sujo = Math.min(3.5, this.sujo + q);
  }
  /** A boca da cor do que ele comeu (stainMouth): vai somando e some em uns 2 minutos. */
  manchaBoca(cor, q) {
    const m = this.mancha, agora = Math.min(1, m.q + q);
    this.mancha = { cor: m.q <= 0.02 || q / agora >= 0.4 ? cor : m.cor, q: agora };
  }
  /** O sangue seca devagar (uns 6 minutos por ponto); água e chuva lavam em segundos. */
  seca() {
    if (this.idade % 20 === 0) {
      this.molhado = this.e.isInWater || (chovendo.has(this.dim.id) && ceu(this.dim, this.e.location));
      this.mancha.q = Math.max(0, this.mancha.q - 1 / 120);
    }
    if (this.sujo > 0) this.sujo = Math.max(0, this.sujo - (this.molhado ? 0.01 : 1 / 7200));
    const m = this.mancha, b = m.q < 0.02 ? 0 : 1 + m.cor * 3 + (m.q > 0.66 ? 2 : m.q > 0.33 ? 1 : 0);
    if (b !== this.bocaAgora) this.e.setProperty("froggydude:boca", (this.bocaAgora = b));
    if (this.idade % 100 === 0 && (this.sujo > 0 || m.q > 0 || this.guardou)) {
      this.guardou = this.sujo > 0 || m.q > 0;
      this.e.setDynamicProperty("sujo", this.sujo);
      this.e.setDynamicProperty("boca", JSON.stringify(m));
    }
  }
  estraga(tipo) {
    this.tipo = tipo;
    this.tipoAte = this.idade + 1200;
  }

  // ---------------------------------------------------------------- a entrada (tryStartIntro, introTick, endIntro)

  comecaEntrada() {
    if (!this.livreAgora) return; // no meio de um golpe ou comendo: espera
    const p = this.pedeEntrada ?? plateia(this);
    this.pedeEntrada = null;
    if (!p || !this.serve(p)) return;
    const cena = new Entrada(this, p);
    if (!cena.ok) return;
    this.falta = false;
    this.entrada = cena;
    this.mira(p);
    this.muda("INTRO");
  }
  entra() {
    if (!this.entrada?.tick()) return;
    this.acabaEntrada();
    this.ataqueEm = this.idade + ticks(12);
    this.muda("CHASE");
  }
  acabaEntrada() {
    this.entrada?.acaba();
    this.entrada = null;
  }

  // ---------------------------------------------------------------- a cabeça, o corpo mole e a raiva (cabeca.js, mole.js)

  comecaCabeca(p) {
    this.pedeCabeca = null;
    this.querCabeca = 0;
    this.cansa(); // o cansaço da raiva passa durante a cena
    this.cabecaEm = this.idade + DE_NOVO;
    this.mira(p);
    this.muda("HEAD_LEAP");
    this.cabeca = new Cabeca(this, p);
  }
  /** (Cabeca) Montou nela. */
  agarrou() {
    this.muda("HEAD_GRAB");
  }
  naCabeca() {
    const c = this.cabeca, r = c ? c.tick() : "errou";
    if (!r) return;
    if (r === "arrancou") {
      this.pedeFinal = c.p;
      return this.comecaFinal(true);
    }
    c?.larga();
    this.cabeca = null;
    if (r === "soltou") return this.derrubado(c.p, !!c.foiTiro);
    this.ataqueEm = this.idade + 15;
    this.muda("CHASE");
  }
  /** Voa mole pra longe dessa pessoa. */
  derrubado(p, tiro) {
    this.gancho?.larga();
    this.gancho = null;
    this.voz.para();
    this.moleEm = this.idade + 400;
    this.muda("RAGDOLL");
    this.mole = new Mole(this, p, tiro);
  }
  molenga() {
    const m = this.mole;
    if (m && !m.tick()) return;
    m?.limpa();
    this.mole = null;
    this.ataqueEm = this.idade + 10;
    const p = m?.quem;
    if (!p || !this.serve(p)) return this.muda("CHASE");
    this.mira(p);
    if (!m.tiros) return this.muda("CHASE");
    // tentaram matar ele com tiro caído: muita raiva
    this.muda("RAGE");
    this.furia = new Raiva(this, p);
  }
  comRaiva() {
    const f = this.furia;
    if (f && !f.tick()) return;
    this.furia = null;
    this.muda("CHASE");
    if (f && this.idade >= this.cabecaEm && daNaCabeca(this, f.p)) this.comecaCabeca(f.p);
  }

  // ---------------------------------------------------------------- a raiva do céu, a raiva 2 e as vontades (raiva_ceu.js, raiva2.js, vontades.js)

  cadaSegundo() {
    const v = this.vontades, a = this.alvo;
    v.segundo(!!a && this.passada > 0.14, !!a || this.estado === "FEAST" || this.estado === "FLIP_UP", this.idade / 20);
    // a presa sumiu faz 1 minuto: escapou, e isso dá raiva
    if (this.fugiu && this.idade - this.fugiu.em > 1200) {
      this.fugiu = null;
      v.escapou();
      this.voz.ribbit();
    }
    if (ehJogador(a) && this.serve(a) && ve(this.dim, this.e.getHeadLocation(), a.getHeadLocation())) cacada.viu(a);
    if (this.idade >= this.raiva2Em && v.raiva >= raiva2.CHEIA && raiva2.podeAgora(this)) this.comecaRaiva2(a);
  }
  /** (também pelo comando) Devolve false se não dá pra subir daqui. */
  ceuJa(p) {
    if (this.estado === "REVIVE" || this.estado === "CEU" || this.pedeRenasce || this.pedeCeu || !daPraSubir(this, p)) return false;
    this.pedeCeu = p;
    return true;
  }
  comecaCeu() {
    const p = this.pedeCeu;
    this.pedeCeu = null;
    this.interrompe();
    const h = this.e.getComponent("minecraft:health");
    h.setCurrentValue(h.effectiveMax * 0.5);
    this.voz.mudo(376);
    this.muda("CEU");
    this.ritmo(1);
    this.mira(p);
    this.noCeu = new RaivaDoCeu(this, p);
  }
  voltouDoCeu() {
    const { p, pegou } = this.noCeu;
    this.noCeu.limpa();
    this.noCeu = null;
    this.ataqueEm = this.idade + 5;
    if (pegou) return this.matou(pegou.a, pegou.onde, true);
    this.muda("CHASE");
    if (this.serve(p)) this.mira(p);
  }
  comecaRaiva2(p) {
    this.pedeRaiva2 = null;
    if (!this.serve(p)) return;
    this.raiva2Em = this.idade + raiva2.DE_NOVO;
    this.irritado = null;
    this.voz.para();
    this.mira(p);
    this.muda("RAGE2");
    this.para();
    this.furia2 = new raiva2.Raiva2(this, p);
  }
  comRaiva2() {
    const f = this.furia2, r = f ? f.tick() : "nada";
    if (!r) return;
    this.furia2 = null;
    this.voz.mudoAte = 0;
    if (r === "nada") {
      this.vontades.acalma(raiva2.SOBRA);
      return this.muda("CHASE");
    }
    this.mira(f.p);
    if (r === "perto") {
      this.acertou = false;
      this.muda("JUMP_PIN");
      this.reto2 = true;
      toca(this.dim, this.boca(), "froggydude.leap", { volume: 1.5, pitch: 0.9 });
      return;
    }
    this.muda("CHASE");
    this.voz.som("froggydude.frenzy_run", 58, { forca: true, volume: 3, pitch: 0.95 });
    this.dispara = new raiva2.Disparada(this, f.p);
  }
  /** O pulo absurdo da raiva 2. Chegou: 4 de dano e o braço; quem já não tem braço vai pra marreta. */
  puloAbsurdo(a, t) {
    const r = raiva2.voaReto(this, a, t);
    if (!r) return;
    this.reto2 = false;
    this.para();
    if (r === "errou") {
      this.ultimo = "JUMP_PIN";
      this.pronto.JUMP_PIN = this.idade + 30;
      this.ataqueEm = this.idade + 10;
      return this.muda("CHASE");
    }
    this.bate(a, this.dano(4), true);
    fere(this, a, 8);
    if (this.pedeFinal || !vivo(a)) return;
    this.fim("JUMP_PIN");
    if (daPraArrancar(a)) this.comecaBraco(a);
    else if (ehJogador(a)) this.comecaMarreta(a);
  }
  /** Um golpe de matar de uma vez (ou de quase metade da vida) derruba ele mole (Ragdoll.canKnock). Vê na hora do golpe: o empurrão já tira ele do chão. */
  tomba(p) {
    if (ehJogador(p) && this.livreAgora && this.raiva <= 0 && this.idade >= this.moleEm && this.e.isOnGround && !this.e.isInWater) this.pedeMole = p;
  }
  tombaNaPancada() {
    const p = this.pedeMole;
    this.pedeMole = null;
    if (this.livreAgora && vivo(p)) this.derrubado(p, true);
  }

  // ---------------------------------------------------------------- quem ele caça

  serve(p) {
    if (!vivo(p) || p.dimension.id !== this.dim.id) return false;
    if (!ehJogador(p)) return true;
    const m = p.getGameMode();
    return m === GameMode.Survival || m === GameMode.Adventure;
  }
  /** Essa pessoa ele pode caçar agora? (quem ele acabou de devorar fica em paz por 45 s) */
  caca1(p) {
    return this.serve(p) && this.idade >= (this.cheio.get(p.id) ?? 0);
  }
  /** Quem ele perdeu de vista faz menos de 1 minuto (o id). */
  get recemPerdida() {
    return this.perdida && this.idade - this.perdida.em < FAREJA ? this.perdida.id : undefined;
  }
  procura() {
    const eu = this.e.location, olho = this.e.getHeadLocation();
    const n = ia();
    let melhor = null, d0 = Infinity;
    for (const p of this.dim.getPlayers()) {
      const d = dist(p.location, eu);
      if (d >= d0 || !this.mente.viu(p) || !this.caca1(p) || !ve(this.dim, olho, p.getHeadLocation())) continue;
      melhor = p;
      d0 = d;
    }
    if (melhor || !this.faminto()) return melhor;
    d0 = 16 * n.ve;
    // sem ninguém e com fome: um bicho
    for (const type of COMIDA) {
      const b = this.dim.getEntities({ type, location: eu, maxDistance: 16 * n.ve, closest: 1 })[0];
      if (b && dist(b.location, eu) <= d0 && ve(this.dim, olho, peito(b))) {
        melhor = b;
        d0 = dist(b.location, eu);
      }
    }
    return melhor;
  }
  mira(a) {
    if (this.alvo === a) return;
    if (a) this.fugiu = null;
    else if (ehJogador(this.alvo) && vivo(this.alvo)) this.fugiu = { em: this.idade };
    if (ehJogador(this.alvo)) this.perdida = { id: this.alvo.id, em: this.idade };
    if (this.alvo) tenta(() => this.alvo.removeTag(ALVO));
    this.alvo = a;
    this.antes = null;
    this.velAlvo = { x: 0, y: 0, z: 0 };
    this.passoDela = this.semLinha = this.semSaber = this.colado = 0;
    if (a) {
      tenta(() => a.addTag(ALVO));
      this.perdeu = this.idade;
    }
  }
  /** Achou (ou achou de novo) alguém: vai pra cima, e fala. Quem ele não viu nem ouviu, ele sabe só mais ou menos onde está. */
  acha(a) {
    const antes = this.perdida;
    if (ehJogador(a) && !this.mente.percebe(a) && !this.mente.viu(a)) this.mente.boato(a, 6, `sei mais ou menos por onde ${a.name} anda`);
    this.mira(a);
    this.muda("CHASE");
    this.ataqueEm = Math.max(this.ataqueEm, this.idade + ticks(12));
    // (na IA Real, chegando sem ser visto, ele não se anuncia: vem o "I see you")
    this.semVer = ehJogador(a) && this.meVe(a) ? 0 : 60;
    if (!ehJogador(a)) return;
    const faz = antes?.id === a.id ? this.idade - antes.em : Infinity;
    if (faz >= 60 && faz < ESQUECEU) this.voz.fala("FOUND");
    else if (faz >= ESQUECEU && !(ia().real && this.semVer)) this.voz.fala("SPOT") || this.voz.ribbit();
  }
  /** Ele aparece noutro lugar (cacada.js). */
  chegaEm(onde, rotation, dimension) {
    if (this.estado === "RASTRO") this.muda("IDLE");
    this.corre(0);
    this.e.clearVelocity();
    this.e.teleport(onde, { dimension, rotation });
    this.estava = this.caminho = null;
  }
  /** Olha pra lá, se não está no meio de nada. */
  olhaPra(onde) {
    if (this.estado === "IDLE" && this.andando <= 0) this.viraAosPoucos(rumo(this.e.location, onde), 30);
  }
  medeAlvo() {
    const a = this.alvo;
    if (!a) return;
    if (!this.serve(a) || dist(a.location, this.e.location) > 110) {
      this.mira(null);
      return;
    }
    const l = a.location;
    if (this.antes) {
      const v = sub(l, this.antes);
      if (tam(v) < 4) {
        this.velAlvo = soma(vezes(this.velAlvo, 0.7), vezes(v, 0.3));
        const q = plano(v) - this.passoDela;
        this.passoDela += q * (q > 0 ? 0.15 : 0.05);
      }
    }
    this.antes = { ...l };
  }

  aToa() {
    const v = plano(this.e.getVelocity());
    if (v > 0.02) this.andando = 8;
    else if (this.andando > 0) this.andando--;
    this.corre(0.11);
    if (this.cacando > 0) this.cacando--;
    if (this.cacando > 0) this.pose(this.andando > 0 ? "run" : "crouch_idle");
    else this.pose(this.andando > 0 ? "walk" : "idle");
    if (this.idade % 10 === 0) {
      const a = this.procura();
      if (a) return this.acha(a);
      if (this.vaiProcurar()) return;
    }
    if (this.idade % 160 === 0 && chance(0.4)) chance(0.3) ? this.voz.fala("HUNGRY") : this.voz.som("froggydude.ambient", 40) || this.voz.ribbit();
  }

  /** Ninguém à vista: segue um cheiro ou um palpite, se tiver. */
  vaiProcurar() {
    const p = achaRastro(this);
    if (!p && !temPalpite(this)) return false;
    this.muda("RASTRO");
    this.busca = p ? new Rastro(this, p) : new Procura(this);
    return true;
  }
  buscando() {
    const b = this.busca, r = b ? b.tick() : "perdi";
    if (this.estado !== "RASTRO") return;
    if (r === "achei") return this.acha(b.p);
    const a = this.idade % 10 === 0 && this.procura();
    if (a) return this.acha(a);
    if (r) {
      if (r === "desisti") this.voz.ribbit();
      if (b instanceof Rastro) this.vontades.perdeuRastro();
      return this.muda("IDLE");
    }
    this.cacando = b.correndo ? 20 : Math.max(0, this.cacando - 1);
    this.andando = this.passada > 0.02 ? 8 : Math.max(0, this.andando - 1);
    const raiva = this.raiva > 0;
    if (this.cacando > 0) this.pose(this.andando > 0 ? (raiva ? "run_frenzy" : "run") : raiva ? "frenzy_idle" : "crouch_idle");
    else this.pose(this.andando > 0 ? "walk" : "idle");
    if (raiva) return;
    this.gritaCorrendo(null, this.passada);
  }

  // ---------------------------------------------------------------- a caçada

  caca() {
    const a = this.alvo;
    this.cacando = 20;
    if (!a) return this.muda("IDLE");
    if (this.querCabeca) {
      if (daNaCabeca(this, a) && this.e.isOnGround) return this.comecaCabeca(a);
      if (this.idade > this.querCabeca) (this.querCabeca = 0), this.cansa();
      else this.ataqueEm = Math.max(this.ataqueEm, this.idade + 2); // só chega perto
    }
    if (!this.dispara && this.querFase2()) return this.comecaFase2();
    if (this.idade >= this.iscaEm && this.idade % 5 === 0 && ehJogador(a)) {
      const carne = achaIsca(this);
      if (carne) return this.comecaIsca(carne);
    }
    const eu = this.e.location, l = a.location, d = dist(eu, l);
    const vejo = ve(this.dim, this.e.getHeadLocation(), peito(a));
    if (ehJogador(a)) {
      this.semLinha = vejo || d < NAO_PERDE ? 0 : this.semLinha + 1;
      this.semSaber = d < NAO_PERDE || this.mente.percebe(a) ? 0 : this.semSaber + 1;
      if (!this.dispara && (this.semLinha > SEM_LINHA || this.semSaber > SEM_SABER)) {
        this.mira(null);
        return void (this.vaiProcurar() || this.muda("IDLE"));
      }
      if (!this.dispara && this.demora.tick(this, a, d)) return;
    } else if (vejo || d < 16) this.perdeu = this.idade;
    else if (this.idade - this.perdeu > 400 * ia().ve) return this.mira(null);
    if (portas(this, a)) return this.corre(0);
    if (nada(this, a, d)) return;
    // mais rápido que ela sempre, só um pouco (na fase 2, bem mais): FroggyCombatGoal.chaseSpeed
    const v = Math.min(1, Math.max(0.355, this.passoDela) * (1 + ((this.raiva > 0 ? 0.5 : 0.25) * ia().corre) / 1.1));
    if (this.espiando(a, d, vejo)) return;
    if (!this.irritado && (!this.forcado || this.forcado === "JUMP_PIN") && (this.contra(a, d, vejo) || this.cola(a, d, vejo, v))) return;
    this.corre(d > 2 ? v : 0); // colado nela ele para (senão entrava dentro dela)
    if (d > 2 && vejo) this.correReto(a, d, v);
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
    else if (this.andando > 0) this.pose(this.raiva > 0 || this.dispara ? "run_frenzy" : "run");
    else this.pose(this.raiva > 0 ? "frenzy_idle" : "crouch_idle");

    const foge = this.chegando(a) < -0.12;
    // golpe pedido por comando que não cabe colado nela: em 2 segundos desiste (ele ficava parado pra sempre)
    this.naoCabe = this.forcado && this.forcado !== "BITE" && d < 2.8 ? (this.naoCabe ?? 0) + 1 : 0;
    if (this.naoCabe > 40) this.forcado = null;
    // com os ribbits subindo ele só vem chegando: o ataque é depois de transformar
    // (na disparada da raiva 2 ele não para pra golpe de longe)
    if (this.idade >= this.ataqueEm && !this.irritado && !(this.dispara && d > 4)) {
      const g = this.escolhe(a, d, vejo);
      if (g && (this.forcado || !this.irritaSe(a, d))) return this.comeca(g, a);
    }
    if (d > 6 && foge && ehJogador(a)) {
      if (this.idade >= this.falaCaca) this.falaCaca = this.idade + (this.voz.fala("CHASE") ? 200 + inteiro(200) : 20);
      else if (this.idade % 50 === 0 && chance(0.5)) this.voz.ribbit();
    }
    this.gritaCorrendo(a, meu);
    if (this.subiuDe !== undefined && this.e.isOnGround) {
      // subiu atrás de quem achou que estava a salvo lá em cima
      if (eu.y - this.subiuDe >= 3 && ehJogador(a) && d < 5 && vejo && this.idade >= (this.alcancouEm ?? 0) && this.voz.fala("CAUGHT_UP", true)) this.alcancouEm = this.idade + 600;
      this.subiuDe = undefined;
    }
    if (this.raiva > 0 && --this.dor <= 0) {
      this.dor = 50 + inteiro(50);
      this.voz.som("froggydude.pain", 25);
    }
  }
  /** Vem pra cima dele: ele pula primeiro (counterPounce), no máximo a cada 3 s. */
  contra(a, d, vejo) {
    const sobe = Math.abs(a.location.y - this.e.location.y);
    if (d < 1.2 || d > 8 || sobe > 1.4 || this.chegando(a) <= 0.06 || this.idade < this.ataqueEm || this.idade < this.contraEm) return false;
    if (!vejo || !a.isOnGround || !this.e.isOnGround || (ia().real && this.raiva > 0) || this.irritaSe(a, d)) return false;
    this.contraEm = this.idade + ticks(CONTRA);
    this.comeca("JUMP_PIN", a);
    return true;
  }
  /** Colou atrás de quem foge: acompanha por 8 ticks e dá o bote (tail); transformado, no Real, derruba sem pular. */
  cola(a, d, vejo, v) {
    const foge = a.isOnGround && this.chegando(a) < -0.08 && Math.abs(a.location.y - this.e.location.y) < 1.2 && vejo;
    if (!foge || d > COLADO || (this.idade < this.ataqueEm && !this.colado)) {
      this.colado = 0;
      return false;
    }
    const tromba = ia().real && this.raiva > 0;
    if (++this.colado < COLA || (tromba && d > 2.2 && !this.encosta(a, 0.4))) {
      const q = plano(this.velAlvo), atras = q > 0.01 ? (tromba ? -0.4 : -1.2) / q + 2 : 2;
      const onde = soma(a.location, vezes({ x: this.velAlvo.x, y: 0, z: this.velAlvo.z }, atras)), p = Math.min(1, v * 1.1);
      this.corre(p);
      this.reta(rumo(this.e.location, onde), Math.min(8, d), p);
      this.pose(this.raiva > 0 ? "run_frenzy" : "run");
      return true;
    }
    this.colado = 0;
    if (!tromba) return this.comeca("JUMP_PIN", a), true;
    this.bate(a, this.dano(5), true);
    fere(this, a, 5);
    if (!this.pedeFinal && vivo(a)) ehJogador(a) ? this.comecaMarreta(a) : this.fim("BITE");
    return true;
  }
  /** Galopando de quatro rápido: o "po-po-po" (runFoursChant); na fase 2, o grito dela (frenzyRunYell). */
  gritaCorrendo(a, meu) {
    if (this.raiva > 0) {
      if (!ehJogador(a) || meu < 0.15 || this.idade < (this.gritoEm ?? 0)) return;
      if (this.voz.som("froggydude.frenzy_run", 58)) this.gritoEm = this.idade + 160 + inteiro(120);
      return;
    }
    this.galope = meu >= 0.24 && this.e.isOnGround ? (this.galope ?? 0) + 1 : 0;
    if (this.galope < 10 || this.idade < (this.poEm ?? 0)) return;
    if (this.voz.som("froggydude.run_fours", 64, { pitch: entre(0.95, 1.05) })) this.poEm = this.idade + 240 + inteiro(240);
  }
  /**
   * Dá pra correr reto nesse rumo pelos próximos blocos? (sem parede, buraco nem água: FroggyCombatGoal.clearRun). O caminho inteiro
   * ele confere a cada 5 ticks ou quando o rumo muda; os 2 blocos na frente, todo tick (ler bloco pesa: no celular isso conta).
   */
  reto(r, longe) {
    const c = this.caminho, mesmo = c && this.idade - c.em < 5 && c.r.x * r.x + c.r.z * r.z > 0.985;
    if (mesmo && !c.ok) return false;
    const ok = this.limpo(r, mesmo ? 1.6 : longe);
    if (!mesmo || !ok) this.caminho = { em: this.idade, r, ok };
    return ok;
  }
  limpo(r, longe) {
    const eu = this.e.location, em = (s, y) => tenta(() => this.dim.getBlock({ x: Math.floor(eu.x + r.x * s), y: Math.floor(eu.y + y), z: Math.floor(eu.z + r.z * s) }));
    let ultimo = "";
    for (let s = 0.7; s <= longe; s += 0.8) {
      const k = `${Math.floor(eu.x + r.x * s)},${Math.floor(eu.z + r.z * s)}`;
      if (k === ultimo) continue;
      ultimo = k;
      const pe = em(s, 0.1), cara = em(s, 1.1), chao = em(s, -0.5);
      if (!pe || pe.isLiquid || !vazado(pe) || !vazado(cara) || cara.isLiquid) return false;
      if (!chao || chao.isLiquid || PERIGO.test(chao.typeId) || (vazado(chao) && vazado(em(s, -1.5)))) return false;
    }
    return true;
  }
  /**
   * Correndo com o caminho limpo, quem leva ele é o cérebro, em linha reta (FroggyCombatGoal.beeline). O andar do Bedrock leva uns 12
   * ticks pra pegar velocidade depois de cada golpe (no Java são 4) e segue pelas costas. Com parede, buraco ou água na frente, o andar
   * do jogo dá a volta.
   *
   * O rumo: pra onde ela VAI estar, se está fugindo (e o nível prevê); do Extra pra cima, também até quem vai pulando, e em ziguezague,
   * trocando de lado a cada 0,4 s, quando miram nele (dodgeAim).
   */
  correReto(a, d, v) {
    const n = ia(), eu = this.e.location, r = rumo(eu, a.location), chao = a.isOnGround, alto = Math.abs(a.location.y - eu.y);
    if (!this.e.isOnGround || this.e.isInWater || (alto > 1.7 && this.t > 16)) return;
    const rumos = [r];
    if (n.corta && this.chegando(a) < -0.08 && (chao || n.truques) && alto <= (chao ? 1.1 : 1.7))
      rumos.unshift(rumo(eu, soma(a.location, vezes({ x: this.velAlvo.x, y: 0, z: this.velAlvo.z }, Math.min(12, d / 0.75) * n.preve)), r));
    if (n.truques && d >= 4 && d <= 40 && this.miraEmMim(a)) {
      const lado = Math.floor(this.idade / 8) % 2 ? 1 : -1, q = { x: r.x * 4 - r.z * 2.5 * lado, y: 0, z: r.z * 4 + r.x * 2.5 * lado };
      rumos.unshift(vezes(q, 1 / plano(q)));
    }
    const pra = rumos.find((q) => this.reto(q, Math.min(8, d)));
    if (!pra) return (this.ganho = 1);
    this.puxa(pra, v);
  }
  /** Reto nesse rumo, se o caminho está limpo (senão, quem leva é o andar do jogo). */
  reta(r, longe, v) {
    if (!this.e.isOnGround || this.e.isInWater) return;
    if (this.reto(r, longe)) this.puxa(r, v);
    else this.ganho = 1;
  }
  puxa(pra, v) {
    // o andar do jogo soma com o empurrão: o ganho desce conforme ele pega, até o passo de verdade ser o pedido
    if (this.t <= 1) this.ganho = 1;
    else if (this.t > 6) this.ganho = cl((this.ganho ?? 1) + cl((0.5 * (v - this.passada)) / v, -0.12, 0.12), 0.3, 1.3);
    const alvo = ((v * (1 - 0.546 ** this.t)) / RENDE) * (this.ganho ?? 1), vel = this.e.getVelocity();
    this.vira(pra);
    this.e.applyImpulse({ x: pra.x * alvo - vel.x, y: 0, z: pra.z * alvo - vel.z });
    this.andando = 8;
  }
  /** Arco puxado, besta ou tridente apontado pra ele (uns 20 graus). */
  miraEmMim(a) {
    if (!mirando.has(a.id)) return false;
    const o = a.getHeadLocation(), pra = sub(soma(this.e.location, { x: 0, y: 1.5, z: 0 }), o), l = tam(pra), d = a.getViewDirection();
    return l > 0.01 && (d.x * pra.x + d.y * pra.y + d.z * pra.z) / l > 0.93;
  }
  /** Ela está vendo ele agora? (na frente dela e sem parede no meio) */
  meVe(a) {
    const o = a.getHeadLocation(), r = rumo(o, this.e.location), d = a.getViewDirection(), l = plano(d);
    return l < 0.05 || ((d.x * r.x + d.z * r.z) / l > 0.4 && ve(this.dim, o, this.e.getHeadLocation()));
  }
  /** IA Real, o "I see you" (RealTactics.announce): chegou por trás sem ser visto, fala, rodeia devagar, e no fim da fala o bote. */
  espiando(a, d, vejo) {
    if (!ia().real || !ehJogador(a) || this.raiva > 0 || this.cansado > 0) return false;
    const viu = this.meVe(a);
    this.semVer = viu ? 0 : (this.semVer ?? 0) + 1;
    if (this.espia === undefined) {
      if (this.semVer < 60 || d < 6 || d > 22 || !vejo || !this.e.isOnGround || this.chegando(a) < -0.15 || this.idade < (this.espiaEm ?? 0) || !this.voz.fala("SEE_YOU", true)) return false;
      this.espia = this.idade;
      this.espiaEm = this.idade + 3600 + inteiro(1200);
    }
    const t = this.idade - this.espia;
    if (t >= 134 || (viu && t > 10) || d < 3) {
      this.espia = undefined;
      this.ataqueEm = this.idade; // virou e viu, ou a fala acabou: pra cima
      return false;
    }
    this.corre(d > 6 ? 0.12 : 0);
    this.andando = plano(this.e.getVelocity()) > 0.02 ? 8 : Math.max(0, this.andando - 1);
    this.pose(this.andando > 0 ? "run" : "crouch_idle");
    if (d <= 6) this.encara(a);
    return true;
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
    this.subiuDe ??= eu.y;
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
    const forcado = this.forcado, n = ia();
    if (!vejo) return null;
    const alto = a.location.y - this.e.location.y > 2.5 || !this.e.isOnGround;
    let ok = GOLPES.filter((g) => {
      if (forcado) return g === forcado && this.alcanca(g, a, d);
      // o jeito Real (RealTactics.allows): transformado só corre e morde, não cai do céu, e de quem foge só a mordida
      if (n.real && g !== "BITE" && (this.raiva > 0 || g === "SKY_DROP" || this.chegando(a) < -0.08)) return false;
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
    return plano(sub(soma(a.location, vezes(this.velAlvo, ticks * ia().preve)), this.e.location)) <= max;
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
    // a língua que ergue: metade das vezes, em vez de morder, ele puxa de volta e arranca o braço
    this.querBraco = g === "TONGUE_CAPTURE" && daPraArrancar(a) && (this.forcaBraco || chance(0.5));
    this.forcaBraco = false;
  }
  ateEla(a, max) {
    return Math.min(dist(this.boca(), peito(a)), max) + 0.25;
  }
  dano(base) {
    return base * ia().dano * (this.raiva > 0 ? RAIVA : 1);
  }
  /** Bate de verdade. "seco" = sem empurrar (quem está no chão fica no chão). */
  bate(a, quanto, seco = false) {
    if (!vivo(a)) return false;
    const q = quanto * resistencia(a), fim = vida(a) + absorve(a) <= q, esc = escudoDe(a, this);
    this.batendo = true;
    this.golpe = { id: a.id, q }; // main.js põe este dano no lugar do que sobrou da armadura (golpe.js)
    // sem dizer quem bateu não empurra; o golpe que mata diz (a mensagem de morte sai com o nome dele), e o que vem pelas costas de quem
    // está com o escudo levantado também (sem saber de onde veio, o jogo deixava o escudo segurar até por trás)
    const r = tenta(() => a.applyDamage(quanto, seco && !fim && !esc?.costas ? { cause: EntityDamageCause.entityAttack } : { cause: EntityDamageCause.entityAttack, damagingEntity: this.e }), false);
    this.batendo = false;
    this.golpe = null;
    if (this.pedeFinal) return (this.acertou = true); // mataria: virou o golpe final (main.js), que começa no próximo tick
    if (r) this.acertou = true;
    else if (esc && segurou(a, esc)) tenta(() => arrancaEscudo(this, a, esc));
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
          if (d <= 3 && ve(this.dim, this.e.getHeadLocation(), peito(a))) {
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
        if (this.reto2) return this.puloAbsurdo(a, t);
      // (o bote normal)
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
    this.pronto[g] = this.idade + ticks(DESCANSO[g] ?? 40) * meio;
    if (lingua(g)) this.linguaEm = this.idade + ticks(160 + inteiro(100)) * meio;
    this.ataqueEm = this.idade + ticks(12 + inteiro(10)) * meio;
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
        if (ehJogador(a) && inteiro(5) < 2) this.voz.fala("POUNCE");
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
    const la = soma(a.location, vezes({ x: this.velAlvo.x, y: 0, z: this.velAlvo.z }, b.ar * ia().preve));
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
    if (!alto && chance(0.5)) this.comecaMarreta(a);
    else this.comecaComer(a, true);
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
        while (this.cap.sobe > 0 && !this.cabe(ponto(base, dir, 2.4, this.cap.y0 + this.cap.sobe))) this.cap.sobe -= 0.25;
        this.gancho = new Gancho(this, a);
        if (this.gancho.ok) {
          // a fita curva quem desenha é o cliente, com a mesma conta deste caminho (tools/fita.py)
          this.e.setProperty("froggydude:longe", cl(this.cap.longe, 0, 14));
          this.e.setProperty("froggydude:sobe", this.cap.sobe);
          this.e.setProperty("froggydude:base", cl(this.cap.y0 - base.y, -4, 4));
          this.e.setProperty("froggydude:fita", 1);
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
      const k = 1 - (1 - (t - 6) / 14) ** 2.2;
      longe = c.longe + (2.4 - c.longe) * k;
      y = c.y0 + c.sobe * k;
    } else if (t <= 58) {
      const s = Math.sin(((t - 20) * Math.PI * 2) / 26);
      longe = 2.4 + 0.05 * s;
      y = c.y0 + c.sobe + 0.1 * s;
    } else {
      const k = Math.min(1, (t - 58) / 8) ** 2;
      longe = 2.4 - 1.5 * k;
      y = c.y0 + c.sobe + (base.y + 0.4 - c.y0 - c.sobe) * k;
    }
    const quer = ponto(base, c.dir, longe, y);
    if (this.cabe(quer)) c.ultimo = quer;
    this.gancho.leva(c.ultimo, base);
    const mira = soma(c.ultimo, { x: 0, y: 1.17, z: 0 }), b = this.boca();
    this.e.setRotation({ x: (-Math.atan2(mira.y - b.y, Math.max(0.3, plano(sub(mira, b)))) * 180) / Math.PI, y: giro(c.dir) });
    if (t < 67) return false;
    // puxou pra boca: morde, e metade das vezes já derruba e come vivo
    this.gancho.larga(ponto(base, c.dir, 1.6, base.y + 0.1));
    this.gancho = null;
    if (this.querBraco && daPraArrancar(a)) {
      this.fim("TONGUE_CAPTURE");
      this.comecaBraco(a);
      return true;
    }
    this.bate(a, this.dano(5), true);
    fere(this, a, 6);
    toca(this.dim, this.boca(), "froggydude.bite", { pitch: entre(0.9, 1.1) });
    if (!vivo(a)) return true;
    this.fim("TONGUE_CAPTURE");
    if (chance(0.5)) this.comecaComer(a, true);
    return true;
  }
  cabe(p) {
    return livre(this.dim, p) && livre(this.dim, soma(p, { x: 0, y: 1, z: 0 })) && livre(this.dim, soma(p, { x: 0, y: 1.8, z: 0 }));
  }

  // ---------------------------------------------------------------- o pulo que some no céu

  pulaoDoCeu(a, t) {
    if (!this.saiu) {
      this.encara(a);
      if (t === 1) this.voz.som("froggydude.sky_drop", 70, { forca: true });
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
      if (this.vy > 0 && t > CEU.sai + 1 && this.e.location.y - this.yAntes < 0.05) this.vy = 0; // bateu a cabeça (num galho): cai
      this.yAntes = this.e.location.y;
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
      this.comecaMarreta(a);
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
  comecaMarreta(a) {
    this.doLado(a, LONGE_SMASH);
    this.muda("SMASH");
    derruba(a, this, "smash");
    treme(a, 0.6, 4); // curta: o primeiro soco vem em 5 ticks, e tremida soma com tremida
    this.socos = 0;
    this.falou = false;
  }
  marreta() {
    const a = this.alvo, t = this.t;
    if (!this.presaOk(a)) return this.larga();
    if (t >= SMASH) return this.comecaComer(a, false); // esmagou: agora come vivo
    this.segue(a, LONGE_SMASH);
    if (t < 5) return;
    const soca = !((t - 5) % 5) && this.socos < 24;
    if (soca) (this.socos++, (this.golpeT = t));
    if (t - this.golpeT <= 10) camera(a, this, "smash", t - this.golpeT, this.socos % 2 ? 1 : -1);
    if (!soca) return;
    if (this.socos === 1) this.voz.som("froggydude.smash_chant", 118, { forca: true });
    // 24 socos de 0,2: o Bedrock só deixa entrar um dano a cada 10 ticks, então um sim, um não, com o dobro
    if (this.socos % 2) this.bate(a, this.dano(0.4), true);
    fere(this, a, 5);
    treme(a, 0.45, 4);
    if (!this.voz.falando) toca(this.dim, this.e.location, "froggydude.smash", { pitch: entre(0.8, 1.05) });
  }
  comecaComer(a, fala) {
    this.voz.tocando === "froggydude.smash_chant" && this.voz.para();
    this.doLado(a, LONGE_PIN);
    this.muda("PIN_HOLD");
    derruba(a, this, "pin");
    treme(a, 0.8, 18);
    this.ritmo(cl(0.95 + (this.raiva > 0 ? 0.3 : 0) + entre(0, 0.15), 0.8, 1.4));
    this.fase = 0;
    this.golpeT = -99;
    this.mordidas = 0;
    this.falou = false;
    this.bracoEm = daPraArrancar(a) && chance(0.35) ? 50 : -1; // no meio da flexão ele resolve arrancar o braço
    this.voz.fala("PIN", fala);
  }
  come() {
    const a = this.alvo, t = this.t;
    if (!this.presaOk(a) || t >= PIN) return this.larga();
    if (t === this.bracoEm && daPraArrancar(a)) return this.comecaBraco(a);
    this.segue(a, LONGE_PIN);
    if (t - this.golpeT <= 10) camera(a, this, "pin", t - this.golpeT);
    if (!this.falou && t >= 15) this.falou = this.voz.fala(vida(a) <= 6 ? "LAST_BITE" : "ON_TOP");
    // a cabeça bate embaixo uma vez por volta da flexão (7 ticks na velocidade 1); a que tira vida é uma sim, uma não
    const antes = this.fase;
    this.fase = (this.ritmoAgora ?? 1) * t - 3;
    if (t < 9 || Math.floor((this.fase - 3) / 7) <= Math.floor((antes - 3) / 7)) return;
    const doi = ++this.mordidas % 2 === 1;
    if (doi) (this.bate(a, this.dano(1.05), true), (this.golpeT = t));
    if (!vivo(a)) return;
    if (doi) camera(a, this, "pin", 0);
    fere(this, a, doi ? 3 : 1);
    toca(this.dim, this.boca(), doi ? "froggydude.bite" : "froggydude.chew", { volume: doi ? 0.85 : 0.7, pitch: entre(0.9, 1.15) });
    treme(a, doi ? 0.6 : 0.35, 4);
  }

  // ---------------------------------------------------------------- arranca o braço e come (runArmRip, runArmEat)

  comecaPeloComando() {
    const a = this.pedeBraco;
    this.pedeBraco = null;
    if (!daPraArrancar(a) || this.estado === "FINISHER") return;
    this.gancho?.larga();
    this.gancho = null;
    this.mira(a);
    this.comecaBraco(a);
  }
  comecaBraco(a) {
    this.doLado(a, LONGE_RIP);
    this.muda("ARM_RIP");
    derruba(a, this, "rip");
    this.golpeT = -99;
    this.voz.fala("PIN");
  }
  rasga() {
    const a = this.alvo, t = this.t;
    if (t < RIP_ARRANCA && !this.presaOk(a)) return this.larga();
    if (t - this.golpeT <= 10 && t < RIP_LARGA) camera(a, this, "rip", t - this.golpeT);
    if (t < RIP_ARRANCA) {
      this.segue(a, LONGE_RIP);
      if (t === RIP_CRAVA) {
        // crava os dentes no ombro, e fica de boca aberta até arrancar
        this.golpeT = t;
        this.bate(a, this.dano(1), true);
        camera(a, this, "rip", 0);
        toca(this.dim, this.boca(), "froggydude.bite", { pitch: entre(0.9, 1.1) });
        fere(this, a, 8);
        treme(a, 0.6, 4);
      } else if (t > RIP_CRAVA && t < RIP_ARRANCA - 1 && (t - RIP_CRAVA) % 2 === 0) {
        fere(this, a, 3); // sacode a cabeça rasgando: a cada tranco espirra
        if ((t - RIP_CRAVA) % 4 === 0) treme(a, 0.4, 4);
      }
      if (t >= RIP_CRAVA) this.abre(4);
      return;
    }
    if (t === RIP_ARRANCA && vivo(a)) {
      this.encara(a);
      const onde = ombro(a);
      this.temBraco = arranca(a);
      this.golpeT = t;
      this.bate(a, this.dano(4), true);
      if (this.pedeFinal || !vivo(a)) return;
      camera(a, this, "rip", 0);
      fere(this, a, 20);
      this.suja(0.6);
      // o jato sai do braço que ficou na boca, pra cima e pra trás dele: do ombro, passava inteiro na frente da câmera dela
      const r = rumo(a.location, this.e.location), em = soma(onde, vezes(sub(this.boca(), onde), 0.55));
      jato(this.dim, em, { x: r.x, y: 1.6, z: r.z }, 60, 10);
      poca(this.dim, em, 1.6);
      naCara(this.dim, em);
      treme(a, 1, 8);
    }
    if (t > RIP_ARRANCA && t <= RIP_ARRANCA + 18 && (t - RIP_ARRANCA) % 2 === 0) {
      this.babaSangue(4);
      this.abre(4);
    }
    if (t === RIP_LARGA) {
      soltaDe(this); // ela pode fugir enquanto ele come; daqui o braço na boca é o dele
      if (this.temBraco) this.naBoca(1);
    }
    if (t < RIP) return;
    if (this.temBraco) this.muda("ARM_EAT");
    else {
      this.ataqueEm = this.idade + 15;
      this.muda("CHASE");
    }
  }
  /** Come na frente dela: mastiga, engole e digere. Não persegue enquanto isso. */
  comeBraco() {
    const t = this.t, a = this.alvo;
    this.para();
    if (a) this.viraAosPoucos(rumo(this.e.location, a.location), 10);
    if (t <= ENGOLE && t % 2 === 0) this.naBoca(t >= ENGOLE ? 0 : Math.round((1 - (0.75 * t) / ENGOLE) * 1000) / 1000);
    for (const m of MORDE) {
      if (t === m) {
        toca(this.dim, this.boca(), "froggydude.chew", { pitch: entre(0.85, 1.15) });
        this.manchaBoca(0, 0.2);
        this.voz.fala("CHEWING");
      } else if (t === m + 2) this.babaSangue(8);
      else if (t > m + 4 && t <= m + 19 && (t - m) % 2 === 0) this.babaSangue(3);
    }
    if (t === ENGOLE) {
      const h = this.e.getComponent("minecraft:health");
      tenta(() => h.setCurrentValue(Math.min(h.effectiveMax, h.currentValue + h.effectiveMax * 0.15)));
      this.suja(0.5);
      this.estraga(2);
      this.voz.fala("ATE_ARM", true);
    }
    if (t < COME) return;
    this.ataqueEm = this.idade + ticks(20);
    this.muda("CHASE");
  }
  viraAosPoucos(d, max) {
    const y = this.e.getRotation().y, falta = ((giro(d) - y + 540) % 360) - 180;
    this.e.setRotation({ x: 0, y: y + cl(falta, -max, max) });
  }
  /** Sangue saindo da boca enquanto sacode ou mastiga (spawnMouthBlood): espirra pra frente e despenca do queixo. */
  babaSangue(n) {
    const y = (this.e.getRotation().y * Math.PI) / 180, f = { x: -Math.sin(y), y: 0, z: Math.cos(y) }, l = this.e.location;
    const onde = soma(l, { x: f.x * 0.35, y: 1.56, z: f.z * 0.35 });
    jato(this.dim, onde, { x: f.x, y: 0.5, z: f.z }, n * 3.2, 4);
    jato(this.dim, onde, { x: 0, y: -1, z: 0 }, n * 3.2, 1.2);
    poca(this.dim, soma(l, vezes(f, 0.45)), 0.15 + n * 0.015);
    this.suja(n * 0.02);
  }

  larga() {
    if (this.voz.tocando === "froggydude.smash_chant") this.voz.para();
    soltaDe(this);
    solta(this.alvo);
    this.ataqueEm = this.idade + 20;
    this.muda("CHASE");
  }

  // ---------------------------------------------------------------- matou: o banquete

  /** O golpe que mataria (FinisherEvents): em vez de morrer na hora, a cena. */
  comecaFinal(soCabeca = false) {
    const a = this.pedeFinal;
    this.pedeFinal = null;
    if (!vivo(a) || !this.serve(a)) return;
    this.cabeca?.larga();
    this.cabeca = null;
    this.gancho?.larga();
    this.gancho = null;
    this.mira(a);
    this.muda("FINISHER");
    this.final = new Final(this, a, soCabeca);
  }
  matou(a, onde = tenta(() => ({ ...a.location }), this.e.location), semJato = false) {
    if (this.noCeu) return void (this.noCeu.pegou = { a, onde: { ...onde } }); // matou caindo do céu: pousa primeiro
    this.final = null;
    const jog = ehJogador(a);
    if (this.gancho) {
      this.gancho.larga();
      this.gancho = null;
    }
    solta(a);
    this.voz.para();
    if (sangra(a)) {
      const meio = soma(onde, { x: 0, y: 0.8, z: 0 }), tinta = corDe(a.typeId ?? "");
      if (!semJato) jato(this.dim, meio, { x: 0, y: 1.2, z: 0 }, 60, 5, 1, tinta);
      if (!semJato) poca(this.dim, onde, 1.3, tinta);
      if (!semJato && tinta === corDe("")) naCara(this.dim, meio);
      this.suja(jog ? 1.5 : 1.2);
    }
    const cor = corNaBoca(a.typeId ?? "");
    if (!jog) this.manchaBoca(cor, 0.4); // (o jogador já manchou na cena)
    this.fome = this.idade + 1800;
    this.vontades.matou();
    this.estraga(2);
    this.mira(null);
    this.fugiu = null; // (este não escapou)
    if (jog) this.cheio.set(a.id, this.idade + 900);
    const tipo = a.typeId ?? "";
    this.festa = { onde, cor, tinta: corDe(a.typeId ?? ""), ate: 60 + inteiro(80), jog, n: 0, fala: jog ? "ATE_ARM" : /panda/.test(tipo) ? "ATE_PANDA" : FAZENDA.test(tipo) ? "ATE" : "ATE_ODD" };
    if (tipo === "minecraft:blaze") {
      // "freaking spicy": o blaze transforma ele
      this.voz.fala("SPICY", true);
      this.pediuFase2 = true;
    }
    this.muda("FEAST");
    this.ritmo(this.gana());
  }
  /** O quanto ele come com vontade (feastRate): com raiva, irritado, apanhando ou com fome, mais rápido. */
  gana() {
    const v = vida(this.e) / vidaMax(this.e), raiva = (this.raiva > 0 ? 0.3 : 0) + (this.irritado ? 0.15 : 0) + (this.idade - (this.doeuEm ?? -999) < 200 ? 0.1 : 0);
    if (v < 0.5) this.curando = true; // (com menos da metade da vida ele come pra se curar, até 90%)
    else if (v >= 0.9) this.curando = false;
    return cl(0.95 + raiva + (this.curando ? 0.2 : this.faminto() ? 0.06 : -0.1) + entre(-0.06, 0.06), 0.8, 1.4);
  }
  banquete() {
    const f = this.festa, t = this.t;
    if (this.estado === "FLIP_UP") {
      if (t >= 37) this.muda("IDLE");
      return;
    }
    if (t % 5 === 0) {
      const boca = soma(this.e.location, vezes(rumo(this.e.location, f.onde), 1.2));
      if (f.n % 4 === 3) this.manchaBoca(f.cor, 0.05);
      if (++f.n % 2) toca(this.dim, boca, "froggydude.chew", { volume: 0.8, pitch: entre(0.9, 1.2) });
      jato(this.dim, soma(boca, { x: 0, y: 0.2, z: 0 }), { x: 0, y: 1, z: 0 }, 5, 2, 1, f.tinta);
      const h = this.e.getComponent("minecraft:health");
      tenta(() => h.setCurrentValue(Math.min(h.effectiveMax, h.currentValue + h.effectiveMax * 0.006)));
    }
    if (t === 12) this.voz.fala("CHEWING");
    if (t < f.ate) return;
    this.voz.fala(f.fala);
    if (chance(0.5)) this.emenda = this.voz.ate + 10; // "want more", meio segundo depois
    // às vezes levanta dando o mortal (o dobro de chance se foi um jogador), se tem espaço em cima
    const l = this.e.location, cabe = [0.3, 1, TETO_MORTAL].every((y) => livre(this.dim, { x: l.x, y: l.y + 1.95 + y - 0.1, z: l.z }));
    if (cabe && chance(f.jog ? 0.5 : 0.25)) this.muda("FLIP_UP");
    else this.muda("IDLE");
  }

  // ---------------------------------------------------------------- a isca de carne (FroggyBaitGoal) e o irritado do nada (irk)

  comecaIsca(carne) {
    tenta(() => this.alvo.removeTag(ALVO)); // larga a caça: quem ele segue agora é a carne
    this.isca = new Isca(this, carne);
    this.muda("ISCA");
  }
  naIsca() {
    const falta = this.isca.tick();
    if (falta === undefined) return;
    this.iscaEm = this.idade + falta;
    this.ataqueEm = this.idade + 5;
    this.muda("CHASE");
  }
  /** Na hora de partir pra cima, às vezes a raiva vem antes do bote. */
  irritaSe(a, d) {
    if (!ehJogador(a) || d > IRRITA_LONGE) return false;
    if (a.id !== this.irritaCom) (this.irritaCom = a.id), (this.irritaEm = this.idade);
    if (this.idade < this.irritaEm) return false;
    this.irritaEm = this.idade + 600;
    return chance(IRRITA) && !tenta(() => this.e.hasTag("froggydude_calmo")) && this.irrita();
  }
  /** (também pelo comando) Começa a se irritar. Devolve false se não dá agora. */
  irrita() {
    if (this.raiva > 0 || this.cansado > 0 || this.idade < this.raivaEm || this.pediuFase2 || this.irritado || this.estado === "CONTORTING" || this.estado === "ROAR") return false;
    this.irritado = { t: -1 };
    return true;
  }
  /** Os ribbits cada vez mais altos, graves e colados, sem parar de correr; no último ele se transforma. */
  irritando() {
    const i = this.irritado;
    if (!this.alvo || this.raiva > 0) return void (this.irritado = null);
    if (i.t < 0) {
      // espera o golpe e um pouco da fala (no Java, a fala inteira: aqui ele ficava 5 segundos parado colado na pessoa)
      if (!this.livreAgora || (this.voz.falando && (i.espera = (i.espera ?? 0) + 1) <= 20)) return;
      this.voz.para();
      i.t = 0;
      this.voz.mudo(IRRITADO + 4);
    }
    const n = RIBBITS.indexOf(i.t), k = n / (RIBBITS.length - 1);
    if (n >= 0) toca(this.dim, this.boca(), "froggydude.ribbit", { volume: 1.6 + 1.4 * k, pitch: 1 - 0.18 * k + Math.random() * 0.06 });
    if (++i.t > IRRITADO) (this.irritado = null), (this.pediuFase2 = true);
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
      let geme = false;
      if (ESTALOS.includes(t) || (t >= this.estalo && t < 98)) {
        toca(this.dim, this.boca(), "froggydude.contort_crack", { volume: 1.6, pitch: entre(0.8, 1.2) });
        geme = t >= this.estalo && chance(1 / 3);
        if (t >= this.estalo) this.estalo = t + 8 + inteiro(14);
      }
      if (geme || GEMIDOS.includes(t)) toca(this.dim, this.boca(), "froggydude.contort_grunt", { volume: 1.6 });
      if (t === 59) this.pose("contort_hold");
      if (t === 98) {
        this.voz.mudoAte = 0;
        this.voz.som("froggydude.scream", 272, { forca: true });
      }
      if (t >= 165) this.muda("ROAR");
      return;
    }
    if (this.alvo) this.encara(this.alvo);
    if (t >= 10) {
      this.raiva = FASE2;
      this.dor = 40;
      this.ataqueEm = this.idade + 5;
      this.muda("CHASE");
    }
  }
  cansa() {
    this.cansado = 60;
    this.raivaEm = this.idade + 1200 + inteiro(600);
  }

  // ---------------------------------------------------------------- apanhando

  /** Antes do dano entrar: devolve quanto entra (0 = nada). "tinha" = a vida antes do golpe (main.js). */
  antesDoDano(fonte, quanto, tinha) {
    const c = fonte.cause;
    const acabou = c === EntityDamageCause.void || c === EntityDamageCause.selfDestruct || c === EntityDamageCause.override; // /kill e o fundo do mundo
    if ((this.estado === "REVIVE" || this.pedeRenasce || this.pedeCeu || this.estado === "RAGE2" || (this.noCeu && !this.noCeu.apanha)) && !acabou) return 0; // remontando, no céu ou na raiva 2 nada machuca
    if (c === EntityDamageCause.fall && this.idade < this.semQueda) return 0;
    if (this.raiva > 0 && c === EntityDamageCause.projectile) {
      // à prova de bala na fase 2 (aqui dentro o jogo não deixa tocar som: fica pro fim do tick)
      system.run(() => toca(this.dim, this.boca(), "froggydude.escudo"));
      return 0;
    }
    if (acabou) return quanto;
    if (this.estado === "FEAST" || this.estado === "ARM_EAT") quanto *= 1.5; // comendo ele fica mais vulnerável
    quanto = this.resiste(fonte, quanto);
    if (quanto <= 0) return 0;
    this.bruto = quanto; // antes da armadura: é esta conta que solta quem está embaixo dele
    // a armadura do Java (10 de armadura, 4 de dureza)
    if (c === EntityDamageCause.entityAttack || c === EntityDamageCause.projectile || c === EntityDamageCause.entityExplosion || c === EntityDamageCause.blockExplosion)
      quanto *= 1 - Math.max(2, 10 - quanto / 3) * 0.04;
    // o golpe que mataria: a 1ª morte nunca é a morte
    if (quanto >= tinha - 1e-3) {
      if ((this.pedeRenasce = planeja(this, c))) return 0;
      // não renasceu: às vezes a raiva leva ele pro céu (uma vez só: tonto da queda, morre de verdade)
      const p = fonte.damagingEntity;
      if (!this.noCeu && ehJogador(p) && chance(CHANCE_CEU) && this.ceuJa(p)) return 0;
    }
    return quanto;
  }
  /** (também pelo comando) Se despedaça agora. Devolve false se não dá. */
  renasceJa(bum) {
    if (this.estado === "REVIVE" || this.pedeRenasce) return false;
    return !!(this.pedeRenasce = planoRenascer(this, bum));
  }
  /** O que ele estava fazendo acaba aqui: solta quem tinha preso (no golpe final, quem já perdeu um braço não sobrevive). */
  comecaRenascer() {
    const p = this.pedeRenasce;
    this.pedeRenasce = null;
    this.interrompe();
    this.renasceu = true;
    tenta(() => this.e.setDynamicProperty("renasceu", true));
    tenta(() => this.e.extinguishFire(false));
    const h = this.e.getComponent("minecraft:health");
    h.setCurrentValue(h.effectiveMax * 0.5);
    this.pele(); // o sangue da metade da vida já nos pedaços
    this.voz.morre(this.e);
    this.voz.mudo(90);
    this.muda("REVIVE");
    this.ritmo(1);
    this.renasce = new Renasce(this, p);
  }
  /** Larga tudo que estava fazendo (se despedaçou, ou subiu). */
  interrompe() {
    if (this.estado === "CONTORTING" || this.estado === "ROAR") this.raiva = FASE2;
    this.acaba(true);
    this.mira(null);
    this.mente.esquece("me interromperam");
    this.fugiu = this.pedeFinal = this.festa = this.pedeRaiva2 = this.pedeMole = null;
    this.espia = undefined;
    this.pediuFase2 = false;
    this.irritado = null;
  }
  /** De pé de novo, com metade da vida: volta a caçar quem estiver por perto. */
  levantou() {
    this.renasce = null;
    const eu = this.e.location, perto = this.dim.getPlayers({ location: eu, maxDistance: 64 }).filter((p) => this.serve(p)).sort((a, b) => dist(a.location, eu) - dist(b.location, eu))[0];
    this.muda(perto ? "CHASE" : "IDLE");
    if (perto) this.mira(perto);
    this.ataqueEm = this.idade + 5;
  }
  resiste(fonte, quanto) {
    if (Number.isNaN(quanto)) return 0;
    const max = vidaMax(this.e), q = fonte.damagingEntity;
    const mao = fonte.cause === EntityDamageCause.entityAttack && q ? tenta(() => q.getComponent("minecraft:equippable")?.getEquipment(EquipmentSlot.Mainhand)?.typeId) : undefined;
    if (mao && /_axe$/.test(mao)) quanto = Math.min(quanto, MACHADO);
    if (this.raiva > 0 || this.dispara || this.furia) quanto *= TRANSFORMADO;
    const chave = mao ?? (tenta(() => fonte.damagingProjectile?.typeId) || fonte.cause);
    if (this.adaptado.has(chave)) quanto = Math.min(quanto, max * ADAPTADO);
    else if (quanto >= max) {
      this.adaptado.add(chave);
      this.tomba(q);
      system.run(() => {
        tenta(() => this.e.setDynamicProperty("adaptado", JSON.stringify([...this.adaptado])));
        tenta(() => toca(this.dim, this.boca(), "froggydude.anula"));
      });
      return 0;
    }
    if (quanto <= max * TETO || Math.random() < SORTE) return quanto;
    if (quanto >= max * 0.4) this.tomba(q);
    return max * TETO;
  }
  apanhou(fonte, quanto) {
    this.cabeca?.doeu(fonte);
    this.mole?.apanhou(fonte);
    if (ehJogador(fonte.damagingEntity)) this.isca?.cospe();
    if (this.furia) this.furia.apanhou = true;
    const c = fonte.cause, q = fonte.damagingEntity;
    if (q) this.vontades.apanhou(quanto / vidaMax(this.e));
    if (q) this.doeuEm = this.idade;
    // quem está embaixo dele se solta com um golpe bem dado, antes do braço sair
    if (q && this.bruto >= SOLTA && q.id === this.alvo?.id && (this.estado === "SMASH" || this.estado === "PIN_HOLD" || (this.estado === "ARM_RIP" && this.t < RIP_ARRANCA))) this.larga();
    if (/fire|lava|magma/i.test(c)) this.estraga(1);
    else if (/xplosion|anvil/i.test(c) || (/fall/i.test(c) && quanto >= 4)) this.estraga(3);
    const r = Math.random();
    if (r < 0.35) this.voz.fala("PAIN") || this.voz.som("froggydude.hurt", 10);
    else if (r < 0.7) this.voz.ribbit();
    else this.voz.som("froggydude.hurt", 10);
    if (ehJogador(q) && this.serve(q)) this.mente.doeu(q);
    if (q && q.id !== this.e.id && this.livreAgora && this.serve(q) && (!this.alvo || (ehJogador(q) && !ehJogador(this.alvo)))) this.acha(q);
  }
  /** Saiu do mundo ou morreu: ninguém fica preso. No golpe final, quem já perdeu um braço só sobrevive se ele sumiu sem morrer. */
  acaba(morreu = false) {
    this.renasce?.limpa();
    this.renasce = null;
    if (morreu && !tenta(() => this.e.isValid, false)) some(this.e);
    this.final?.aborta(!morreu);
    this.noCeu?.limpa();
    this.furia2?.limpa();
    this.noCeu = this.furia2 = this.dispara = null;
    this.reto2 = false;
    if (morreu) this.acabaEntrada();
    this.cabeca?.larga();
    this.mole?.limpa();
    this.cabeca = this.mole = this.furia = null;
    this.entrada = null; // (sumiu com o mapa no meio dela: faz de novo quando voltar)
    this.gancho?.larga();
    this.gancho = null;
    this.isca?.larga();
    this.isca = null;
    this.busca?.acaba();
    this.busca = null;
    soltaDe(this);
    if (this.alvo) {
      solta(this.alvo);
      tenta(() => this.alvo.removeTag(ALVO));
    }
    this.voz.para();
  }
}

/** Quanto a velocidade horizontal inicial anda em n ticks no ar (o mesmo atrito do Java). */
const fatorAr = (n) => 1 + (0.546 * (1 - 0.91 ** (n - 1))) / 0.09;
