// Quem ele pegou: deitado no chão embaixo dele (PinTracker) ou erguido pela língua (TongueHold).
import { world, EasingType, HudElement, HudVisibility, InputPermissionCategory as Tecla } from "@minecraft/server";
import { gore } from "./ajustes.js";
import { cl, dist, ehJogador, giro, rumo, soma, tenta, vezes, vivo } from "./util.js";

const TAG = "froggydude_preso";
const TRAVA = [Tecla.Movement, Tecla.Camera, Tecla.Jump, Tecla.Sneak, Tecla.Dismount];
/** Na cena some só o que o Java não tem (botões de toque, bonequinho, dicas); vida, itens e mira ficam, como lá. */
const SOME = [HudElement.TouchControls, HudElement.PaperDoll, HudElement.ToolTips];
/** id do jogador -> { p, sapo } */
const presos = new Map();

/**
 * Uma pose no corpo de quem foi pego, até a próxima (ou o `desfaz`). Nada de "para depois de N segundos": o q.anim_time da condição de
 * parada conta desde que a pessoa entrou em 3ª pessoa, não desde o começo da pose (vídeo do LM, 29/12: trocou a visão aos 6,6 s e o corpo
 * dele levantou aos 22,6 s, no meio da decapitação; a condição era "> 16"). A idade nunca é negativa: esta não para sozinha.
 */
export function posa(p, pose, players, blendOutTime = 0.1) {
  if (players && !players.length) return;
  tenta(() => p.playAnimation("animation.froggydude." + pose, { controller: "froggydude_vitima", blendOutTime, stopExpression: "q.life_time<0", ...(players ? { players } : {}) }));
}
/** De volta ao corpo normal (a pose de um quadro só entra no lugar da outra e acaba). */
export const desfaz = (p) => tenta(() => p.playAnimation("animation.froggydude.vitima_solta", { controller: "froggydude_vitima", blendOutTime: 0.1 }));

function trava(p, preso) {
  for (const t of TRAVA) tenta(() => p.inputPermissions.setPermissionCategory(t, !preso));
}
export const presoPor = (p, sapo) => presos.get(p.id)?.sapo === sapo;
/** Está deitada embaixo dele? (erguida pela língua não conta) */
export const presa = (p) => ["SMASH", "PIN_HOLD", "ARM_RIP"].includes(presos.get(p.id)?.sapo.estado);

/** Marca e trava as teclas dela (true = não estava presa). */
export function prende(p, sapo) {
  const novo = !presos.has(p.id);
  presos.set(p.id, { p, sapo });
  if (!novo) return false;
  tenta(() => p.addTag(TAG));
  trava(p, true);
  return true;
}

/** Derruba: deitado de costas, os pés pra ele, a câmera na cara de quem caiu olhando pra ele. */
export function derruba(p, sapo, cena) {
  if (!ehJogador(p)) {
    tenta(() => p.addEffect("slowness", 200, { amplifier: 9, showParticles: false }));
    return;
  }
  tenta(() => p.runCommand("camerashake stop @s")); // a tremida do pouso (ou da língua) somava com a da cena
  if (prende(p, sapo)) {
    tenta(() => p.onScreenDisplay.setHudVisibility(HudVisibility.Hide, SOME));
    tenta(() => p.teleport(p.location, { facingLocation: soma(sapo.e.location, { x: 0, y: 1, z: 0 }) }));
  }
  // quem está no chão não vê o próprio corpo (no Java é 1ª pessoa), esteja em que visão estiver; os outros veem
  const outros = world.getAllPlayers().filter((q) => q.id !== p.id), rasga = cena === "rip";
  // arrancando o braço, a pose já traz a hora em que ele sai do ombro e vai parar na boca (tools/golpe_final.py)
  posa(p, rasga && gore(p).corta ? "vitima_braco_eu" : "vitima_sumida", [p]);
  for (const corta of [true, false]) posa(p, rasga && corta ? "vitima_braco" : "vitima_deitada", outros.filter((q) => !!gore(q).corta === corta));
  camera(p, sapo, cena);
}

/**
 * Quanto a câmera abaixa (graus) `s` ticks depois da pancada. Na mordida é a sacudida de dano do vanilla Java (até 14, some em 10
 * ticks). A marreta do Java soma a ela o tranco do smashKick (5 graus, some em 3,5), mas lá são 4 socos por segundo: no celular do LM
 * dava 3,9 graus por quadro contra 1,75 das mordidas ("tremendo demais", 29/12). Aqui os dois vão menores: mesma tremida das mordidas.
 */
const SOCO = { sacode: 5 / 14, tranco: 2.5, lado: 0.6 };
const sacode = (s) => (s < 10 ? 14 * Math.sin(Math.PI * (1 - s / 10) ** 4) : 0);
const tranco = (s) => (s < 3.5 ? (1 - s / 3.5) ** 2 : 0);

/**
 * A vista de quem está no chão (ClientForgeEvents.onRenderTick + smashKick + FroggydudeEntity.getFacePosition).
 * `s` = ticks desde a última pancada, `lado` = 1 ou -1 (o tranco alterna). Sem `s`: a câmera chegando no lugar.
 */
export function camera(p, sapo, cena, s, lado = 1) {
  if (!ehJogador(p)) return;
  const eu = p.location, ele = sapo.e.location;
  const d = rumo(eu, ele); // dela pra ele
  const alt = 0.4; // o olho de quem está deitado no Java (o corpo dela só os outros veem: vitima_deitada)
  let x = -31, y = giro(d); // a marreta: ele inteiro na tela, de joelhos, olhando 31 graus pra cima
  // arrancando o braço (medido na gravação do Java): a cara dele abaixada no ombro e, arrancado, lá em cima com o braço na boca
  if (cena === "rip") x = -34 - 8 * cl((sapo.t - 22) / 3, 0, 1);
  if (cena === "pin") x = (-Math.atan2(0.94 - alt, Math.max(0.3, Math.hypot(ele.x - eu.x, ele.z - eu.z) - 0.86)) * 180) / Math.PI;
  if (s !== undefined) {
    // a câmera leva 1 tick pra chegar: manda o valor do tick que vem
    if (cena === "smash") (x += SOCO.sacode * sacode(s + 1) + SOCO.tranco * tranco(s + 1)), (y += lado * SOCO.lado * tranco(s + 1));
    else x += sacode(s + 1);
  }
  const easeOptions = s === undefined ? { easeTime: 0.2, easeType: EasingType.OutCubic } : { easeTime: 0.05, easeType: EasingType.Linear };
  tenta(() => p.camera.setCamera("minecraft:free", { location: { x: eu.x, y: eu.y + alt, z: eu.z }, rotation: { x, y }, easeOptions }));
}

export function treme(p, forca, ticks) {
  if (!ehJogador(p)) return;
  tenta(() => p.runCommand(`camerashake add @s ${Math.min(1.6, forca * 0.35).toFixed(2)} ${(ticks / 20).toFixed(2)} rotational`));
}

/** Quem ele estiver segurando, seja quem for (o alvo pode ter mudado no meio: virou criativo, trocou de mundo). */
export function soltaDe(sapo) {
  for (const r of [...presos.values()]) if (r.sapo === sapo) solta(r.p);
}
export function solta(p) {
  if (!p) return;
  if (!ehJogador(p)) {
    tenta(() => p.removeEffect("slowness"));
    return;
  }
  presos.delete(p.id);
  livra(p);
}
function livra(p) {
  trava(p, false);
  tenta(() => p.onScreenDisplay.resetHudElementsVisibility());
  tenta(() => p.removeTag(TAG));
  tenta(() => p.camera.clear());
  desfaz(p);
}

/** Ninguém fica travado por engano: morreu, saiu e voltou, o sapo sumiu, o mundo fechou no meio. */
export function confere() {
  for (const p of world.getAllPlayers()) {
    if (!tenta(() => p.hasTag(TAG), false)) continue;
    const r = presos.get(p.id);
    if (r && vivo(p) && vivo(r.sapo.e) && r.sapo.segura(p) && dist(p.location, r.sapo.e.location) < (r.sapo.estado === "INTRO" ? 30 : 14)) continue;
    presos.delete(p.id);
    livra(p);
  }
}

// ---------------------------------------------------------------- a língua que ergue (TongueCapture)

export class Gancho {
  constructor(sapo, alvo) {
    this.sapo = sapo;
    this.alvo = alvo;
    this.g = tenta(() => sapo.dim.spawnEntity("froggydude:gancho", alvo.location));
    this.ok = !!this.g && !!tenta(() => this.g.getComponent("minecraft:rideable").addRider(alvo), false);
    if (!this.ok) {
      tenta(() => this.g?.remove());
      return;
    }
    if (ehJogador(alvo)) {
      presos.set(alvo.id, { p: alvo, sapo });
      tenta(() => alvo.addTag(TAG));
      trava(alvo, true);
      tenta(() => alvo.onScreenDisplay.setHudVisibility(HudVisibility.Hide, SOME)); // e o botão de "descer do cavalo" junto
      tenta(() => alvo.inputPermissions.setPermissionCategory(Tecla.Camera, true)); // no ar ela olha em volta
      posa(alvo, "vitima_erguida");
    }
  }
  segura() {
    return vivo(this.alvo) && tenta(() => this.g.isValid && this.g.getComponent("minecraft:rideable").getRiders().some((r) => r.id === this.alvo.id), false);
  }
  leva(onde, sapo) {
    tenta(() => this.g.teleport(onde, { rotation: { x: 0, y: giro(rumo(onde, sapo)) } })); // virada pra ele: a volta encaixa
  }
  larga(onde) {
    tenta(() => this.g.getComponent("minecraft:rideable").ejectRiders());
    tenta(() => this.g.remove());
    solta(this.alvo);
    if (onde) tenta(() => this.alvo.tryTeleport(onde, { checkForBlocks: true }));
  }
}
export const ponto = (base, dir, longe, y) => soma({ x: base.x, y, z: base.z }, vezes(dir, longe));
