// As chamadas de jogador que a cena usa, SEM o "tenta" (que engole erro): se o jogo recusar uma, aparece aqui.
import { EasingType, HudElement, HudVisibility, InputPermissionCategory as Tecla } from "@minecraft/server";
import { ActionFormData } from "@minecraft/server-ui";
export async function CENA(c) {
  const p = c.p, l = p.location, prova = (n, f) => { try { f(); c.say("== ok " + n); } catch (e) { c.say("== RECUSOU " + n + ": " + e); } };
  const cam = (x, y, easeOptions) => p.camera.setCamera("minecraft:free", { location: { x: l.x, y: l.y + 0.42, z: l.z }, rotation: { x, y }, easeOptions });
  prova("camera chegando", () => cam(-31, 90, { easeTime: 0.2, easeType: EasingType.OutCubic }));
  prova("camera no tranco", () => cam(-15.3, 91, { easeTime: 0.05, easeType: EasingType.Linear }));
  c.say("== nomes do jogo: " + EasingType.OutCubic + " " + EasingType.Linear);
  prova("CONTROLE, tem que recusar: camera que nao existe", () => p.camera.setCamera("minecraft:naoexiste", {}));
  prova("CONTROLE, tem que recusar: lugar sem numero", () => p.camera.setCamera("minecraft:free", { location: { x: "a" } }));
  prova("some o HUD", () => p.onScreenDisplay.setHudVisibility(HudVisibility.Hide, [HudElement.TouchControls, HudElement.PaperDoll, HudElement.ToolTips]));
  prova("some o HUD inteiro", () => p.onScreenDisplay.setHudVisibility(HudVisibility.Hide));
  prova("o título do sangue na tela", () => (p.onScreenDisplay.setTitle("§r§o§r§v§3§a§1", { fadeInDuration: 0, stayDuration: 60, fadeOutDuration: 0 }), p.onScreenDisplay.setTitle("§r§o§r", { fadeInDuration: 0, stayDuration: 1, fadeOutDuration: 0 })));
  prova("corte seco de câmera", () => p.camera.setCamera("minecraft:free", { location: { x: 1, y: 122, z: 1 }, rotation: { x: -64, y: 12 } }));
  prova("volta o HUD", () => p.onScreenDisplay.resetHudElementsVisibility());
  for (const t of ["Movement", "Camera", "Jump", "Sneak", "Dismount"]) prova("trava " + t, () => (p.inputPermissions.setPermissionCategory(Tecla[t], false), p.inputPermissions.setPermissionCategory(Tecla[t], true)));
  const pose = (n) => () => p.playAnimation("animation.froggydude." + n, { controller: "froggydude_vitima", blendOutTime: 0.1, stopExpression: "q.life_time<0", players: [p] });
  for (const n of ["vitima_sumida", "vitima_deitada", "vitima_erguida", "vitima_final", "vitima_inteira"]) prova(n, pose(n));
  prova("treme", () => { const r = p.runCommand("camerashake add @s 0.38 0.20 rotational"); if (!r.successCount) throw "0 jogadores"; });
  prova("para de tremer", () => { const r = p.runCommand("camerashake stop @s"); if (!r.successCount) throw "0 jogadores"; });
  prova("camera solta", () => p.camera.clear());
  prova("tela com desenho, 2 linhas e texto no fim", () => new ActionFormData().title({ translate: "a" }).body({ rawtext: [{ translate: "a" }, { text: "\n§eb" }] }).button({ rawtext: [{ text: "§l" }, { translate: "a" }, { text: "§r\n" }] }, "textures/ui/froggydude/gore_off").label({ rawtext: [{ translate: "a" }] }));
  prova("/summon froggydude:froggydude", () => c.d.runCommand(`summon froggydude:froggydude ${l.x + 9} ${l.y} ${l.z}`));
  p.kill();
  prova("tira a pose de quem morreu", () => p.playAnimation("animation.froggydude.vitima_solta", { controller: "froggydude_vitima", blendOutTime: 0.1 }));
}
