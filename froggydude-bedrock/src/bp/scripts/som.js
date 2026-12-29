// Os sons: os da voz têm os mesmos nomes do Java; os que lá eram do Minecraft tocam pelo nome do Bedrock.
import { world } from "@minecraft/server";
import { SONS, FALAS, MISTO } from "./gerado.js";
import { dist, entre, sorteia, tenta } from "./util.js";

const DO_JOGO = {
  "froggydude.bite": [["mob.ravager.bite", 0.95, 32]],
  "froggydude.chew": [["random.eat", 0.75, 24]],
  "froggydude.crack": [["dig.bone_block", 0.7, 32], ["mob.skeleton.hurt", 0.5, 32]],
  "froggydude.contort_crack": [["dig.bone_block", 0.7, 32]],
  "froggydude.rip": [["mob.zombie.woodbreak", 1.4, 32], ["game.player.attack.strong", 0.6, 32]],
  "froggydude.sky_land": [["random.explode", 0.6, 48], ["random.anvil_land", 0.5, 48]],
  "froggydude.feast_squish": [["mob.slime.small", 0.6, 24]],
  "froggydude.tombo": [["damage.fallbig", 0.75, 32]],
  "froggydude.baque": [["damage.fallsmall", 0.8, 24], ["hit.cloth", 0.7, 24]],
  "froggydude.pancada": [["game.player.attack.strong", 1, 24]],
  "froggydude.anula": [["random.anvil_land", 0.6, 24]],
  "froggydude.escudo": [["item.shield.block", 0.6, 24]],
  "froggydude.escudo_voa": [["random.break", 0.6, 24]],
  "froggydude.escudo_quebra": [["random.break", 0.8, 24]],
  "froggydude.mastiga": [["random.eat", 1, 24]],
  "froggydude.arroto": [["random.burp", 1, 24]],
  // sem a voz no pacote: o que o mod usa no lugar
  "froggydude.ribbit": [["mob.frog.ambient", 0.6, 40]],
  "froggydude.hurt": [["mob.frog.hurt", 0.55, 24]],
  "froggydude.death": [["mob.frog.death", 0.5, 32]],
  "froggydude.tongue": [["mob.frog.tongue", 0.9, 24]],
  "froggydude.leap": [["mob.frog.jump_to_block", 0.7, 24]],
  "froggydude.smash": [["random.anvil_land", 0.5, 24]],
  "froggydude.smash_chant": [["mob.ravager.roar", 1.4, 24]],
  "froggydude.contort": [["mob.warden.agitated", 0.8, 48]],
  "froggydude.scream": [["mob.warden.roar", 1.3, 64]],
  "froggydude.sky_drop": [["mob.ravager.roar", 1.2, 48]],
};

/** Toca pra cada jogador que ouve daquele lugar (o alcance é o do som no Java). */
export function toca(dim, onde, nome, { volume = 1, pitch = 1 } = {}) {
  if (MISTO[nome] && Math.random() < MISTO[nome]) nome += ".voz";
  let id = nome, longe = SONS[nome], tom = pitch;
  if (longe === undefined) {
    const op = DO_JOGO[nome];
    if (!op) return;
    let t;
    [id, t, longe] = sorteia(op);
    tom = pitch * t;
  }
  for (const p of tenta(() => dim.getPlayers(), []) ?? []) {
    if (dist(p.location, onde) <= longe) tenta(() => p.playSound(id, { location: onde, volume, pitch: tom }));
  }
}
export function cala(nome) {
  for (const p of world.getAllPlayers()) tenta(() => p.runCommand(`stopsound @s ${nome}`));
}

const VEZ = "froggydude:falas";
/** A boca do FroggyDude: uma fala de cada vez, na ordem dos vídeos (VoiceDirector). */
export class Voz {
  constructor(sapo) {
    this.sapo = sapo;
    // a ordem das falas é do mundo, não dele: fechar o jogo não recomeça tudo da primeira (FroggyWorldData.voice)
    this.vez = tenta(() => JSON.parse(world.getDynamicProperty(VEZ)), null) ?? {};
    this.ate = 0;
    this.mudoAte = 0;
    this.tocando = null;
  }
  get falando() {
    return this.sapo.idade < this.ate;
  }
  mudo(ticks) {
    this.mudoAte = Math.max(this.mudoAte, this.sapo.idade + ticks);
  }
  para() {
    if (this.tocando && this.falando) cala(this.tocando);
    this.ate = 0;
    this.tocando = null;
  }
  /** Um som de voz qualquer, com a duração dele (o que vier depois espera). */
  som(nome, ticks, { forca = false, volume = 1, pitch = 1 } = {}) {
    const agora = this.sapo.idade;
    if (!forca && (agora < this.mudoAte || agora < this.ate)) return false;
    if (forca) this.para();
    toca(this.sapo.dim, this.sapo.boca(), nome, { volume, pitch });
    this.tocando = nome;
    this.ate = agora + ticks;
    return true;
  }
  fala(situacao, forca = false) {
    const s = FALAS[situacao];
    if (!s) return false;
    const i = Math.min(this.vez[situacao] ?? 0, s.falas.length - 1);
    const [clipe, ticks] = s.falas[i];
    if (!this.som(`froggydude.voice.${clipe}`, ticks, { forca })) return false;
    this.vez[situacao] = i + 1 < s.falas.length ? i + 1 : Math.min(s.volta, s.falas.length - 1);
    tenta(() => world.setDynamicProperty(VEZ, JSON.stringify(this.vez)));
    return true;
  }
  /** "no, no, noooo": corta o que estiver falando (getDeathSound). */
  morre(e) {
    const onde = tenta(() => ({ ...e.location, y: e.location.y + 1.7 })), s = FALAS.DEATH;
    if (!onde) return;
    const i = this.vez.DEATH ?? 0, clipe = s?.falas[Math.min(i, s.falas.length - 1)]?.[0];
    if (!clipe || SONS[`froggydude.voice.${clipe}`] === undefined) return toca(e.dimension, onde, "froggydude.death");
    toca(e.dimension, onde, `froggydude.voice.${clipe}`);
    this.vez.DEATH = i + 1 < s.falas.length ? i + 1 : Math.min(s.volta, s.falas.length - 1);
    tenta(() => world.setDynamicProperty(VEZ, JSON.stringify(this.vez)));
  }
  ribbit() {
    return this.som("froggydude.ribbit", 18, { pitch: entre(0.95, 1.05) });
  }
}
