// Liga tudo: um FroggyDude por mundo, os eventos e os comandos.
import { world, system, ButtonState, Difficulty, EntitySwingSource, InputButton } from "@minecraft/server";
import { Sapo, chovendo, mirando } from "./sapo.js";
import { registra } from "./comandos.js";
import { confere, desfaz } from "./presa.js";
import * as braco from "./braco.js";
import { REGISTRO, chegou } from "./entrada.js";
import { cobra, naCena, temTotem } from "./golpe_final.js";
import { golpe, morte } from "./sangue.js";
import * as chega from "./golpe.js";
import * as fuga from "./fuga.js";
import * as tela from "./tela.js";
import { aplica, esquece } from "./ajustes.js";
import { aviso } from "./telas.js";
import * as cacada from "./cacada.js";
import * as faro from "./faro.js";
import * as ouvido from "./ouvido.js";
import { ceu, ehJogador, tenta, vida } from "./util.js";

export const TIPO = "froggydude:froggydude";
/** id da entidade -> o cérebro dela */
export const sapos = new Map();

/** Um por mundo (FroggyKeeper.onJoin): o recém-chegado fica e o de antes some; um velho que carrega com o mapa, se não é o do registro, some ele. */
function adota(e, doMapa = false) {
  if (e.typeId !== TIPO || sapos.has(e.id)) return;
  const dono = world.getDynamicProperty(REGISTRO);
  if (doMapa && dono && dono !== e.id) return e.remove();
  chegou(e, !!dono);
  world.setDynamicProperty(REGISTRO, e.id);
  for (const [id, s] of sapos) {
    s.acaba();
    tenta(() => s.e.remove());
    sapos.delete(id);
  }
  sapos.set(e.id, new Sapo(e));
}
system.beforeEvents.startup.subscribe((ev) => registra(ev.customCommandRegistry, sapos));

ouvido.liga(sapos);

/** O que só existe durante uma cena (o gancho da língua, os pedaços): se veio do mapa, o mundo fechou no meio dela. */
const DE_CENA = new Set(["froggydude:gancho", "froggydude:isca", "froggydude:pedaco", "froggydude:corda"]);
world.afterEvents.entitySpawn.subscribe((ev) => {
  const doMapa = ev.cause === "Loaded";
  tenta(() => atirou(ev.entity));
  if (tenta(() => DE_CENA.has(ev.entity.typeId) && doMapa)) tenta(() => ev.entity.remove());
  else tenta(() => adota(ev.entity, doMapa));
});
world.afterEvents.entityLoad.subscribe((ev) => {
  if (DE_CENA.has(tenta(() => ev.entity.typeId))) tenta(() => ev.entity.remove());
  else tenta(() => adota(ev.entity, true));
});

// a cutscene da cabeça: quem está embaixo dele bate (o braço mexeu, ou acertou), agacha (no toque) ou atira
const naCabeca = (p, segurando) => sapos.forEach((s) => s.cabeca?.golpe(p, segurando));
world.afterEvents.playerSwingStart.subscribe((ev) => ev.swingSource !== EntitySwingSource.DropItem && naCabeca(ev.player, ev.swingSource === EntitySwingSource.Mine));
// (clicando rápido o jogo não avisa balanço em cima de balanço, mas avisa o acerto)
world.afterEvents.entityHitEntity.subscribe((ev) => ehJogador(ev.damagingEntity) && naCabeca(ev.damagingEntity, false));
world.afterEvents.playerButtonInput.subscribe((ev) => ev.button === InputButton.Sneak && ev.newButtonState === ButtonState.Pressed && naCabeca(ev.player, false));
function atirou(e) {
  const dono = e.getComponent("minecraft:projectile")?.owner;
  if (!dono) return;
  [...sapos.values()].find((s) => s.cabeca)?.cabeca.tiro(dono);
  ouvido.atirou(dono);
}

world.afterEvents.playerSpawn.subscribe(({ player: p, initialSpawn }) => {
  tenta(() => braco.confere(p));
  if (!initialSpawn) return void desfaz(p); // renasceu: o corpo inteiro de volta, se a pose do golpe final ainda estava nele
  system.runTimeout(() => tenta(() => (aplica(p), aviso(p))), 60);
});
world.afterEvents.playerLeave.subscribe((ev) => (esquece(ev.playerId), braco.saiu(ev.playerId), tela.saiu(ev.playerId), chega.saiu(ev.playerId), fuga.saiu(ev.playerId), faro.esquece(ev.playerId), ouvido.saiu(ev.playerId)));
world.beforeEvents.entityHeal.subscribe((ev) => ehJogador(ev.healedEntity) && braco.limitaCura(ev, (f) => system.run(f)));

// carne que um jogador largou: a isca (a marca fica no item, então fechar o mundo não esquece)
world.afterEvents.entityItemDrop.subscribe((ev) => {
  // (esta lista não aceita for...of: "value is not iterable")
  if (ehJogador(ev.entity) && vida(ev.entity) > 0) ev.items.forEach((i) => fuga.ehCarne(i) && tenta(() => i.addTag(fuga.ISCA)));
});

world.afterEvents.weatherChange.subscribe((ev) => {
  const d = ev.dimension.includes(":") ? ev.dimension : "minecraft:" + ev.dimension;
  ev.newWeather === "Clear" ? chovendo.delete(d) : chovendo.add(d);
});

// quem está mirando: puxando o arco ou o tridente, carregando a besta ou com ela carregada na mão (até atirar)
const DE_LONGE = /:(bow|crossbow|trident)$/;
world.afterEvents.itemStartUse.subscribe((ev) => DE_LONGE.test(ev.itemStack?.typeId ?? "") && mirando.add(ev.source.id));
world.afterEvents.itemStopUse.subscribe((ev) => (!/crossbow$/.test(ev.itemStack?.typeId ?? "") || ev.useDuration > 0) && mirando.delete(ev.source.id));
world.afterEvents.itemUse.subscribe((ev) => /crossbow$/.test(ev.itemStack?.typeId ?? "") && mirando.delete(ev.source.id));
world.afterEvents.playerHotbarSelectedSlotChange.subscribe((ev) => mirando.delete(ev.player.id));

world.beforeEvents.entityHurt.subscribe((ev) => {
  // no golpe final nada mais encosta nela, só o fim da própria cena (FinisherEvents.onAttack)
  const cena = naCena(ev.hurtEntity.id);
  if (cena) {
    if (!cena.devorou) ev.cancel = true;
    return;
  }
  // o golpe dele: a armadura não desconta nada (golpe.js), e o que mataria um jogador vira o golpe final; com um totem na mão, o totem salva
  // (aqui dentro o jogo já mostra a vida com o dano descontado: descontar de novo fazia a cena começar com o dobro da vida)
  for (const s of sapos.values()) {
    if (s.golpe?.id !== ev.hurtEntity.id) continue;
    const antes = vida(ev.hurtEntity) + ev.damage;
    const fica = antes + chega.absorve(ev.hurtEntity) - chega.entra(ev, s.golpe.q);
    chega.vaiDoer(ev.hurtEntity, antes);
    if (fica <= 1e-3 && ehJogador(ev.hurtEntity) && !temTotem(ev.hurtEntity)) {
      s.pedeFinal = ev.hurtEntity;
      ev.cancel = true;
    }
    return;
  }
  const bateu = ev.damageSource.damagingEntity;
  if (bateu && tenta(() => bateu.typeId) === TIPO) {
    // o golpe automático do jogo só serve pra ele correr atrás: quem machuca é o cérebro
    const s = sapos.get(bateu.id);
    if (!s || !s.batendo) ev.cancel = true;
    return;
  }
  if (ehJogador(ev.hurtEntity)) chega.vaiDoer(ev.hurtEntity, vida(ev.hurtEntity) + ev.damage);
  const s = sapos.get(ev.hurtEntity.id);
  if (!s) return;
  const q = s.antesDoDano(ev.damageSource, ev.damage, vida(ev.hurtEntity) + ev.damage);
  if (q <= 0) ev.cancel = true;
  else ev.damage = q;
});
world.afterEvents.entityHurt.subscribe((ev) => {
  const s = sapos.get(tenta(() => ev.hurtEntity.id));
  if (s) tenta(() => s.apanhou(ev.damageSource, ev.damage));
  if (ehJogador(ev.hurtEntity)) chega.anota(ev.hurtEntity.id, ev.damage), chega.doeu(ev.hurtEntity, ev.damage, vida(ev.hurtEntity));
  if (tenta(() => ev.damageSource.damagingEntity?.typeId) !== TIPO) tenta(() => golpe(ev.hurtEntity, ev.damageSource, ev.damage, system.currentTick)); // (o dos golpes dele é dele)
});
world.afterEvents.entityDie.subscribe((ev) => {
  const e = ev.deadEntity;
  if (ehJogador(e)) braco.devolve(e);
  if (tenta(() => ev.damageSource.damagingEntity?.typeId) !== TIPO) tenta(() => morte(e, ev.damageSource));
  const s = sapos.get(e.id);
  if (s) {
    s.acaba(true);
    cacada.esquece(); // morreu de verdade: a caçada acaba com ele
    s.voz.morre(e);
    sapos.delete(e.id);
    return;
  }
  // só faz banquete de quem ELE matou (o alvo que se afogou ou caiu longe só deixa de ser alvo)
  const quem = tenta(() => ev.damageSource.damagingEntity?.id);
  if (ehJogador(e) && [...sapos.values()].some((o) => o.e.id === quem)) cacada.esquece(e.id);
  for (const o of sapos.values()) if (o.alvo?.id === e.id && o.e.id === quem && o.estado !== "FEAST") tenta(() => o.matou(e));
});

/**
 * Longe dos jogadores o jogo congela os mobs (no celular, a uns 64 blocos): ele parava no meio da corrida e nunca mais chegava.
 * Os 3x3 chunks em volta dele ficam rodando enquanto tiver alguém na dimensão dele (FroggyKeeper.keepAwake).
 */
const AREAS = ["froggydude_a", "froggydude_b"];
let area = null;
function mantemAcordado() {
  const m = world.tickingAreaManager, tira = (n) => tenta(() => m.hasTickingArea(n) && m.removeTickingArea(n));
  const s = sapos.values().next().value, l = s && tenta(() => s.e.location), dim = l && s.dim;
  if (!l || !dim.getPlayers().length) {
    if (area !== undefined) AREAS.forEach(tira);
    area = undefined;
    return;
  }
  if (!area) AREAS.forEach(tira); // sobra de quando o mundo fechou
  const x = Math.floor(l.x / 16), z = Math.floor(l.z / 16), velha = area;
  if (velha && velha.dim === dim.id && velha.x === x && velha.z === z) return;
  const nova = (area = { i: velha ? 1 - velha.i : 0, x, z, dim: dim.id });
  tira(AREAS[nova.i]);
  m.createTickingArea(AREAS[nova.i], { dimension: dim, from: { x: (x - 1) * 16, y: 0, z: (z - 1) * 16 }, to: { x: (x + 2) * 16 - 1, y: 0, z: (z + 2) * 16 - 1 } })
    .then(() => velha && tira(AREAS[velha.i]))
    .catch(() => area === nova && (area = null)); // sem espaço ou chunk ainda carregando: tenta de novo daqui a 1 s
}

system.runInterval(() => {
  const agora = system.currentTick;
  for (const [id, s] of sapos) {
    if (!tenta(() => s.e.isValid, false)) {
      s.acaba();
      sapos.delete(id);
      continue;
    }
    if (agora % 40 === 0 && world.getDifficulty() === Difficulty.Peaceful) {
      s.acaba();
      s.e.remove();
      continue;
    }
    try {
      s.tick();
    } catch (err) {
      console.error(`[FroggyDude] ${s.estado} t=${s.t}: ${err}\n${err?.stack ?? ""}`);
      tenta(() => {
        s.acaba();
        s.muda("IDLE");
      });
    }
  }
  try {
    braco.sangraTodos();
  } catch (err) {
    console.error(`[FroggyDude] braco: ${err}\n${err?.stack ?? ""}`);
  }
  tenta(ouvido.escuta);
  tenta(() => fuga.adrenalina(sapos, agora));
  tenta(() => tela.pinta(agora, (p) => chovendo.has(p.dimension.id) && ceu(p.dimension, p.location)));
  if (agora % 10 === 0) {
    confere();
    cobra();
    tenta(() => faro.marca(chovendo));
    if (agora % 20 === 0) tenta(mantemAcordado), tenta(() => cacada.segue(sapos));
  }
}, 1);

// já estava no mundo quando o script ligou
system.run(() => {
  for (const p of world.getAllPlayers()) tenta(() => braco.confere(p));
  for (const d of ["overworld", "nether", "the_end"]) for (const e of tenta(() => world.getDimension(d).getEntities({ type: TIPO }), []) ?? []) adota(e, true);
});
