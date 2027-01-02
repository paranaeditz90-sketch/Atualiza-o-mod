// /froggydude <ação> (o Bedrock guarda como froggydude:froggydude; sem o "froggydude:" na frente também vale)
import { world, system, CommandPermissionLevel, CustomCommandParamType, CustomCommandStatus, Difficulty } from "@minecraft/server";
import { GOLPES } from "./sapo.js";
import { GORE, IA, IDIOMAS, diz, indiceGore, mudaGore, mudaIA, mudaIdioma, texto } from "./ajustes.js";
import { daPraArrancar, semBraco } from "./braco.js";
import { naFrente, vaiEntrar } from "./entrada.js";
import { dispara } from "./fuga.js";
import { mostra as mostraTela } from "./tela.js";
import { configura, manda } from "./telas.js";
import { VONTADES } from "./vontades.js";
import * as cacada from "./cacada.js";
import { dist, entre, tenta, vida, vidaMax } from "./util.js";

const ok = { status: CustomCommandStatus.Success };
/** O que o console do servidor e o bloco de comando também podem mandar. */
const SEM_JOGADOR = new Set(["renascer", "revive", "explodir", "explode", "fase2", "phase2", "remover", "remove"]);

/** Um lugar no chão a uns 12 blocos de quem chamou. */
function lugar(p) {
  const o = p.location;
  for (let i = 0; i < 40; i++) {
    const g = entre(0, Math.PI * 2), r = entre(9, 14), x = o.x + Math.cos(g) * r, z = o.z + Math.sin(g) * r;
    const b = tenta(() => p.dimension.getBlockBelow({ x, y: o.y + 6, z }, { maxDistance: 14, includePassableBlocks: false }));
    if (!b || !b.above(1)?.isAir || !b.above(2)?.isAir) continue;
    return { x: Math.floor(x) + 0.5, y: b.y + 1, z: Math.floor(z) + 0.5 };
  }
  return { x: o.x + 3, y: o.y, z: o.z };
}

export function chama(p) {
  if (world.getDifficulty() === Difficulty.Peaceful) return diz(p, "peaceful");
  const l = lugar(p);
  const entrada = vaiEntrar() && ["Survival", "Adventure"].includes(p.getGameMode()); // na entrada, quem avisa é ela
  p.dimension.spawnEntity("froggydude:froggydude", l);
  if (entrada) return;
  for (const q of world.getAllPlayers()) diz(q, "join");
}

export function registra(reg, sapos) {
  const acoes = {
    invocar: chama,
    summon: chama,
    info: (p) => {
      const s = sapos.values().next().value;
      if (!s) return diz(p, "none");
      diz(p, "info", Math.round(vida(s.e)), Math.round(vidaMax(s.e)), s.estado, Math.round(dist(p.location, s.e.location)));
    },
    remover: (p) => {
      if (!sapos.size) return diz(p, "none");
      for (const s of sapos.values()) {
        s.acaba();
        s.e.remove();
      }
      cacada.esquece();
      diz(p, "removed");
    },
    fase2: (p) => {
      const s = sapos.values().next().value;
      if (!s) return diz(p, "none");
      s.pediuFase2 = true;
      diz(p, "phase2");
    },
  };
  // teste: ele aparece atrás de ti e faz a cena do golpe final (em sobrevivência)
  acoes.golpefinal = (p) => {
    const s = sapos.values().next().value;
    if (!s) return diz(p, "none");
    if (!s.serve(p)) return diz(p, "survival_only");
    const d = p.getViewDirection(), n = Math.hypot(d.x, d.z) || 1;
    s.e.teleport({ x: p.location.x - (d.x / n) * 1.4, y: p.location.y, z: p.location.z - (d.z / n) * 1.4 });
    s.pedeFinal = p;
  };
  acoes.finisher = acoes.golpefinal;
  // teste: arranca o teu braço agora
  acoes.braco = (p) => {
    const s = sapos.values().next().value;
    if (!s) return diz(p, "none");
    if (!daPraArrancar(p)) return diz(p, semBraco(p) ? "armless_already" : "survival_only");
    s.pedeBraco = p;
  };
  acoes.arm = acoes.braco;
  // teste: a entrada dele de novo (a do jogo só acontece uma vez por mundo)
  acoes.entrada = (p) => {
    const s = sapos.values().next().value;
    if (!s) return diz(p, "none");
    if (!s.serve(p)) return diz(p, "survival_only");
    s.pedeEntrada = p;
  };
  acoes.intro = acoes.entrada;
  // teste: a cutscene da cabeça agora (ele aparece na tua frente e pula)
  acoes.cabeca = acoes.head = (p) => {
    const s = sapos.values().next().value;
    if (!s) return diz(p, "none");
    if (!s.serve(p)) return diz(p, "survival_only");
    if (!s.livreAgora) return diz(p, "busy");
    const l = naFrente(p);
    if (l) s.e.teleport(l);
    s.pedeCabeca = p;
  };
  // teste: ele leva um tiro e voa mole (pra depois chegar perto com o arco e atirar nele caído)
  acoes.mole = acoes.ragdoll = (p) => {
    const s = sapos.values().next().value;
    if (!s) return diz(p, "none");
    if (!s.livreAgora) return diz(p, "busy");
    s.derrubado(p, true);
  };
  // teste: ele se irrita agora (os ribbits sobem e ele se transforma), ou a adrenalina em ti
  acoes.irritar = acoes.irk = (p) => {
    const s = sapos.values().next().value;
    if (!s) return diz(p, "none");
    if (!s.alvo || !s.irrita()) diz(p, "busy");
  };
  acoes.adrenalina = acoes.adrenaline = (p) => dispara(p, system.currentTick);
  // teste: o sangue na tela (respingos e um pouco de vermelho), sem precisar apanhar
  acoes.tela = acoes.screen = (p) => (indiceGore(p) < 2 ? diz(p, "screen_off") : mostraTela(p));
  // teste: ele se despedaça agora e renasce com a língua (o "explodir" espalha mais, como numa explosão)
  const despedaca = (bum) => (p) => {
    const s = sapos.values().next().value;
    if (!s) return diz(p, "none");
    diz(p, s.renasceJa(bum) ? "revived" : "revive_not_now");
  };
  acoes.renascer = acoes.revive = despedaca(false);
  acoes.explodir = acoes.explode = despedaca(true);
  // teste: a raiva do céu (ele sobe e mergulha em ti) e a raiva 2 ("FUJA! AGORA!")
  acoes.ceu = acoes.sky = (p) => {
    const s = sapos.values().next().value;
    if (!s) return diz(p, "none");
    if (!s.serve(p)) return diz(p, "survival_only");
    diz(p, s.ceuJa(p) ? "cmd.skyrage" : "cmd.skyrage_no");
  };
  acoes.raiva2 = acoes.rage2 = (p) => {
    const s = sapos.values().next().value;
    if (!s) return diz(p, "none");
    if (!s.serve(p)) return diz(p, "survival_only");
    if (!s.livreAgora) return diz(p, "busy");
    s.pedeRaiva2 = p;
    diz(p, "cmd.rage2");
  };
  acoes.vontades = acoes.drives = (p) => {
    const v = sapos.values().next().value?.vontades;
    if (!v) return diz(p, "none");
    diz(p, "cmd.drives", ...[v.fome, v.raiva, v.tedio].map((x) => Math.round(x * 100) + "%"));
  };
  // o que ele está pensando (pra entender por que ele fez uma coisa)
  acoes.pensamento = acoes.thought = (p) => {
    const s = sapos.values().next().value;
    if (!s) return diz(p, "none");
    diz(p, "cmd.thought", s.mente.descreve());
  };
  acoes.config = configura;
  acoes.remove = acoes.remover;
  acoes.phase2 = acoes.fase2;
  reg.registerEnum("froggydude:acao", Object.keys(acoes));
  reg.registerCommand(
    { name: "froggydude:froggydude", description: "FroggyDude: In Your World", permissionLevel: CommandPermissionLevel.GameDirectors, cheatsRequired: true, mandatoryParameters: [{ name: "froggydude:acao", type: CustomCommandParamType.Enum }] },
    (origem, acao) => {
      const p = origem.sourceEntity;
      if (p?.typeId !== "minecraft:player" && !SEM_JOGADOR.has(acao)) return { status: CustomCommandStatus.Failure, message: "froggydude.only_player" };
      system.run(() => acoes[acao]?.(p));
      return ok;
    },
  );
  // as configurações não precisam de trapaças: a tela, e um atalho pra cada coisa
  const simples = (nome, faz, ...lista) => {
    if (lista.length) reg.registerEnum("froggydude:" + nome, lista);
    reg.registerCommand(
      { name: "froggydude:" + nome, description: "FroggyDude: In Your World", permissionLevel: CommandPermissionLevel.Any, cheatsRequired: false, ...(lista.length ? { mandatoryParameters: [{ name: "froggydude:" + nome, type: CustomCommandParamType.Enum }] } : {}) },
      (origem, valor) => {
        const p = origem.sourceEntity;
        if (p?.typeId !== "minecraft:player") return { status: CustomCommandStatus.Failure, message: "froggydude.only_player" };
        if (lista.length && !lista.includes(valor)) return { status: CustomCommandStatus.Failure, message: `${valor}? ${lista.join(", ")}` };
        system.run(() => faz(p, valor));
        return ok;
      },
    );
  };
  simples("config", configura);
  simples("ia", (p, v) => {
    if (!manda(p)) return diz(p, "owner_only");
    mudaIA(v);
    diz(p, "ai.changed", texto(p, "ai." + v));
  }, ...IA.map((n) => n.id));
  const NIVEL = { desligado: 0, leve: 1, medio: 2, pesado: 3, extremo: 4, ...Object.fromEntries(GORE.map((g, i) => [g.id, i])) };
  simples("gore", (p, v) => {
    mudaGore(p, NIVEL[v]);
    diz(p, "gore.changed", texto(p, "gore." + GORE[NIVEL[v]].id));
  }, ...Object.keys(NIVEL));
  simples("idioma", (p, v) => {
    mudaIdioma(p, v);
    diz(p, "lang.changed", texto(p, "lang." + v));
  }, ...IDIOMAS);
  // testar as vontades: /froggydude:vontade raiva 100
  reg.registerEnum("froggydude:qual", Object.keys(VONTADES));
  reg.registerCommand(
    { name: "froggydude:vontade", description: "FroggyDude: drives (test)", permissionLevel: CommandPermissionLevel.GameDirectors, cheatsRequired: true, mandatoryParameters: [{ name: "froggydude:qual", type: CustomCommandParamType.Enum }, { name: "valor", type: CustomCommandParamType.Integer }] },
    (origem, qual, valor) => {
      system.run(() => {
        const v = sapos.values().next().value?.vontades, p = origem.sourceEntity;
        if (v) v[VONTADES[qual]] = Math.max(0, Math.min(1, valor / 100));
        if (p?.sendMessage) v ? acoes.vontades(p) : diz(p, "none");
      });
      return ok;
    },
  );
  // testar um golpe: o próximo ataque dele é esse
  reg.registerEnum("froggydude:golpe", [...GOLPES, "ARM_RIP"].map((g) => g.toLowerCase()));
  reg.registerCommand(
    { name: "froggydude:golpe", description: "FroggyDude: next attack (test)", permissionLevel: CommandPermissionLevel.GameDirectors, cheatsRequired: true, mandatoryParameters: [{ name: "froggydude:golpe", type: CustomCommandParamType.Enum }] },
    (origem, g) => {
      const s = sapos.values().next().value;
      system.run(() => {
        // o braço vem pela língua que ergue
        if (s) (s.forcaBraco = g === "arm_rip"), (s.forcado = s.forcaBraco ? "TONGUE_CAPTURE" : g.toUpperCase());
        if (origem.sourceEntity?.sendMessage) diz(origem.sourceEntity, s ? "forced" : "none", g);
      });
      return ok;
    },
  );
}
