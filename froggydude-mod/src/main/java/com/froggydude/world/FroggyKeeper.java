/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.world;

import com.froggydude.entity.FroggydudeEntity;
import com.froggydude.init.ModEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;

import javax.annotation.Nullable;
import java.util.function.Function;

/**
 * Um FroggyDude por mundo (Parte 4). Quem nasce por último fica: o /summon
 * "chama" ele pra perto (o antigo some); um FroggyDude velho que aparece ao
 * carregar um pedaço do mapa, se não for o do registro, some sozinho.
 */
public final class FroggyKeeper {

    /** Onde ele pode aparecer em relação à vista do jogador. */
    public enum Sight {
        /** Qualquer lugar. */
        ANY,
        /** Fora da vista (atrás de alguma coisa ou nas costas): ele não "brota" na tua cara. */
        HIDDEN,
        /** Na tua frente, à vista (o começo do manhunt: ele ali, te olhando). */
        IN_VIEW,
        /**
         * (v0.7.34) À vista, mas no canto do olho: de 17 a 34 graus do meio da tela. É o vislumbre do diretor, que
         * some quando ela olha DIRETO (12 graus): nascendo bem na mira, ele sumia em 0,4 s, antes de ela perceber.
         */
        SIDE_VIEW
    }

    /** O pedaço do mapa em volta dele fica rodando (expira sozinho se ninguém renovar). */
    private static final TicketType<Integer> AWAKE = TicketType.create("froggydude_awake", Integer::compare, 60);

    private FroggyKeeper() {
    }

    /**
     * Longe do jogador (fora da distância de simulação, que no celular é curta) o jogo
     * congela os mobs: ele parava no meio da corrida e o jogo do jogador continuava
     * mostrando a última animação - "corre parado no mesmo lugar" (vídeo do LM, 22/10).
     * Ele não é um mob qualquer: enquanto tiver jogador na dimensão dele, os 3x3 chunks
     * em volta dele continuam rodando e ele segue caçando. A cada segundo (FroggyServerEvents).
     */
    public static void keepAwake(MinecraftServer server) {
        FroggydudeEntity froggy = find(server);
        if (froggy == null || !(froggy.level() instanceof ServerLevel level) || level.players().isEmpty()) return;
        level.getChunkSource().addRegionTicket(AWAKE, new ChunkPos(froggy.blockPosition()), 3, froggy.getId());
    }

    /** Um FroggyDude entrou no mundo: devolve false se ele não deve ficar. */
    public static boolean onJoin(FroggydudeEntity froggy, boolean loadedFromDisk) {
        MinecraftServer server = froggy.getServer();
        if (server == null) return true;
        FroggyWorldData data = FroggyWorldData.get(server);
        if (froggy.getUUID().equals(data.froggyId)) {
            data.froggyAlive = true;
            data.setDirty();
            return true;
        }
        if (loadedFromDisk && data.froggyId != null) {
            // sobra de antes (o registro já é de outro): some
            return false;
        }
        FroggydudeEntity old = find(server);
        if (old != null && old != froggy) old.discard();
        data.froggyId = froggy.getUUID();
        data.froggyAlive = true;
        data.froggyHealth = froggy.getHealth();
        data.respawnAt = -1;
        data.setDirty();
        if (!data.introDone) froggy.queueIntro(); // (v0.7.44) a 1ª vez dele neste mundo: a cutscene de entrada
        return true;
    }

    /** Morreu: no manhunt ele volta depois de um tempo. */
    public static void onDeath(FroggydudeEntity froggy) {
        MinecraftServer server = froggy.getServer();
        if (server == null) return;
        FroggyWorldData data = FroggyWorldData.get(server);
        if (!froggy.getUUID().equals(data.froggyId)) return;
        data.froggyAlive = false;
        data.respawnAt = data.manhuntActive || Invasion.hunting(data) ? server.overworld().getGameTime() + 20L * com.froggydude.config.FroggyConfig
                .get(com.froggydude.config.FroggyConfig.VOLTA_SEGUNDOS) : -1;
        data.setDirty();
    }

    /** O FroggyDude do registro, se estiver carregado em alguma dimensão. */
    @Nullable
    public static FroggydudeEntity find(MinecraftServer server) {
        FroggyWorldData data = FroggyWorldData.get(server);
        if (data.froggyId == null) return null;
        for (ServerLevel level : server.getAllLevels()) {
            Entity e = level.getEntity(data.froggyId);
            if (e instanceof FroggydudeEntity f && f.isAlive()) return f;
        }
        return null;
    }

    /**
     * Cria o FroggyDude perto do jogador (o que existir em outro lugar some: um
     * por mundo). {@code health} <= 0 = vida cheia.
     */
    @Nullable
    public static FroggydudeEntity spawnNear(ServerPlayer player, double minD, double maxD, Sight sight, float health) {
        ServerLevel level = player.serverLevel();
        BlockPos spot = findSpot(level, player, minD, maxD, sight, level.random);
        if (spot == null) return null;
        FroggydudeEntity froggy = ModEntityTypes.FROGGYDUDE.get().create(level);
        if (froggy == null) return null;
        froggy.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, level.random.nextFloat() * 360F, 0F);
        froggy.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.COMMAND, null, null);
        if (health > 0F) froggy.setHealth(Math.min(froggy.getMaxHealth(), health));
        froggy.faceDirection(player.getX() - froggy.getX(), player.getZ() - froggy.getZ());
        level.addFreshEntity(froggy);
        return froggy;
    }

    /** Leva o FroggyDude pra perto do jogador (outra dimensão também). */
    public static boolean bringNear(FroggydudeEntity froggy, ServerPlayer player, double minD, double maxD, Sight sight) {
        // (v0.7.35) se remontando, os pedaços estão no chão onde ele morreu: só depois de levantar (quem chamou tenta de novo)
        if (froggy.isReviving()) return false;
        // (v0.7.89) ninguém pode ver ele sumir: alguém olhando, fica pra depois
        if (sight == Sight.HIDDEN && seenByAnyone(froggy)) return false;
        ServerLevel level = player.serverLevel();
        BlockPos spot = findSpot(level, player, minD, maxD, sight, level.random);
        if (spot == null) return false;
        Vec3 to = new Vec3(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D);
        froggy.getNavigation().stop();
        if (froggy.level() == level) {
            froggy.teleportTo(to.x, to.y, to.z);
        } else {
            froggy.changeDimension(level, new ITeleporter() {
                @Override
                public PortalInfo getPortalInfo(Entity entity, ServerLevel dest, Function<ServerLevel, PortalInfo> vanilla) {
                    return new PortalInfo(to, Vec3.ZERO, entity.getYRot(), entity.getXRot());
                }

                @Override
                public boolean isVanilla() {
                    return false;
                }
            });
        }
        return true;
    }

    /**
     * Um lugar pra ele aparecer entre minD e maxD do jogador: chão firme, 3
     * blocos de ar, sem água/lava, respeitando a vista do jogador ({@link Sight}).
     * Se não achar nenhum assim, aceita qualquer um.
     */
    @Nullable
    public static BlockPos findSpot(ServerLevel level, ServerPlayer player, double minD, double maxD, Sight sight,
                                    RandomSource random) {
        boolean underground = !level.canSeeSky(BlockPos.containing(player.getEyePosition()));
        // (v0.7.89, LM 25/11: "nenhum jogador pode ver ele surgindo do nada") escondido não cai pro "qualquer um": sem
        // lugar fora da vista agora, não aparece (quem chamou tenta de novo no próximo segundo)
        for (int pass = 0; pass < (sight == Sight.HIDDEN ? 1 : 2); pass++) {
            Sight want = pass == 0 ? sight : Sight.ANY;
            for (int i = 0; i < 40; i++) {
                double a;
                if (want == Sight.IN_VIEW) {
                    // num leque de ~70 graus na frente do jogador
                    a = Math.toRadians(player.getYRot() + 90.0F) + (random.nextDouble() - 0.5D) * 1.2D;
                } else if (want == Sight.SIDE_VIEW) {
                    // no mesmo leque, mas fora do meio: 0,3 a 0,6 rad (17 a 34 graus) pra um dos lados
                    double off = 0.3D + random.nextDouble() * 0.3D;
                    a = Math.toRadians(player.getYRot() + 90.0F) + (random.nextBoolean() ? off : -off);
                } else {
                    a = random.nextDouble() * Math.PI * 2.0D;
                }
                double d = minD + random.nextDouble() * (maxD - minD);
                int x = Mth.floor(player.getX() + Math.cos(a) * d);
                int z = Mth.floor(player.getZ() + Math.sin(a) * d);
                BlockPos found = groundAt(level, x, Mth.floor(player.getY()), z, underground);
                if (found == null) continue;
                if (want == Sight.HIDDEN && (visible(level, player, found) || visibleToAnyone(level, found))) continue;
                if ((want == Sight.IN_VIEW || want == Sight.SIDE_VIEW) && !visible(level, player, found)) continue;
                return found;
            }
        }
        return null;
    }

    /** (v0.7.89) Algum jogador (a até 128 blocos) está vendo ele agora (pelo que a tela de cada um conta)? */
    public static boolean seenByAnyone(FroggydudeEntity froggy) {
        if (!(froggy.level() instanceof ServerLevel level)) return false;
        for (ServerPlayer p : level.players()) {
            if (!p.isSpectator() && p.distanceToSqr(froggy) < 128.0D * 128.0D
                    && com.froggydude.player.PlayerSight.sees(p, froggy)) {
                return true;
            }
        }
        return false;
    }

    /** (v0.7.89) Algum jogador (a até 128 blocos) enxerga esse lugar (o chão ou a altura da cabeça dele)? */
    public static boolean visibleToAnyone(ServerLevel level, BlockPos at) {
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || p.distanceToSqr(at.getX(), at.getY(), at.getZ()) > 128.0D * 128.0D) continue;
            if (visible(level, p, at) || visible(level, p, at.above())) return true;
        }
        return false;
    }

    /**
     * (v0.7.88, LM 25/11: "o teletransporte deveria ser dinâmico, nenhum jogador pode ver ele surgindo do
     * nada/teleportando e o teletransporte deve ter sempre um porquê, de forma estratégica: 'quero me teletransportar
     * porque nessa posição o jogador não vai esperar eu ali'") Um lugar de {@code minD} a {@code maxD} de {@code target},
     * nas costas dela (até ~80° pra cada lado do contrário de onde ela olha), na altura dela (3 blocos pra cima ou pra
     * baixo), que NENHUM jogador do mundo enxerga. Diferente do {@link #findSpot}: não aceita "qualquer um" se não achar
     * (aí devolve null e ninguém teletransporta).
     */
    @Nullable
    public static BlockPos findHiddenFromAll(ServerLevel level, ServerPlayer target, double minD, double maxD, RandomSource random) {
        boolean underground = !level.canSeeSky(BlockPos.containing(target.getEyePosition()));
        double back = Math.toRadians(target.getYRot() + 90.0F) + Math.PI;
        for (int i = 0; i < 40; i++) {
            double a = back + (random.nextDouble() - 0.5D) * Math.toRadians(160.0D);
            double d = minD + random.nextDouble() * (maxD - minD);
            int x = Mth.floor(target.getX() + Math.cos(a) * d);
            int z = Mth.floor(target.getZ() + Math.sin(a) * d);
            BlockPos found = groundAt(level, x, Mth.floor(target.getY()), z, underground);
            if (found == null || Math.abs(found.getY() - target.getY()) > 3.0D) continue;
            if (!visibleToAnyone(level, found)) return found;
        }
        return null;
    }

    /**
     * Um chão firme com 3 de ar em cima nessa coluna, de 14 abaixo a 10 acima do jogador, de cima pra baixo. (v0.7.80)
     * Com o jogador embaixo da terra ({@code nearest}), do mais perto da altura dele pro mais longe: de cima pra baixo
     * achava primeiro o chão lá de cima (o teto da caverna, a superfície) e ele aparecia fora da vista (no manhunt, os
     * 45 s "sempre à vista" viravam ele em cima da caverna).
     */
    @Nullable
    private static BlockPos groundAt(ServerLevel level, int x, int y0, int z, boolean nearest) {
        if (!level.hasChunkAt(new BlockPos(x, y0, z))) return null;
        for (int i = 0; i <= 28; i++) {
            int dy = nearest ? ((i & 1) == 0 ? -(i / 2) : (i + 1) / 2) : 10 - i; // perto: 0, +1, -1, +2...; senão: 10..-14
            if (dy > 10 || dy < -14) continue;
            BlockPos p = new BlockPos(x, y0 + dy, z);
            if (!level.isInWorldBounds(p)) continue;
            if (free(level, p) && free(level, p.above()) && free(level, p.above(2))
                    && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP)
                    && level.getFluidState(p.below()).isEmpty()) {
                return p;
            }
        }
        return null;
    }

    private static boolean free(ServerLevel level, BlockPos p) {
        return level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getFluidState(p).isEmpty();
    }

    /**
     * O jogador enxerga esse ponto? Na frente dele e sem nada no caminho - vidro
     * e vidraça não tapam (ele te olhando pela janela).
     */
    public static boolean visible(ServerLevel level, ServerPlayer player, BlockPos p) {
        Vec3 eye = player.getEyePosition();
        Vec3 at = new Vec3(p.getX() + 0.5D, p.getY() + 1.4D, p.getZ() + 0.5D);
        Vec3 to = at.subtract(eye);
        double len = to.length();
        if (len < 1.0E-3D) return true;
        if (to.scale(1.0D / len).dot(player.getViewVector(1.0F)) < 0.2D) return false; // nas costas dele
        BlockPos last = null;
        for (double d = 0.3D; d < len - 0.3D; d += 0.25D) {
            BlockPos b = BlockPos.containing(eye.add(to.scale(d / len)));
            if (b.equals(last)) continue;
            last = b;
            BlockState st = level.getBlockState(b);
            if (st.getCollisionShape(level, b).isEmpty()) continue;
            if (st.is(BlockTags.IMPERMEABLE) || st.getBlock() instanceof IronBarsBlock) continue; // vidro, vidraça
            return false;
        }
        return true;
    }
}
