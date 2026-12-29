// O sistema de fuga (v0.7.67 do Java): a adrenalina (player/Adrenaline) e a isca de carne (ai/FroggyBaitGoal).
import { world, GameMode, MolangVariableMap } from "@minecraft/server";
import { CARNES } from "./gerado.js";
import { toca } from "./som.js";
import { pulsa } from "./tela.js";
import { dist, entre, plano, rumo, soma, tenta, ve, vida } from "./util.js";

// ---------------------------------------------------------------- a adrenalina

/** Com 3 corações ou menos e ele a até 10 blocos, caçando: 4 s de velocidade forte, 3 s de cansaço, e só de novo em 90 s. */
const POUCA = 6, PERTO = 10, DURA = 80, CANSA = 60, DESCANSO = 1800, BATIDA = 8;
/** id do jogador -> { em, ate } */
const disparou = new Map();
export const saiu = (id) => disparou.delete(id);

export function dispara(p, agora) {
  disparou.set(p.id, { em: agora, ate: agora + DURA });
  tenta(() => p.addEffect("speed", DURA, { amplifier: 2, showParticles: false }));
  pulsa(p, agora, DURA, BATIDA);
}
/** Todo tick; `sapos` = os cérebros. */
export function adrenalina(sapos, agora) {
  for (const p of disparou.size || agora % 5 === 0 ? world.getAllPlayers() : []) {
    const r = disparou.get(p.id);
    if (r?.ate && agora < r.ate) {
      if ((agora - r.em) % BATIDA === 0 && vida(p) > 0) tenta(() => p.playSound("mob.warden.heartbeat", { volume: 1 })); // o coração, a 150 por minuto
      continue;
    }
    if (agora % 5) continue;
    const v = vida(p);
    if (r?.ate) {
      r.ate = 0; // acabou o fôlego: cansa um pouco
      if (v > 0) tenta(() => p.addEffect("slowness", CANSA, { amplifier: 0, showParticles: false }));
      continue;
    }
    if (v <= 0 || v > POUCA || (r && agora - r.em < DESCANSO)) continue;
    const m = tenta(() => p.getGameMode());
    if (m !== GameMode.Survival && m !== GameMode.Adventure) continue;
    for (const s of sapos.values()) if (s.alvo?.id === p.id && s.dim.id === p.dimension.id && dist(s.e.location, p.location) <= PERTO) return dispara(p, agora);
  }
}

// ---------------------------------------------------------------- a isca

/** Carne que um jogador largou no chão (main.js marca quando ele larga; a que cai de quem morreu não conta). */
export const ISCA = "froggydude_isca";
const ALCANCE = 14, CHEGA = 1.9, DEMORA = 160, DE_NOVO = 600, NAO_CHEGOU = 100;
/** Os ticks da mordida (FroggyStealGoal): 2, 8, 14 e 20; engole no 21; o resto ele mastiga de pé. */
const MORDE = [2, 8, 14, 20], ENGOLE = 21, GOLE = 32;
/** 1,4 x o passo dele no Java (0,28), na conta do Sapo.corre. */
const PASSO = 2.15 * (0.28 * 1.4) ** 2;

export const ehCarne = (item) => tenta(() => item.getComponent("minecraft:item").itemStack.hasTag("minecraft:is_meat"), false);
/** A carne mais perto que ele está vendo. */
export function achaIsca(sapo) {
  const eu = sapo.e.location, olho = sapo.e.getHeadLocation();
  return (tenta(() => sapo.dim.getEntities({ type: "minecraft:item", tags: [ISCA], location: eu, maxDistance: ALCANCE }), []) ?? [])
    .map((i) => [i, dist(i.location, eu)]).sort((a, b) => a[1] - b[1]).find(([i]) => ve(sapo.dim, olho, soma(i.location, { x: 0, y: 0.2, z: 0 })))?.[0];
}

/** Largou a caça: vai até a carne, come a pilha toda (3 a 5 segundos) e só depois volta pra quem estava caçando. */
export class Isca {
  constructor(sapo, item) {
    this.sapo = sapo;
    this.item = item;
    this.anda = 0;
    this.come = -1;
  }
  /** Um tick. Devolve quantos ticks até a próxima isca quando acabou; senão, nada. */
  tick() {
    return this.come < 0 ? this.vai() : this.mastiga();
  }
  vai() {
    const { sapo, item } = this, onde = tenta(() => ({ ...item.location }));
    if (!onde || !tenta(() => item.isValid, false)) return NAO_CHEGOU;
    if (++this.anda > DEMORA) {
      tenta(() => item.removeTag(ISCA)); // não tem como chegar: desiste desta (no Java ele voltava a tentar pra sempre)
      return NAO_CHEGOU;
    }
    const eu = sapo.e.location, r = rumo(eu, onde), d = dist(eu, onde);
    if (d <= CHEGA) return void this.abocanha();
    // o caminho com volta é do jogo, atrás do guia; com o caminho limpo ele vai reto
    if (!tenta(() => this.guia.isValid, false)) {
      this.guia = tenta(() => sapo.dim.spawnEntity("froggydude:isca", onde));
      tenta(() => this.guia.addTag(sapo.marcaDeAlvo));
    } else if (this.anda % 5 === 0) tenta(() => this.guia.teleport(onde));
    sapo.corre(PASSO);
    sapo.reta(r, Math.min(8, d), PASSO);
    sapo.pose(plano(sapo.e.getVelocity()) > 0.02 || this.anda < 8 ? (sapo.raiva > 0 ? "run_frenzy" : "run") : "crouch_idle");
  }
  abocanha() {
    const { sapo, item } = this, pilha = item.getComponent("minecraft:item").itemStack, n = CARNES.indexOf(pilha.typeId);
    this.total = 20 * (2 + Math.min(pilha.amount, 3));
    pilha.amount = 1;
    this.pedaco = pilha;
    this.come = 0;
    item.remove(); // come a pilha toda
    this.larga();
    sapo.modo("cena");
    sapo.para();
    sapo.pose("weapon_eat");
    sapo.carne(Math.max(0, n) + 1); // carne de outro pacote: aparece como bife
    sapo.abre(GOLE);
  }
  mastiga() {
    const { sapo } = this, t = ++this.come;
    if (MORDE.includes(t) && this.pedaco) {
      const y = (sapo.e.getRotation().y * Math.PI) / 180, m = new MolangVariableMap();
      m.setFloat("variable.n", t === MORDE[0] ? 12 : 6);
      tenta(() => sapo.dim.spawnParticle("froggydude:farelo", soma(sapo.e.location, { x: -Math.sin(y) * 0.45, y: 1.66, z: Math.cos(y) * 0.45 }), m));
      toca(sapo.dim, sapo.boca(), "froggydude.mastiga", { volume: t === MORDE[0] ? 1.3 : 1, pitch: entre(0.6, 0.8) });
    }
    if (t === ENGOLE) {
      if (this.pedaco) toca(sapo.dim, sapo.boca(), "froggydude.arroto", { pitch: 0.6 });
      this.pedaco = undefined;
      sapo.carne(0);
    }
    if (t === GOLE) sapo.pose("feed");
    if (t >= GOLE && t % 7 === 0) toca(sapo.dim, sapo.boca(), "froggydude.chew", { pitch: entre(0.85, 1.15) });
    if (t >= this.total) return DE_NOVO;
  }
  /** Bateram nele mastigando: cospe o pedaço na frente dele (este não vira isca de novo). */
  cospe() {
    if (this.come < 0 || !this.pedaco) return;
    const { sapo } = this, y = (sapo.e.getRotation().y * Math.PI) / 180;
    tenta(() => sapo.dim.spawnItem(this.pedaco, soma(sapo.e.location, { x: -Math.sin(y) * 0.8, y: 1.4, z: Math.cos(y) * 0.8 })));
    this.pedaco = undefined;
    sapo.carne(0);
    toca(sapo.dim, sapo.boca(), "froggydude.pancada", { pitch: 0.6 });
  }
  larga() {
    tenta(() => this.guia?.remove());
    this.guia = undefined;
  }
}
