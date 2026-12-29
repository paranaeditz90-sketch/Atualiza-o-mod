// Depois da salva1: o sapo salvo no meio de um golpe volta andando?
import { world } from "@minecraft/server";
export async function CENA(c) {
  const T = "froggydude:froggydude", acha = () => c.d.getEntities({ type: T })[0];
  let s = acha(); c.p.teleport({ x: -60, y: 121, z: 30 }); c.p.setGameMode("Creative"); // longe e invisível pra ele: só passear
  if (!s) c.say("== 1 o sapo salvo não carregou"); else { const a = s.location; let longe = 0; for (let i = 0; i < 260; i++) { await c.esp(1); if (!s.isValid) break; longe = Math.max(longe, Math.hypot(s.location.x - a.x, s.location.z - a.z)); } c.say(`== 1 salvo no meio do golpe, 13 s à toa: andou ${longe.toFixed(1)} blocos, grupos ok ${s.isValid && !!s.getComponent("minecraft:navigation.walk")} pose ${s.isValid ? s.getProperty("froggydude:anim") : "-"}`); }
}
