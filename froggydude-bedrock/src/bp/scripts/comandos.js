// /froggydude <ação> (o Bedrock guarda como froggydude:froggydude; sem o "froggydude:" na frente também vale)
import { world, system, CommandPermissionLevel, CustomCommandParamType, CustomCommandStatus, Difficulty } from "@minecraft/server";
import { GOLPES } from "./sapo.js";
import { dist, entre, tenta, vida, vidaMax } from "./util.js";

const ok = { status: CustomCommandStatus.Success };
const diz = (p, translate, ...com) => p.sendMessage({ rawtext: [{ translate, with: com.map(String) }] });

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
  if (world.getDifficulty() === Difficulty.Peaceful) return diz(p, "froggydude.peaceful");
  const l = lugar(p);
  p.dimension.spawnEntity("froggydude:froggydude", l);
  world.sendMessage({ translate: "froggydude.join" });
}

export function registra(reg, sapos) {
  const acoes = {
    invocar: chama,
    summon: chama,
    info: (p) => {
      const s = sapos.values().next().value;
      if (!s) return diz(p, "froggydude.none");
      diz(p, "froggydude.info", Math.round(vida(s.e)), Math.round(vidaMax(s.e)), s.estado, Math.round(dist(p.location, s.e.location)));
    },
    remover: (p) => {
      if (!sapos.size) return diz(p, "froggydude.none");
      for (const s of sapos.values()) {
        s.acaba();
        s.e.remove();
      }
      diz(p, "froggydude.removed");
    },
    fase2: (p) => {
      const s = sapos.values().next().value;
      if (!s) return diz(p, "froggydude.none");
      s.pediuFase2 = true;
      diz(p, "froggydude.phase2");
    },
  };
  acoes.remove = acoes.remover;
  acoes.phase2 = acoes.fase2;
  reg.registerEnum("froggydude:acao", Object.keys(acoes));
  reg.registerCommand(
    { name: "froggydude:froggydude", description: "FroggyDude: In Your World", permissionLevel: CommandPermissionLevel.GameDirectors, cheatsRequired: true, mandatoryParameters: [{ name: "froggydude:acao", type: CustomCommandParamType.Enum }] },
    (origem, acao) => {
      const p = origem.sourceEntity;
      if (p?.typeId !== "minecraft:player") return { status: CustomCommandStatus.Failure, message: "froggydude.only_player" };
      system.run(() => acoes[acao]?.(p));
      return ok;
    },
  );
  // testar um golpe: o próximo ataque dele é esse
  reg.registerEnum("froggydude:golpe", GOLPES.map((g) => g.toLowerCase()));
  reg.registerCommand(
    { name: "froggydude:golpe", description: "FroggyDude: next attack (test)", permissionLevel: CommandPermissionLevel.GameDirectors, cheatsRequired: true, mandatoryParameters: [{ name: "froggydude:golpe", type: CustomCommandParamType.Enum }] },
    (origem, g) => {
      const s = sapos.values().next().value;
      system.run(() => {
        if (s) s.forcado = g.toUpperCase();
        if (origem.sourceEntity?.sendMessage) diz(origem.sourceEntity, s ? "froggydude.forced" : "froggydude.none", g);
      });
      return ok;
    },
  );
}
