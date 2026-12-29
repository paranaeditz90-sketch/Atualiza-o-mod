// Quem ele pegou: deitado no chão embaixo dele (PinTracker) ou erguido pela língua (TongueHold).
import { world, EasingType, HudElement, HudVisibility, InputPermissionCategory as Tecla } from "@minecraft/server";
import { dist, ehJogador, giro, rumo, soma, tenta, vezes, vivo } from "./util.js";

const TAG = "froggydude_preso";
const TRAVA = [Tecla.Movement, Tecla.Camera, Tecla.Jump, Tecla.Sneak, Tecla.Dismount];
/** Na cena some só o que o Java não tem (botões de toque, bonequinho, dicas); vida, itens e mira ficam, como lá. */
const SOME = [HudElement.TouchControls, HudElement.PaperDoll, HudElement.ToolTips];
/** id do jogador -> { p, sapo } */
const presos = new Map();

function trava(p, preso) {
  for (const t of TRAVA) tenta(() => p.inputPermissions.setPermissionCategory(t, !preso));
}
export const presoPor = (p, sapo) => presos.get(p.id)?.sapo === sapo;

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
  if (prende(p, sapo)) {
    tenta(() => p.onScreenDisplay.setHudVisibility(HudVisibility.Hide, SOME));
    tenta(() => p.teleport(p.location, { facingLocation: soma(sapo.e.location, { x: 0, y: 1, z: 0 }) }));
  }
  tenta(() => p.playAnimation("animation.froggydude.vitima_deitada", { controller: "froggydude_vitima", blendOutTime: 0.1, stopExpression: "q.anim_time>14" }));
  camera(p, sapo, cena);
}

/**
 * Quanto a câmera abaixa (graus) `s` ticks depois da pancada: a sacudida de dano do vanilla Java (até 14, some em 10
 * ticks) e, na marreta, o tranco do smashKick (5 graus, some em 3,5). Medido na gravação do Java: 31 -> ~15 -> 31.
 */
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
  if (cena === "pin") x = (-Math.atan2(0.94 - alt, Math.max(0.3, Math.hypot(ele.x - eu.x, ele.z - eu.z) - 0.86)) * 180) / Math.PI;
  if (s !== undefined) {
    // a câmera leva 1 tick pra chegar: manda o valor do tick que vem
    x += sacode(s + 1);
    if (cena === "smash") (x += 5 * tranco(s + 1)), (y += lado * tranco(s + 1));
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
  tenta(() => p.playAnimation("animation.froggydude.vitima_solta", { controller: "froggydude_vitima", blendOutTime: 0.1 }));
}

/** Ninguém fica travado por engano: morreu, saiu e voltou, o sapo sumiu, o mundo fechou no meio. */
export function confere() {
  for (const p of world.getAllPlayers()) {
    if (!tenta(() => p.hasTag(TAG), false)) continue;
    const r = presos.get(p.id);
    if (r && vivo(p) && vivo(r.sapo.e) && r.sapo.segura(p) && dist(p.location, r.sapo.e.location) < 14) continue;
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
      tenta(() => alvo.playAnimation("animation.froggydude.vitima_erguida", { controller: "froggydude_vitima", blendOutTime: 0.1, stopExpression: "q.anim_time>6" }));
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
