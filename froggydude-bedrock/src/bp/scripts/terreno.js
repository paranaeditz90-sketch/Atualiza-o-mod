// Água, barco e porta: o que fica entre ele e quem ele caça (FroggyCombatGoal.swimChase e boatAction, FroggyDoorGoal,
// FroggydudeEntity.breakVehicle do Java).
import { world } from "@minecraft/server";
import { ia } from "./ajustes.js";
import { altura, chance, cl, dist, ehJogador, inteiro, livre, plano, rumo, soma, sub, tam, tenta, ve, vezes } from "./util.js";

const VEICULO = /boat|raft|minecart/, BARCO = /boat|raft/;
const em = (e) => tenta(() => e.getComponent("minecraft:riding")?.entityRidingOn);
const som = (dim, onde, nome, volume = 1, pitch = 1) => tenta(() => dim.playSound(nome, onde, { volume, pitch }));

function quebra(sapo, v) {
  som(sapo.dim, v.location, "mob.zombie.woodbreak", 1, 1.1);
  tenta(() => v.kill());
  if (tenta(() => v.isValid)) tenta(() => v.remove());
}
/** O jogo põe mob sozinho no barco ou carrinho que encosta nele, e lá dentro ele não anda mais: arrebenta e segue. */
export function arrebenta(sapo) {
  const v = em(sapo.e);
  if (!v || !VEICULO.test(v.typeId)) return;
  tenta(() => v.getComponent("minecraft:rideable").ejectRider(sapo.e));
  quebra(sapo, v);
}

/**
 * Bloco que ele quebra: dureza de 0 a 3, sem nada guardado dentro e sem ser água (SkyRage.crash). O Bedrock não diz a dureza: esta é a lista
 * dos que passam de 3.
 */
const DURO = /(bedrock|obsidian|barrier|command_block|structure_|jigsaw|portal|deepslate|_block$|ancient_debris|anvil|enchanting_table|respawn_anchor|iron_(bars|door|trapdoor)|copper(?!_ore)|:bell$|cauldron|hopper|furnace|smoker|spawner|vault|lodestone|grindstone|stonecutter|(:|soul_)lantern$|chain$|dragon_egg|heavy_core|:allow$|:deny$|:web$)/;
const MACIO = /(^|:)(hay_block|slime|snow|clay|magma|honey_block|honeycomb_block|mud|grass_block|moss_block|dripstone_block|.*_mushroom_block|melon_block|.*wart_block|bone_block|quartz_block|lapis_block|raw_.*|amethyst_block|.*coral.*_block|dried_kelp_block|resin_block|sponge|packed_mud)$/;
const GUARDA = /(chest|barrel|shulker_box|_sign|sign$|_bed$|^minecraft:bed$|beacon|banner|skull|head$|campfire|lectern|jukebox|dispenser|dropper|crafter|beehive|bee_nest|brewing|conduit|decorated_pot|sculk_(sensor|shrieker|catalyst)|calibrated|suspicious|flower_pot|frame|bookshelf$)/;
export const fragil = (b) => !!b && !b.isAir && !b.isLiquid && !GUARDA.test(b.typeId) && (MACIO.test(b.typeId) || !DURO.test(b.typeId));

// ---------------------------------------------------------------- nadar

const agua = (dim, p, y) => /water/.test(tenta(() => dim.getBlock({ x: Math.floor(p.x), y: Math.floor(p.y + y), z: Math.floor(p.z) })?.typeId) ?? "");

/** Dentro d'água ele nada em 3D direto pra ela: um pouco mais rápido que ela, acelerando com a distância e com o tempo. */
export function nada(sapo, a, d) {
  const l = sapo.e.location, dim = sapo.dim, n = (sapo.nado ??= { t: 0, v: { x: 0, y: 0, z: 0 }, plano: -1, tb: 0, descanso: 0 });
  const v = BARCO.test(em(a)?.typeId ?? "") ? em(a) : null;
  if (n.plano === 2 && n.tb > 0 && v) return barco(sapo, a, v, n); // no meio do salto pro barco, já fora d'água
  if (!sapo.e.isInWater || !agua(dim, l, 0.4)) {
    sapo.nado = undefined;
    return false;
  }
  n.t++;
  if (n.descanso > 0) n.descanso--;
  if (v && barco(sapo, a, v, n)) return true;
  if (!v && d <= 2.4 && sapo.idade >= sapo.ataqueEm && sapo.idade >= (sapo.pronto.BITE ?? 0)) {
    sapo.comeca("BITE", a);
    return true;
  }
  const mira = v ? soma(v.location, { x: 0, y: 0.3, z: 0 }) : soma(a.location, { x: 0, y: altura(a) * 0.4, z: 0 });
  const pra = sub(mira, soma(l, { x: 0, y: 0.78, z: 0 })), longe = Math.max(1e-3, tam(pra));
  const dela = Math.min(0.6, tam(sapo.velAlvo));
  const rapidez = Math.min(0.5, Math.max(0.16, dela * 1.12) * (1 + cl((d - 5) / 15, 0, 1) * 0.8) * (1 + Math.min(n.t / 200, 1) * 0.25));
  const quer = vezes(pra, rapidez / longe);
  // não andou o que mandei: bateu na beirada, sobe pra sair da água
  if (n.antes && plano(n.v) > 0.04 && plano(sub(l, n.antes)) < plano(n.v) * 0.3) quer.y += 0.25;
  n.antes = { ...l };
  n.v = soma(vezes(n.v, 0.644), vezes(quer, 0.3)); // a mistura de lá: 0,7 da de antes (já com o arrasto de 0,92) + 0,3 da nova
  sapo.vira(rumo(l, a.location));
  sapo.joga(n.v);
  sapo.pose(!sapo.e.isOnGround && agua(dim, l, 0.6) ? "swim" : "run");
  return true;
}
/** Ela de barco: chega perto e sorteia a língua (tira do barco e puxa), quebrar o barco, ou pular em cima e afundar. */
function barco(sapo, a, v, n) {
  if (n.plano < 0) {
    if (dist(sapo.e.location, v.location) > 3 || n.descanso > 0) return false;
    n.plano = inteiro(3);
    n.tb = 0;
  }
  n.tb++;
  const desce = () => tenta(() => v.getComponent("minecraft:rideable").ejectRider(a)), acabou = (t) => ((n.plano = -1), (n.tb = 0), (n.descanso = t));
  if (n.plano === 0) {
    desce();
    acabou(60);
    sapo.comeca("TONGUE_GRAB", a);
    return true;
  }
  if (n.plano === 1) {
    desce();
    quebra(sapo, v);
    acabou(40);
    return true;
  }
  const pra = sub(v.location, sapo.e.location);
  if (n.tb <= 3 && sapo.e.isInWater) {
    sapo.joga({ x: pra.x * 0.22, y: 0.55, z: pra.z * 0.22 });
    return true;
  }
  if (n.tb >= 14 || (n.tb > 4 && tam(pra) < 1.6)) {
    som(sapo.dim, v.location, "random.splash", 1.4, 0.8);
    desce();
    tenta(() => v.remove());
    if (ehJogador(a)) tenta(() => a.applyKnockback({ x: 0, z: 0 }, -0.8));
    acabou(60);
    sapo.bate(a, sapo.dano(3), true);
  }
  return true;
}

// ---------------------------------------------------------------- porta, portão de cerca e alçapão

const PORTA = /(_door|trapdoor|fence_gate)$/, FERRO = /iron_(trap)?door$/;
const ler = (b, s) => tenta(() => b.permutation.getState(s));
const bloco = (dim, p) => tenta(() => dim.getBlock({ x: Math.floor(p.x), y: Math.floor(p.y), z: Math.floor(p.z) }));
/** O bloco que manda (o de baixo, na porta), se for porta. */
const porta = (b) => (!b || !PORTA.test(b.typeId) ? null : ler(b, "upper_block_bit") ? tenta(() => b.below()) ?? b : b);
const fechada = (b) => !!b && !ler(b, "open_bit");
const podeQuebrar = () => ia().arromba && tenta(() => world.gameRules.mobGriefing, true);

function arromba(dim, b) {
  som(dim, b.center(), "mob.zombie.woodbreak", 1, 0.95);
  const cima = tenta(() => b.above());
  if (cima && cima.typeId === b.typeId && ler(cima, "upper_block_bit")) tenta(() => cima.setType("minecraft:air"));
  tenta(() => b.setType("minecraft:air"));
}
function abre(sapo, b) {
  if (FERRO.test(b.typeId)) {
    if (podeQuebrar()) sapo.ferro = { b, t: 0 }; // três pancadas e voa
    return;
  }
  // caçando ele arromba 4 em cada 10; com raiva, quase sempre
  if (podeQuebrar() && chance(sapo.raiva > 0 ? 0.85 : 0.4)) return arromba(sapo.dim, b);
  tenta(() => b.setPermutation(b.permutation.withState("open_bit", true)));
  som(sapo.dim, b.center(), "random.door_open");
}

/** Todo tick da caçada: abre ou arromba o que estiver na frente. Devolve true enquanto soca a porta de ferro. */
export function portas(sapo, a) {
  const { dim } = sapo, l = sapo.e.location, f = sapo.ferro;
  if (f) {
    if (!tenta(() => PORTA.test(f.b.typeId), false) || !fechada(f.b) || dist(f.b.center(), l) > 3) sapo.ferro = null;
    else {
      sapo.vira(rumo(l, f.b.center()));
      if (f.t % 6 === 0) {
        if (f.t < 18) som(dim, f.b.center(), "random.anvil_land", 0.5, 1.5);
        else {
          arromba(dim, f.b);
          sapo.ferro = null;
        }
      }
      f.t++;
      return true;
    }
  }
  // a armadilha de portas soltas: parado meio segundo com uma porta (aberta ou fechada) encostada no corpo
  if (!sapo.paradoEm || plano(sub(l, sapo.paradoEm)) > 0.2) (sapo.paradoEm = { ...l }), (sapo.paradoT = 0);
  else if (++sapo.paradoT >= 10) {
    for (const y of [0.1, 1.1]) for (const x of [-0.6, 0, 0.6]) for (const z of [-0.6, 0, 0.6]) {
      const b = porta(bloco(dim, soma(l, { x, y, z })));
      if (!b) continue;
      sapo.paradoEm = null;
      if (podeQuebrar()) arromba(dim, b);
      else sapo.joga({ ...vezes(rumo(b.center(), l), 0.45), y: 0.42 });
      return false;
    }
  }
  const vel = sapo.e.getVelocity(), dir = plano(vel) > 0.02 ? vezes({ x: vel.x, y: 0, z: vel.z }, 1 / plano(vel)) : rumo(l, a.location);
  for (const y of [0.4, 1.4]) for (let s = 0.45; s <= 1.9; s += 0.3) {
    const b = bloco(dim, soma(l, { x: dir.x * s, y, z: dir.z * s })), p = porta(b);
    if (p && fechada(p)) return abre(sapo, p), false;
    if (!p && b && !livre(dim, b.location)) break; // parede de verdade antes da porta
  }
  // ela logo atrás da porta: perto assim ele para de andar, então a porta entre os dois conta
  if (dist(l, a.location) < 6) for (const y of [0.4, 1.4]) {
    const de = soma(l, { x: 0, y, z: 0 }), pra = sub(soma(a.location, { x: 0, y, z: 0 }), de), n = tam(pra);
    const r = n > 0.5 && tenta(() => dim.getBlockFromRay(de, vezes(pra, 1 / n), { maxDistance: Math.min(3, n), includePassableBlocks: false })), p = r && porta(r.block);
    if (p && fechada(p)) return abre(sapo, p), false;
  }
  // ela num buraco tampado por um alçapão, com ele em cima
  if (a.location.y < l.y - 1 && plano(sub(a.location, l)) < 2.5) for (const y of [-0.2, 0.8]) {
    const p = porta(bloco(dim, soma(l, { x: 0, y, z: 0 })));
    if (p && /trapdoor$/.test(p.typeId) && fechada(p)) return abre(sapo, p), false;
  }
  return false;
}
