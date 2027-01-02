// O que ele ouve (mind/Hearing do Java): cada barulho tem um alcance, e agachada tu quase não faz barulho. O Bedrock não avisa passo, queda
// nem mergulho: saem de como a pessoa se mexe.
import { world, system } from "@minecraft/server";
import { dist, ehJogador, plano, sub, tenta, vida } from "./util.js";

/** [alcance em blocos, o que ele acha que ouviu] */
const BARULHO = {
  passo: [9, "passos"], porta: [16, "uma porta"], bau: [14, "um baú"], quebra: [18, "um bloco quebrando"], poe: [12, "um bloco sendo posto"], come: [8, "alguém comendo"],
  tiro: [20, "uma flecha"], agua: [12, "água mexendo"], queda: [10, "uma queda"], dor: [14, "alguém se machucando"], explode: [64, "uma explosão"],
};
const PASSADA = 1 / 0.6, AGACHADA = 0.3, CORRENDO = 1.5;
let sapos = new Map();
const joga = (p) => vida(p) > 0 && ["Survival", "Adventure"].includes(tenta(() => p.getGameMode()));

export function barulho(p, tipo, onde = p.location) {
  if (!sapos.size || !joga(p)) return;
  let [longe, nome] = BARULHO[tipo];
  if (tipo === "queda" && p.isSneaking) longe *= AGACHADA;
  if (tipo === "passo" && p.isSprinting) longe *= CORRENDO;
  for (const s of sapos.values()) {
    if (s.estado === "REVIVE" || s.estado === "CEU") continue;
    if (tenta(() => s.dim.id === p.dimension.id && dist(s.e.location, onde) <= longe)) s.mente.ouve(p, onde, nome);
  }
}

/** id -> { dim, pos, andou, chao, agua, alto } (alto = o ponto mais alto desde que saiu do chão) */
const corpo = new Map();
export const saiu = (id) => corpo.delete(id);
/** Todo tick: passos (um a cada 1,7 bloco, nada agachada), quedas e água. */
export function escuta() {
  if (!sapos.size) return;
  for (const p of world.getAllPlayers()) {
    const pos = { ...p.location }, chao = p.isOnGround, agua = p.isInWater, c = corpo.get(p.id);
    if (c && c.dim === p.dimension.id) {
      const d = plano(sub(pos, c.pos));
      if (d < 4 && !(chao && p.isSneaking) && !p.isFlying) c.andou += d;
      if (c.andou >= PASSADA) {
        c.andou = 0;
        if (agua) barulho(p, "agua");
        else if (chao) barulho(p, "passo");
      }
      if (agua && !c.agua) barulho(p, "agua");
      if (!chao) c.alto = Math.max(c.alto, pos.y);
      else {
        if (!c.chao && !agua && c.alto - pos.y > 0.1) barulho(p, "queda");
        c.alto = pos.y;
      }
      Object.assign(c, { pos, chao, agua });
    } else corpo.set(p.id, { dim: p.dimension.id, pos, chao, agua, andou: 0, alto: pos.y });
  }
}

const PORTA = /(_door|trapdoor|fence_gate)$/, FERRO = /iron_(trap)?door$/, BAU = /(chest|barrel|shulker_box)$/;
export function liga(todos) {
  sapos = todos;
  const w = world.afterEvents, meio = (b) => tenta(() => b.center(), b.location);
  w.playerInteractWithBlock.subscribe((ev) => {
    const id = ev.block.typeId;
    if (ev.isFirstEvent === false) return;
    if (PORTA.test(id) && !FERRO.test(id)) barulho(ev.player, "porta", meio(ev.block));
    else if (BAU.test(id)) barulho(ev.player, "bau", meio(ev.block));
  });
  w.playerBreakBlock.subscribe((ev) => barulho(ev.player, "quebra", meio(ev.block)));
  w.playerPlaceBlock.subscribe((ev) => barulho(ev.player, "poe", meio(ev.block)));
  w.itemCompleteUse.subscribe((ev) => barulho(ev.source, "come"));
  w.entityHurt.subscribe((ev) => ehJogador(ev.hurtEntity) && barulho(ev.hurtEntity, "dor"));
  w.explosion.subscribe((ev) => {
    const l = tenta(() => ({ ...ev.source.location }));
    if (l) for (const p of world.getAllPlayers()) if (p.dimension.id === ev.dimension.id && dist(p.location, l) <= 1.5) return barulho(p, "explode", l);
  });
}
/** Uma flecha, tridente ou bola de neve saiu da mão dela (main.js, quando o projétil nasce). */
export const atirou = (dono) => ehJogador(dono) && system.run(() => tenta(() => barulho(dono, "tiro")));
