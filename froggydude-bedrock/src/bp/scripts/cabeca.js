// A cutscene JOGÁVEL da cabeça (entity/HeadGrab, client/cutscene/GrabCamera, client/HeadGrabHud): no fim da raiva ele pula em cima de
// quem persegue, olha, crava a boca na cabeça e chacoalha por 4,2 s. Dá pra se soltar: 2 golpes de espada ou machado, 3 socos ou 1 tiro
// de arco, besta ou tridente. Soltou, ele voa mole (mole.js); não soltou, é o golpe final, só a cabeça.
import { EasingType, EntityDamageCause, EquipmentSlot, HudElement, HudVisibility, InputMode } from "@minecraft/server";
import { texto } from "./ajustes.js";
import { posa, prende, solta, treme } from "./presa.js";
import { toca } from "./som.js";
import { filmando } from "./tela.js";
import { bateu, cl, dist, ehJogador, giro, plano, rumo, soma, sub, tam, tenta, ve, vezes, vivo } from "./util.js";

const PULO = 14, JANELA = 84, PUXA = 9, CRAVA = 17, LADO = 1.8;
export const DE_NOVO = 1200;
/** Onde ele fica (Finisher.froggySpot: por cima do quadril dela) e a câmera do plano aberto do vídeo (GrabCamera). */
const ONDE = -0.2, CABECAS = 0.95, LONGE = 1.6, ANGULO = Math.PI / 3, ALTO = 0.25, MIRA = 0.56, ATRAS = 0.25;
const TREME = { y: 1.1, x: 0.8 };
const LAMINA = /(_sword|_axe|trident|mace|_spear)$/, ATIRA = /:(bow|crossbow)$/;
/** Some só o que o Java não tem; a vida, a fome, os itens e o botão de bater ficam. */
const SOME = [HudElement.PaperDoll, HudElement.ToolTips, HudElement.Crosshair];
const ALERTA = String.fromCharCode(0xec00); // o triângulo (font/glyph_EC.png)

const naMao = (p) => tenta(() => p.getComponent("minecraft:equippable").getEquipment(EquipmentSlot.Mainhand)?.typeId) ?? "";
/** Quantos acertos o que está na mão pede (1 = atirar). */
export const precisa = (item) => (ATIRA.test(item) ? 1 : LAMINA.test(item) ? 2 : 3);
/** Pra que lado a boca dele está na sacudida, de -1 a 1; os picos são os quadros da animação (HeadGrab.shake). */
export function sacode(t) {
  if (t <= CRAVA) return 0;
  const u = (t - CRAVA) / LADO - 0.5, k = Math.floor(u);
  return u < 0 ? (t - CRAVA) / (LADO / 2) : (k % 2 ? -1 : 1) * (1 - 2 * (u - k));
}
/** Dá pra pular na cabeça dessa pessoa agora? */
export const da = (sapo, p) => ehJogador(p) && sapo.serve(p) && dist(p.location, sapo.e.location) < 6 && ve(sapo.dim, sapo.e.getHeadLocation(), p.getHeadLocation());

export class Cabeca {
  constructor(sapo, p) {
    this.sapo = sapo;
    this.p = p;
    this.t = 0; // no bote e, montado, desde que agarrou
    this.montou = false;
    this.acertos = 0;
    this.ultimo = this.balanco = -100;
    const d = rumo(sapo.e.location, p.location), l = plano(sub(p.location, sapo.e.location));
    this.h = d; // pra onde a cabeça dela vai ficar: longe de onde ele veio
    sapo.vira(d);
    const v = Math.min(1.1, 0.25 + l * 0.16) * 1.25; // (o atrito do chão come o 1º tick aqui, no Java não)
    sapo.joga({ x: d.x * v, y: 0.38, z: d.z * v });
    toca(sapo.dim, sapo.e.location, "froggydude.leap", { volume: 2, pitch: 0.9 });
    sapo.abre(PULO + JANELA);
  }
  /** Devolve "errou", "soltou" ou "arrancou" quando acaba. */
  tick() {
    const { sapo, p } = this, t = ++this.t;
    if (!vivo(p) || !sapo.serve(p)) return "errou";
    if (!this.montou) {
      const d = dist(sapo.e.location, p.location);
      if ((t >= 3 && d < 2.2) || (t >= PULO && d < 4.5)) this.agarra();
      else if (t >= PULO + 10) return "errou";
      return;
    }
    if (!sapo.segura(p)) return "errou";
    this.segura(false);
    this.camera(t);
    if (t === CRAVA) {
      toca(sapo.dim, this.boca(), "froggydude.bite", { volume: 1.3, pitch: 0.8 });
      treme(p, 0.8, 6);
    } else if (t > CRAVA && t % PUXA === 0) {
      const k = Math.min(1, t / JANELA);
      treme(p, 0.3 + 0.4 * k, 7);
      if (t % (PUXA * 2) === 0) toca(sapo.dim, this.boca(), "froggydude.crack", { volume: 0.5 + 0.5 * k, pitch: 1.2 - 0.3 * k });
    }
    if (this.dever !== undefined && t > this.dever) this.cobra();
    if (this.acertos >= this.quer) return "soltou";
    if (t >= JANELA) return "arrancou";
    if (t % 3 === 0) this.avisa(t);
  }
  boca() {
    return this.em(0.75, 0, 0.6);
  }
  /** Um ponto a partir do corpo dela: ao longo (a cabeça é pra frente), pro lado esquerdo dele, pra cima. */
  em(ao, lado, alto) {
    const { h, chao: c } = this;
    return { x: c.x + h.x * ao + h.z * lado, y: c.y + alto, z: c.z + h.z * ao - h.x * lado };
  }
  /** Montou: ela deitada embaixo, a câmera de fora, o rugido. */
  agarra() {
    const { sapo, p } = this;
    this.montou = true;
    this.t = 0;
    this.quer = precisa(naMao(p));
    const l = p.location, r = tenta(() => sapo.dim.getBlockFromRay({ x: l.x, y: l.y + 0.5, z: l.z }, { x: 0, y: -1, z: 0 }, { maxDistance: 6.5, includePassableBlocks: false, includeLiquidBlocks: true }));
    this.chao = r && !r.block.isLiquid ? { x: l.x, y: bateu(r).y, z: l.z } : { ...l };
    sapo.agarrou(); // o estado muda antes de prender: é ele que diz quem está presa
    tenta(() => p.runCommand("camerashake stop @s"));
    if (prende(p, sapo)) tenta(() => p.onScreenDisplay.setHudVisibility(HudVisibility.Hide, SOME));
    filmando(p, true);
    this.segura(true);
    posa(p, "vitima_cabeca");
    this.escolheCamera();
    this.camera(0);
    treme(p, 1.4, 14);
    sapo.voz.fala("ROAR", true);
    sapo.abre(JANELA + 10);
    toca(sapo.dim, sapo.e.location, "froggydude.pin", { volume: 1.4, pitch: 0.85 });
    this.avisa(0);
  }
  /** Os dois no lugar, ele por cima, virado pra cabeça dela. */
  segura(agora) {
    const { sapo, p, h } = this;
    if (agora || dist(p.location, this.chao) > 0.2) tenta(() => p.teleport(this.chao, { rotation: { x: 0, y: giro(vezes(h, -1)) }, keepVelocity: false }));
    const o = this.em(ONDE, 0, 0);
    if (agora || dist(sapo.e.location, o) > 0.02) sapo.e.clearVelocity(), sapo.e.teleport(o, { rotation: { x: 0, y: giro(h) } });
  }

  // ---------------------------------------------------------------- a câmera, de fora e baixinha, parada; treme com a sacudida

  escolheCamera() {
    const mira = this.em(ONDE + CABECAS - ATRAS, 0, MIRA);
    const lugar = (lado) => {
      const o = this.em(ONDE + CABECAS + Math.cos(ANGULO) * LONGE, lado * Math.sin(ANGULO) * LONGE, ALTO), d = sub(o, mira), n = tam(d);
      const r = tenta(() => this.sapo.dim.getBlockFromRay(mira, vezes(d, 1 / n), { maxDistance: n, includePassableBlocks: false }));
      return r ? soma(bateu(r), vezes(d, -0.2 / n)) : o;
    };
    const a = lugar(1), b = lugar(-1); // o lado com mais espaço livre
    this.olho = dist(a, mira) >= dist(b, mira) - 0.3 ? a : b;
    const d = sub(mira, this.olho);
    this.giros = { x: (-Math.atan2(d.y, Math.hypot(d.x, d.z)) * 180) / Math.PI, y: giro(d) };
  }
  camera(t) {
    if (t > 0 && t <= CRAVA) return;
    const entra = cl((t - CRAVA) / 4, 0, 1), s = sacode(t + 1), { x, y } = this.giros; // leva 1 tick pra chegar: manda o do tick que vem
    const rotation = { x: x + TREME.x * Math.sin(t * 2.3) * entra, y: y + TREME.y * s * entra };
    tenta(() => this.p.camera.setCamera("minecraft:free", { location: this.olho, rotation, ...(t ? { easeOptions: { easeTime: 0.05, easeType: EasingType.Linear } } : {}) }));
  }

  // ---------------------------------------------------------------- o alerta em cima da barra de itens

  avisa(t) {
    const { p, quer, acertos } = this, falta = cl(1 - t / JANELA, 0, 1), n = Math.round(falta * 24), pisca = Math.floor(t / 3) % 2 ? "§4" : "§c";
    const dedo = quer > 1 && tenta(() => p.inputInfo.lastInputModeUsed) === InputMode.Touch; // no toque, agachar também vale
    const frase = quer === 1 ? texto(p, "qte.shoot") : texto(p, quer === 2 ? "qte.hit" : "qte.punch", acertos, quer);
    tenta(() => p.onScreenDisplay.setActionBar({ rawtext: [{ text: `§f${ALERTA} §l${pisca}` }, frase, { text: `§r §f${ALERTA}\n` }, ...(dedo ? [{ text: "§7" }, texto(p, "qte.sneak"), { text: "\n" }] : []),
      { text: `§c${"|".repeat(n)}§8${"|".repeat(24 - n)}` }] }));
  }

  // ---------------------------------------------------------------- apanhando

  /**
   * Quem está embaixo bateu o braço: vale um golpe, mire onde mirar (no Java o clique também vai direto nele: a mira do jogo sairia da
   * câmera de fora). `segurando` = o jogo repete isto sozinho com o botão apertado (quebrando bloco): aí só o primeiro vale.
   */
  golpe(p, segurando) {
    if (!this.montou || p.id !== this.p.id) return;
    const seguido = segurando && this.t - this.balanco < 9;
    this.balanco = this.t;
    if (this.quer === 1 || seguido || this.t - this.ultimo < 4) return;
    this.ultimo = this.t;
    this.acertos++;
    this.dever ??= this.t; // se o golpe não pegou nele de verdade, o dano vem daqui
    toca(this.sapo.dim, this.boca(), "froggydude.pancada", { volume: 1, pitch: 0.8 });
    this.avisa(this.t);
  }
  /** O dano de quem está embaixo entrou de verdade. */
  doeu(fonte) {
    if (!this.montou || fonte.damagingEntity?.id !== this.p.id) return;
    if (fonte.damagingProjectile) return this.tiro(this.p);
    if (this.quer === 1 && !this.cobrando) this.acertos = 1; // deu com o arco nele
    this.dever = undefined;
  }
  /** Atirou: conta na hora em que a flecha sai (deitada, de cara nele, não tem como errar). */
  tiro(p) {
    if (!this.montou || p?.id !== this.p.id) return;
    this.acertos = this.quer;
    this.foiTiro = true;
  }
  cobra() {
    this.dever = undefined;
    this.cobrando = true;
    tenta(() => this.sapo.e.applyDamage(this.quer === 2 ? 7 : 1, { cause: EntityDamageCause.entityAttack, damagingEntity: this.p }));
    this.cobrando = false;
  }
  /** Acabou, de um jeito ou de outro. */
  larga() {
    if (!this.montou) return;
    filmando(this.p, false);
    solta(this.p);
    tenta(() => this.p.onScreenDisplay.setActionBar("§r"));
  }
}

// ---------------------------------------------------------------- a raiva (entity/Rage.java)

const ESTALO = 12, PARA = 3.2, DE_NOVO_LONGE = 6.5, PERTO = 2, AVANCA = 50, INVESTIDAS = 3;
/** Levou tiro caído: estala o pescoço, avança, para na cara da pessoa ofegando, avança de novo; no fim, o bote na cabeça. */
export class Raiva {
  constructor(sapo, p) {
    this.sapo = sapo;
    this.p = p;
    this.fase = "estala";
    this.t = 0;
    this.vezes = 0;
    sapo.pose("rage_crack");
    this.som("froggydude.crack", 1.2, 0.8);
    sapo.voz.som("froggydude.scream", 60, { forca: true });
    sapo.abre(40);
  }
  som(nome, volume, pitch) {
    toca(this.sapo.dim, this.sapo.boca(), nome, { volume, pitch });
  }
  muda(fase, pose) {
    this.fase = fase;
    this.t = 0;
    this.sapo.pose(pose);
  }
  avanca() {
    this.vezes++;
    this.muda("avanca", "run_frenzy");
    this.sapo.voz.ribbit();
  }
  para(d) {
    this.muda("para", "rage_idle");
    this.parou = d;
    this.fica = 30 + Math.floor(Math.random() * 41);
    this.estalou = false;
    this.sapo.abre(this.fica);
    this.sapo.para();
  }
  /** Devolve true quando acabou a paciência. */
  tick() {
    const { sapo, p } = this, t = ++this.t;
    if (!vivo(p) || !sapo.serve(p)) return true;
    const d = dist(p.location, sapo.e.location);
    if (d > 48) return true;
    if (this.fase === "avanca") {
      sapo.modo("caca");
      sapo.corre(0.5);
      if (ve(sapo.dim, sapo.e.getHeadLocation(), p.getHeadLocation())) sapo.correReto(p, d, 0.5);
      if (d <= PARA + plano(sapo.e.getVelocity()) * 3 || t >= AVANCA) this.para(d);
      return false;
    }
    sapo.modo("cena");
    sapo.para();
    sapo.encara(p);
    if (this.fase === "estala") {
      if (t >= ESTALO) this.avanca();
      return false;
    }
    if (!this.estalou && t === Math.floor(this.fica / 2)) {
      this.estalou = true;
      sapo.pose("rage_crack");
      this.som("froggydude.crack", 1, 0.9 + Math.random() * 0.2);
    }
    if (this.estalou && t === Math.floor(this.fica / 2) + ESTALO) sapo.pose("rage_idle");
    // apanhou, ou a pessoa veio pra cima dele parado
    if (this.apanhou || (t >= 10 && d < PERTO && d < this.parou - 0.8)) return true;
    if (t >= 30 && d > DE_NOVO_LONGE && this.vezes < INVESTIDAS) this.avanca();
    else if (t >= this.fica) {
      if (this.vezes >= INVESTIDAS || d > DE_NOVO_LONGE) return true;
      this.avanca();
    }
    return false;
  }
}
