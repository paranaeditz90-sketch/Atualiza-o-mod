// Quem ele pegou: deitado no chão embaixo dele (PinTracker) ou erguido pela língua (TongueHold).
import { world, InputPermissionCategory as Tecla } from "@minecraft/server";
import { dist, ehJogador, giro, rumo, soma, tenta, vezes, vivo } from "./util.js";

const TAG = "froggydude_preso";
const TRAVA = [Tecla.Movement, Tecla.Camera, Tecla.Jump, Tecla.Sneak, Tecla.Dismount];
/** id do jogador -> { p, sapo } */
const presos = new Map();

function trava(p, preso) {
  for (const t of TRAVA) tenta(() => p.inputPermissions.setPermissionCategory(t, !preso));
}
export const presoPor = (p, sapo) => presos.get(p.id)?.sapo === sapo;

/** Derruba: deitado de costas, os pés pra ele, a câmera na cara de quem caiu olhando pra ele. */
export function derruba(p, sapo, cena) {
  if (!ehJogador(p)) {
    tenta(() => p.addEffect("slowness", 200, { amplifier: 9, showParticles: false }));
    return;
  }
  const novo = !presos.has(p.id);
  presos.set(p.id, { p, sapo });
  if (novo) {
    tenta(() => p.addTag(TAG));
    trava(p, true);
    tenta(() => p.teleport(p.location, { facingLocation: soma(sapo.e.location, { x: 0, y: 1, z: 0 }) }));
  }
  tenta(() => p.playAnimation("animation.froggydude.vitima_deitada", { controller: "froggydude_vitima", blendOutTime: 0.1, stopExpression: "q.anim_time>14" }));
  camera(p, sapo, cena);
}

/** A vista de quem está no chão (ClientForgeEvents.onRenderTick + FroggydudeEntity.getFacePosition). */
export function camera(p, sapo, cena) {
  const eu = p.location, ele = sapo.e.location;
  const d = rumo(eu, ele); // dela pra ele
  const olho = { x: eu.x, y: eu.y + 0.62, z: eu.z };
  const facil = { easeOptions: { easeTime: 0.2, easeType: "OutCubic" } };
  if (cena === "smash") {
    // a marreta: ele inteiro na tela, de joelhos, olhando 31 graus pra cima
    tenta(() => p.camera.setCamera("minecraft:free", { location: olho, rotation: { x: -31, y: giro(d) }, ...facil }));
    return;
  }
  const frente = cena === "pin" ? 0.86 : 0, alto = cena === "pin" ? 0.94 : 1.65;
  const cara = { x: ele.x - d.x * frente, y: ele.y + alto, z: ele.z - d.z * frente };
  tenta(() => p.camera.setCamera("minecraft:free", { location: olho, facingLocation: cara, ...facil }));
}

export function treme(p, forca, ticks) {
  if (!ehJogador(p)) return;
  tenta(() => p.runCommand(`camerashake add @s ${Math.min(1.6, forca * 0.35).toFixed(2)} ${(ticks / 20).toFixed(2)} rotational`));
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
  tenta(() => p.removeTag(TAG));
  tenta(() => p.camera.clear());
  tenta(() => p.playAnimation("animation.froggydude.vitima_solta", { controller: "froggydude_vitima", blendOutTime: 0.1 }));
}

/** Ninguém fica travado por engano: morreu, saiu e voltou, o sapo sumiu, o mundo fechou no meio. */
export function confere() {
  for (const p of world.getAllPlayers()) {
    if (!tenta(() => p.hasTag(TAG), false)) continue;
    const r = presos.get(p.id);
    if (r && vivo(p) && vivo(r.sapo.e) && dist(p.location, r.sapo.e.location) < 14) continue;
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
      tenta(() => alvo.inputPermissions.setPermissionCategory(Tecla.Camera, true)); // no ar ela olha em volta
      tenta(() => alvo.playAnimation("animation.froggydude.vitima_erguida", { controller: "froggydude_vitima", blendOutTime: 0.1, stopExpression: "q.anim_time>6" }));
    }
  }
  segura() {
    return vivo(this.alvo) && tenta(() => this.g.isValid && this.g.getComponent("minecraft:rideable").getRiders().some((r) => r.id === this.alvo.id), false);
  }
  leva(onde) {
    tenta(() => this.g.teleport(onde));
  }
  larga(onde) {
    tenta(() => this.g.getComponent("minecraft:rideable").ejectRiders());
    tenta(() => this.g.remove());
    solta(this.alvo);
    if (onde) tenta(() => this.alvo.tryTeleport(onde, { checkForBlocks: true }));
  }
}
export const ponto = (base, dir, longe, y) => soma({ x: base.x, y, z: base.z }, vezes(dir, longe));
