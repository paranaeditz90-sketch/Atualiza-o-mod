// O golpe final (FroggyFinisherGoal + CinematicCamera do Java): o golpe que mataria o jogador vira a cena. Ele arranca o braço
// esquerdo, o direito e a cabeça, nessa ordem, e só então a vítima morre. A pose dela, os pedaços na boca e os tocos são
// animações calculadas por tools/golpe_final.py; aqui ficam o relógio, a câmera, o sangue, os sons e o fim.
import { world, EasingType, EntityDamageCause, EquipmentSlot, GameMode, HudVisibility } from "@minecraft/server";
import { filmando } from "./tela.js";
import { SONS } from "./gerado.js";
import { cala, toca } from "./som.js";
import { jato, jorra, poca } from "./sangue.js";
import { dizCor, gore } from "./ajustes.js";
import { semBraco } from "./braco.js";
import { posa, prende, solta, treme } from "./presa.js";
import { bateu, cl, dist, ehJogador, giro, rumo, soma, tenta, vezes, vida, vidaMax, vivo } from "./util.js";

// ---------------------------------------------------------------- a tabela (entity/Finisher.java, em ticks)
const BEND_L = 14, BITE_L = 20, RIP_L = 32, CUT_1 = 66, BEND_R = 74, BITE_R = 80, RIP_R = 92, STILL = 124, BEND_H = 158, BITE_H = 163, RIP_H = 169;
const SWALLOW = 228;
export const END = 232;
const GULPS_L = [37, 50], GULPS_R = [94, 110], GULPS_H = [215, 222], GONE_L = 64, GONE_R = 120;
/** O áudio da cena começa no tick 4 da tabela (FinisherAudio.START_TICK). */
const AUDIO = 4, CLOSE = RIP_H + 4;
/** Quem a língua já tinha deixado sem o braço esquerdo: a cena começa no direito (Finisher.SKIP), com as poses "_r" e o áudio dela. */
const SEM_ESQUERDO = 60, SO_CABECA = BEND_H - 16;
/** Gore desligado: a tela fica preta de um tick ao outro (CinematicCamera: 4 ticks pra escurecer, 6 pra voltar). */
const ESCURO = [[BEND_L + 2, RIP_L + 14], [BEND_R + 2, RIP_R + 14], [BEND_H + 2, END + 14]];

/** id da vítima -> a cena dela */
const cenas = new Map();
export const naCena = (id) => cenas.get(id);

/** Quem saiu do jogo no meio da cena volta com esta marca: ele termina o que começou (FinisherEvents.onReturn). */
const FUGIU = "froggydude_final";
const cobrando = new Map();
export function cobra() {
  for (const p of world.getAllPlayers()) {
    if (cenas.has(p.id) || !tenta(() => p.hasTag(FUGIU), false)) {
      cobrando.delete(p.id);
      continue;
    }
    // depois dos segundos em que o jogo não deixa quem acabou de entrar levar dano
    const n = (cobrando.get(p.id) ?? 0) + 1;
    cobrando.set(p.id, n);
    if (n < 8) continue;
    p.removeTag(FUGIU);
    const m = p.getGameMode();
    if (!vivo(p) || (m !== GameMode.Survival && m !== GameMode.Adventure)) continue;
    dizCor(p, "§c", "fled_finisher");
    p.kill();
  }
}

/** Totem na mão salva, como no jogo normal. */
export function temTotem(p) {
  const e = tenta(() => p.getComponent("minecraft:equippable"));
  return [EquipmentSlot.Mainhand, EquipmentSlot.Offhand].some((s) => tenta(() => e.getEquipment(s)?.typeId) === "minecraft:totem_of_undying");
}

// ---------------------------------------------------------------- os planos da câmera (CinematicCamera)
// [tick, ao longo da cabeça dela, pro lado esquerdo dela, pra cima]
const POS_A = [[0, 2.3, 1.45, 0.3], [RIP_L, 2.2, 1.38, 0.3], [CUT_1, 2.1, 1.3, 0.32]];
const LOOK_A = [[0, -0.15, 0.05, 1.25], [BEND_L, -0.05, 0.12, 1.05], [BITE_L, 0.35, 0.3, 0.45], [RIP_L, 0.35, 0.3, 0.55], [RIP_L + 6, -0.05, 0.15, 1.35], [CUT_1, -0.1, 0.1, 1.4]];
const POS_B = [[CUT_1, 2.3, 1.45, 0.3], [STILL, 2.15, 1.35, 0.3], [BEND_H, 2.05, 1.25, 0.32], [CLOSE, 2, 1.2, 0.32]];
const LOOK_B = [[CUT_1, -0.1, 0.1, 1.3], [BEND_R, -0.05, 0.12, 1.05], [BITE_R, 0.35, 0.3, 0.45], [RIP_R, 0.35, 0.3, 0.55], [RIP_R + 6, -0.05, 0.15, 1.35], [STILL, -0.1, 0.1, 1.4], [BEND_H, -0.05, 0.05, 1.2], [BITE_H, 0.5, 0.02, 0.45], [RIP_H, 0.5, 0, 0.55], [CLOSE, 0.1, 0, 1.4]];
const POS_C = [[CLOSE, 0.92, 0.95, 1.58], [END, 0.82, 0.88, 1.62]];
const LOOK_C = [[CLOSE, 0, 0.05, 1.8], [END, 0, 0.05, 1.82]];

/** O lugar numa trilha, entrando e saindo devagar de cada ponto. */
function trilha(k, t) {
  let a = k[0], b = k[k.length - 1];
  if (t <= a[0]) b = a;
  else if (t >= b[0]) a = b;
  else for (let i = 0; i < k.length - 1; i++) if (t < k[i + 1][0]) { a = k[i]; b = k[i + 1]; break; }
  let f = b[0] > a[0] ? (t - a[0]) / (b[0] - a[0]) : 0;
  f = f * f * (3 - 2 * f);
  return [1, 2, 3].map((i) => a[i] + (b[i] - a[i]) * f);
}
/** O tranco de arrancar: a câmera dá um soco e volta. */
const tranco = (t, em) => (t < em || t > em + 12 ? 0 : 2.2 * (1 - (t - em) / 12));

/** A câmera no tick t: { lugar, olha, treme }. "lados" = o lado do plano 1 e o do plano 2 (+1 o esquerdo dela). */
export function plano(t, lados) {
  if (t >= CLOSE) return { lugar: trilha(POS_C, t), olha: trilha(LOOK_C, t), forca: t < SWALLOW ? 2.6 : 0.8 };
  const b = t >= CUT_1, [a, s, u] = trilha(b ? POS_B : POS_A, t), l = trilha(b ? LOOK_B : LOOK_A, t);
  return { lugar: [a, s * lados[b ? 1 : 0], u], olha: [l[0], b ? -l[1] : l[1], l[2]], forca: tranco(t, b ? RIP_R : RIP_L) };
}

export class Final {
  /** soCabeca = ela não se soltou da cutscene da cabeça: os braços ficam, e a cena começa quando ele abaixa pra ela (Finisher.HEAD_ONLY). */
  constructor(sapo, a, soCabeca = false) {
    this.sapo = sapo;
    this.a = a;
    const falta = !soCabeca && semBraco(a), qual = soCabeca ? "_h" : falta ? "_r" : "";
    this.de = soCabeca ? SO_CABECA : falta ? SEM_ESQUERDO : 0;
    this.t = this.de - 1;
    this.nome = "froggydude.finisher" + qual;
    sapo.pose("finisher" + qual);
    this.arrancou = false;
    this.fases = [0, 1, 2].map(() => Math.random() * 6.2832);
    // ele vem por trás dos pés: a cabeça da vítima aponta pra longe dele
    const h = (this.h = rumo(sapo.e.location, a.location, rumo({ x: 0, y: 0, z: 0 }, tenta(() => sapo.e.getViewDirection(), { x: 0, y: 0, z: 1 }))));
    this.l = { x: -h.z, y: 0, z: h.x };
    this.chao = this.ondeCaiu(a.location);
    this.roteiro = SONS[this.nome] !== undefined; // com a voz, a cena inteira toca o áudio do vídeo e o resto cala
    cenas.set(a.id, this);
    solta(a);
    prende(a, sapo);
    tenta(() => a.addTag(FUGIU));
    this.lados = this.escolheLados();
    this.segura(true);
    // quem desligou o gore vê ela se debatendo, mas inteira (e a tela de quem está na cena escurece nas partes feias)
    for (const corta of [true, false]) {
      posa(a, (corta ? "vitima_final" : "vitima_inteira") + qual, world.getAllPlayers().filter((q) => !!gore(q).corta === corta), 0);
    }
    this.escuro = gore(a).corta ? [] : ESCURO;
    filmando(a, true); // a câmera está do lado de fora: nada na lente
    tenta(() => a.onScreenDisplay.setHudVisibility(HudVisibility.Hide));
    tenta(() => a.camera.fade({ fadeColor: { red: 0, green: 0, blue: 0 }, fadeTime: { fadeInTime: 0, holdTime: 0.05, fadeOutTime: 0.25 } }));
    if (!soCabeca) sapo.voz.fala("PIN", true);
    this.som("froggydude.pin", this.chao, 1, 0.9, true);
  }
  /** Um ponto no corpo deitado: ao longo da cabeça, pro lado esquerdo dela, pra cima. */
  em([ao, lado, alto]) {
    const c = this.chao, { h, l } = this;
    return { x: c.x + h.x * ao + l.x * lado, y: c.y + alto, z: c.z + h.z * ao + l.z * lado };
  }
  /** O chão embaixo dela (até 6 blocos); na água ou no vazio fica onde está. */
  ondeCaiu(p) {
    const r = tenta(() => this.sapo.dim.getBlockFromRay({ x: p.x, y: p.y + 0.5, z: p.z }, { x: 0, y: -1, z: 0 }, { maxDistance: 6.5, includePassableBlocks: false, includeLiquidBlocks: true }));
    if (!r || r.block.isLiquid) return { ...p };
    return { x: p.x, y: bateu(r).y, z: p.z };
  }
  som(nome, onde, volume, pitch, sempre = false) {
    if (sempre || !this.roteiro) toca(this.sapo.dim, onde, nome, { volume, pitch });
  }
  /** Os dois no lugar: ela onde caiu, ele em pé por cima do quadril dela, virado pra cabeça. */
  segura(agora) {
    const { sapo, a, chao, h } = this;
    if (agora || dist(a.location, chao) > 0.2) tenta(() => a.teleport(chao, { rotation: { x: 0, y: giro(vezes(h, -1)) }, keepVelocity: false }));
    const p = this.em([-0.2, 0, 0]);
    if (agora || dist(sapo.e.location, p) > 0.02) {
      sapo.e.clearVelocity();
      sapo.e.teleport(p, { rotation: { x: 0, y: giro(h) } });
    }
  }

  tick() {
    const { sapo, a } = this;
    if (!vivo(a) || a.dimension.id !== sapo.dim.id) return this.aborta();
    const t = ++this.t;
    sapo.abre(4); // a boca escancarada do começo ao fim
    this.segura(false);
    this.camera(t);
    this.evento(t);
    if (t >= END) this.termina();
  }

  // ---------------------------------------------------------------- a câmera

  /** O plano 1 do lado com mais espaço, o 2 do outro. */
  escolheLados() {
    const de = this.em([0, 0, 1]), folga = (s) => {
      const ate = this.em([2.3, 1.45 * s, 0.3]);
      return dist(de, this.livreAte(de, ate, 0));
    };
    const e = folga(1), d = folga(-1);
    if (e < 2 && d > e + 0.4) return [-1, 1];
    if (d < 2 && e > d + 0.4) return [1, 1];
    return [1, -1];
  }
  /** De "de" até "ate" sem atravessar bloco: se tem parede no meio, para um pouco antes dela. */
  livreAte(de, ate, recuo = 0.25) {
    const d = soma(ate, vezes(de, -1)), n = Math.hypot(d.x, d.y, d.z), dir = vezes(d, 1 / n);
    const r = tenta(() => this.sapo.dim.getBlockFromRay(de, dir, { maxDistance: n, includePassableBlocks: false }));
    if (!r) return ate;
    return soma(bateu(r), vezes(dir, -recuo));
  }
  balanca(eixo, tempo) {
    const p = this.fases[eixo];
    return Math.sin(tempo * (2.1 + eixo * 0.7) + p) * 0.6 + Math.sin(tempo * (5.3 + eixo * 1.1) + p * 1.7) * 0.4;
  }
  camera(t) {
    const { a } = this;
    // corte seco no começo, na troca de lado e no close; no resto a câmera leva 1 tick pra chegar: manda o do tick que vem
    const corte = t === this.de || t === CUT_1 || t === CLOSE;
    if (t >= END) return;
    const q = corte ? t : t + 1;
    if (!corte && (q === CUT_1 || q === CLOSE)) return;
    const { lugar, olha, forca } = plano(q, this.lados), foco = this.em(olha), onde = this.livreAte(foco, this.em(lugar));
    const d = soma(foco, vezes(onde, -1));
    let y = giro(d), x = (-Math.atan2(d.y, Math.hypot(d.x, d.z)) * 180) / Math.PI;
    // câmera na mão: respira sempre um pouco, e treme no tranco e no close
    y += this.balanca(0, q * 0.35) * (0.5 + forca);
    x += this.balanca(1, q * 0.35) * (0.4 + forca);
    if (forca > 1) {
      y += this.balanca(0, q * 2.3) * forca;
      x += this.balanca(1, q * 2.3) * forca;
    }
    const com = corte ? {} : { easeOptions: { easeTime: 0.05, easeType: EasingType.Linear } };
    tenta(() => a.camera.setCamera("minecraft:free", { location: onde, rotation: { x: cl(x, -89, 89), y }, ...com }));
    if (t === this.de) tenta(() => a.camera.setFov({ fov: 70 }));
    if (t === CLOSE) tenta(() => a.camera.setFov({ fov: 62 }));
    if (t === CLOSE + 1) tenta(() => a.camera.setFov({ fov: 56, easeOptions: { easeTime: (END - CLOSE) / 20, easeType: EasingType.Linear } }));
  }

  // ---------------------------------------------------------------- o que acontece em cada tick

  evento(t) {
    const { sapo, h, l } = this, dim = sapo.dim;
    const e = this.em([0.48, 0.37, 0.14]), d = this.em([0.48, -0.37, 0.14]), p = this.em([0.62, 0, 0.14]);
    if (t === (this.de || AUDIO) && this.roteiro) toca(dim, soma(this.chao, { x: 0, y: 0.5, z: 0 }), this.nome);
    this.morde(t, BITE_L, RIP_L, e, l);
    this.morde(t, BITE_R, RIP_R, d, vezes(l, -1));
    this.morde(t, BITE_H, RIP_H, p, h);
    if (t === RIP_L) this.arranca(e, l, 0.34, CUT_1 - RIP_L);
    if (t === RIP_R) this.arranca(d, vezes(l, -1), 0.34, STILL - RIP_R + 6);
    if (t === RIP_H) {
      this.arranca(p, h, 0.42, SWALLOW - RIP_H);
      this.som("froggydude.crack", p, 1, 0.8);
    }
    // sacudindo o pedaço na boca
    if (t % 4 === 0 && ((t > RIP_L && t < GULPS_L[0]) || (t > RIP_R && t < GULPS_R[0]) || (t > RIP_H && t < GULPS_H[0]))) sapo.babaSangue(3);
    // engolindo: a cabeça vai pra trás, estalo de osso
    if (GULPS_L.includes(t) || GULPS_R.includes(t) || GULPS_H.includes(t)) {
      this.som("froggydude.chew", sapo.boca(), 1, 0.62);
      this.som("froggydude.crack", sapo.boca(), 0.8, 1.2);
      sapo.babaSangue(2);
    }
    if ((t === GONE_L && !this.de) || t === GONE_R) this.som("froggydude.chew", sapo.boca(), 0.8, 0.5);
    if (!this.roteiro) {
      if (t === GONE_R + 6) sapo.voz.fala("CHEWING", true);
      if (t === BEND_H - 18) sapo.voz.fala("LAST_BITE", true);
      if (t > RIP_H && t < GULPS_H[0] && (t - RIP_H) % 10 === 0) this.som("froggydude.chew", sapo.boca(), 1, 1);
      if (t === SWALLOW) this.som("froggydude.eat", sapo.boca(), 1, 0.8);
    }
    for (const [de, ate] of this.escuro)
      if (t === de - 4) tenta(() => this.a.camera.fade({ fadeColor: { red: 0, green: 0, blue: 0 }, fadeTime: { fadeInTime: 0.2, holdTime: (ate - de) / 20, fadeOutTime: 0.3 } }));
    // engoliu a cabeça: some no preto
    if (t === SWALLOW && !this.escuro.length) tenta(() => this.a.camera.fade({ fadeColor: { red: 0, green: 0, blue: 0 }, fadeTime: { fadeInTime: 0.3, holdTime: 2.5, fadeOutTime: 0.6 } }));
  }
  /** Crava, e sacode rasgando a cada 3 ticks até arrancar. */
  morde(t, crava, sai, onde, pra) {
    const dim = this.sapo.dim;
    if (t === crava) {
      this.som("froggydude.bite", onde, 1, 1);
      this.sapo.manchaBoca(0, 0.35);
      jato(dim, onde, soma(pra, { x: 0, y: 0.8, z: 0 }), 16, 4.4);
    } else if (t > crava && t < sai && (t - crava) % 3 === 0) jato(dim, onde, soma(pra, { x: 0, y: 1, z: 0 }), 8, 4);
  }
  /** Arrancou: estoura, o toco jorra, poça grande, e todo mundo perto treme. */
  arranca(onde, pra, forca, ticks) {
    const dim = this.sapo.dim, dir = soma(vezes(pra, 0.35), { x: 0, y: 1, z: 0 });
    this.arrancou = true;
    this.sapo.suja(0.5);
    jato(dim, onde, dir, 38, 8.4); // (BloodFx.burst: 24 pedidos x 1,6)
    jato(dim, onde, dir, 5, 6.7, 2.2); // os nacos maiores
    jorra(dim, onde, dir, forca * 20, ticks); // (BloodFx.streamAt)
    poca(dim, onde, 0.9);
    this.som("froggydude.rip", onde, 1, 0.85 + Math.random() * 0.15);
    for (const q of dim.getPlayers({ location: this.chao, maxDistance: 20 })) treme(q, 1.2 * (1 - dist(q.location, this.chao) / 20) + 0.2, 14);
  }
  // ---------------------------------------------------------------- o fim

  mata() {
    const { sapo, a } = this;
    this.devorou = true; // só este dano passa (main.js)
    sapo.batendo = true;
    tenta(() => a.applyDamage(100000, { cause: EntityDamageCause.entityAttack, damagingEntity: sapo.e }));
    sapo.batendo = false;
    if (vida(a) > 0) tenta(() => a.kill());
  }
  termina() {
    const { sapo, a } = this;
    this.acabou = true;
    tenta(() => a.removeTag(FUGIU)); // antes de morrer: a marca num morto iria com ele pro renascimento
    this.mata();
    cenas.delete(a.id);
    filmando(a, false);
    tenta(() => a.camera.setFov());
    const h = sapo.e.getComponent("minecraft:health");
    tenta(() => h.setCurrentValue(Math.min(h.effectiveMax, h.currentValue + vidaMax(sapo.e) * 0.25)));
    sapo.matou(a, this.chao);
  }
  /** Acabou antes da hora (ele morreu, ela saiu): se já tinha arrancado algo, ela não sobrevive. */
  aborta(vivoFica = false) {
    if (this.acabou) return;
    this.acabou = true;
    const { sapo, a } = this;
    if (this.roteiro) cala(this.nome);
    tenta(() => a.camera.setFov());
    tenta(() => a.camera.fade({ fadeColor: { red: 0, green: 0, blue: 0 }, fadeTime: { fadeInTime: 0, holdTime: 0, fadeOutTime: 0.3 } }));
    tenta(() => a.removeTag(FUGIU));
    if (this.arrancou && !vivoFica && vivo(a)) this.mata();
    cenas.delete(a.id);
    filmando(a, false);
    solta(a);
    if (sapo.final === this) {
      sapo.final = null;
      if (vivo(sapo.e)) sapo.muda("CHASE");
    }
  }
}
