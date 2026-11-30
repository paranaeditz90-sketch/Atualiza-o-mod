/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.world;

import com.froggydude.brain.Strategy;
import com.froggydude.config.FroggyConfig;
import com.froggydude.entity.FroggydudeEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Manhunt (correção do LM: a proposta dos vídeos é caçada, corrida contra o
 * tempo, tipo o Speedrun do Dream). Dois modos, no config ou no comando:
 * - SPEEDRUN: matar o Ender Dragon antes dele te pegar;
 * - SOBREVIVENCIA: aguentar X dias ("How many days can you survive against me?").
 *
 * Começa com uma vantagem (ele parado, te encarando, contagem na tela). Se ele
 * pegar alguém, ele vence. Morreu? Volta depois de um tempo, fora da tua vista.
 * Foi pro Nether/End? Ele vai atrás. Longe demais? Ele "fareja" e reaparece perto.
 */
public final class Manhunt {

    /** Ticks seguidos sem achar o FroggyDude carregado / longe / em outra dimensão. */
    private static int missingTicks, farTicks, awayTicks;

    private Manhunt() {
    }

    public static void start(ServerPlayer starter, ManhuntMode mode, int days) {
        MinecraftServer server = starter.getServer();
        if (server == null) return;
        FroggyWorldData data = FroggyWorldData.get(server);
        long now = server.overworld().getGameTime();
        int head = FroggyConfig.get(FroggyConfig.VANTAGEM_SEGUNDOS);
        data.manhuntActive = true;
        data.manhuntMode = mode;
        data.manhuntDays = days;
        data.manhuntStart = now;
        data.manhuntStartDay = server.overworld().getDayTime();
        data.releaseAt = now + head * 20L;
        data.released = false;
        data.lastDayShown = 0;
        data.respawnAt = -1;
        data.setDirty();
        missingTicks = farTicks = awayTicks = 0;
        // (v0.7.34) o diretor de tensão do "aparece no teu mundo" para; se ele estava guardado, volta (o mesmo)
        TensionDirector.stop(server, data, starter, true);

        // ele aparece perto, parado, te encarando até ser solto
        FroggydudeEntity froggy = FroggyKeeper.find(server);
        if (froggy == null) {
            froggy = FroggyKeeper.spawnNear(starter, 7.0D, 9.0D, FroggyKeeper.Sight.IN_VIEW, -1F);
        } else {
            FroggyKeeper.bringNear(froggy, starter, 7.0D, 9.0D, FroggyKeeper.Sight.IN_VIEW);
            froggy = FroggyKeeper.find(server); // trocar de dimensão cria outra instância
        }
        if (froggy != null) {
            froggy.setHealth(froggy.getMaxHealth());
            froggy.setTarget(null);
            // (v0.7.80) +3 s de folga: quem solta é o fim da contagem (tick abaixo, que confere de 1 em 1 s e já sabe
            // o plano). Antes o "parado" dele acabava uns ticks antes e ele atacava sem plano no meio
            froggy.holdStill(head * 20 + 60, starter);
        }
        // (v0.7.80) nos 45 s ele mapeia a área e planeja (HuntPlan), à vista e em segredo
        HuntPlan.begin(server);
        Component sub = mode == ManhuntMode.SPEEDRUN
                ? Component.translatable("froggydude.manhunt.goal.speedrun")
                : Component.translatable("froggydude.manhunt.goal.survive", days);
        titleAll(server, Component.translatable("froggydude.manhunt.title"), sub);
    }

    public static void stop(MinecraftServer server) {
        FroggyWorldData data = FroggyWorldData.get(server);
        WARNED_UNTIL.clear(); // (v0.7.94) os tempos são do relógio deste mundo: não valem pra outra caçada nem outro mundo
        data.manhuntActive = false;
        data.respawnAt = -1;
        data.setDirty();
        FroggydudeEntity froggy = FroggyKeeper.find(server);
        if (froggy != null) {
            froggy.holdStill(0, null);
            froggy.mind().setPlan(null);
        }
        HuntPlan.clear();
    }

    /** (v0.7.84) Manhunt rolando e ele já solto (a caçada de verdade). */
    public static boolean hunting(MinecraftServer server) {
        FroggyWorldData data = FroggyWorldData.get(server);
        return data.manhuntActive && data.released;
    }

    /** (v0.7.80) Quanto falta pra ele ser solto (ticks; 0 = já solto ou sem manhunt). */
    public static long ticksLeft(MinecraftServer server) {
        FroggyWorldData data = FroggyWorldData.get(server);
        if (!data.manhuntActive || data.released) return 0L;
        return Math.max(0L, data.releaseAt - server.overworld().getGameTime());
    }

    public static boolean isActive(MinecraftServer server) {
        return FroggyWorldData.get(server).manhuntActive;
    }

    /**
     * (v0.7.66, LM 24/11) A cor da contagem nos últimos 5 s: 5 amarelo, 4 um tom levemente mais vermelho, 3 vermelho
     * claro, 2 e 1 vermelho escuro. Antes disso, a cor normal (-1).
     */
    static int countdownColor(long left) {
        if (left == 5) return 0xFFFF55;
        if (left == 4) return 0xFFC93C;
        if (left == 3) return 0xFF5555;
        if (left >= 1 && left <= 2) return 0xAA0000;
        return -1;
    }

    /** (v0.7.78) Quem bateu nele na contagem: até quando o aviso amarelo fica na barra (a contagem não passa por cima). */
    private static final java.util.Map<java.util.UUID, Long> WARNED_UNTIL = new java.util.concurrent.ConcurrentHashMap<>();
    /** (v0.7.78) Quanto cada golpe na contagem tira (LM: "cada golpe tira 5 segundos do contador"). */
    private static final long HIT_PENALTY = 100L;

    /** (v0.7.78) A contagem do começo está correndo (ele parado, ainda não solto). */
    public static boolean countingDown(MinecraftServer server) {
        FroggyWorldData data = FroggyWorldData.get(server);
        return data.manhuntActive && !data.released;
    }

    /**
     * (v0.7.78, LM: "durante os 45 s ele fica imune a qualquer dano, e se o jogador tentar bater, aparece em baixo na
     * hotbar 'Se preocupe com o ender dragon, não com ele.' em amarelo"; "cada golpe tira 5 segundos do contador") Quem
     * bateu nele na contagem: o aviso pra essa pessoa e 5 s a menos pra todo mundo.
     */
    public static void hitDuringCountdown(MinecraftServer server, ServerPlayer hitter) {
        FroggyWorldData data = FroggyWorldData.get(server);
        if (!data.manhuntActive || data.released) return;
        long now = server.overworld().getGameTime();
        data.releaseAt = Math.max(now, data.releaseAt - HIT_PENALTY);
        HuntPlan.provoked(hitter);
        data.setDirty();
        Component warn = Component.translatable(data.manhuntMode == ManhuntMode.SPEEDRUN
                ? "froggydude.manhunt.hit_warn" : "froggydude.manhunt.hit_warn.survive")
                .withStyle(st -> st.withColor(TextColor.fromRgb(0xFFFF55)));
        hitter.displayClientMessage(warn, true);
        WARNED_UNTIL.put(hitter.getUUID(), now + 40L);
    }

    /** (v0.7.94) O servidor parou (o mundo fechou): esquece os avisos da barra. */
    public static void clearWarnings() {
        WARNED_UNTIL.clear();
    }

    /** A cada segundo: contagem, dias, e o FroggyDude sempre no teu rastro. */
    public static void tick(MinecraftServer server) {
        FroggyWorldData data = FroggyWorldData.get(server);
        if (!data.manhuntActive) return;
        ServerLevel overworld = server.overworld();
        long now = overworld.getGameTime();
        if (now % 20 != 0) return;

        if (data.manhuntMode == ManhuntMode.SPEEDRUN && now % 40 == 0) {
            // de 2 em 2 s (desde a contagem): tem portal perto de alguém? (ele vai querer
            // comer). Antes só olhava depois de solto e de 5 em 5 s: dava pra escapar.
            for (ServerPlayer p : server.getPlayerList().getPlayers()) Sabotage.scanNear(p);
        }

        if (!data.released) {
            long left = (data.releaseAt - now + 19) / 20;
            if (left > 0) {
                // (v0.7.94, pente fino) voltou de um save no meio da contagem: o "parado" dele não fica salvo e ele caçava
                // imune antes da hora. Segura de novo até soltar, encarando quem está mais perto.
                FroggydudeEntity held = FroggyKeeper.find(server);
                if (held != null && !held.isHolding()) {
                    held.holdStill((int) (data.releaseAt - now) + 20, held.level().getNearestPlayer(held, 64.0D));
                }
                Component msg = Component.translatable("froggydude.manhunt.countdown", left);
                int color = countdownColor(left);
                if (color >= 0) msg = msg.copy().withStyle(st -> st.withColor(TextColor.fromRgb(color)).withBold(left <= 2));
                for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                    Long until = WARNED_UNTIL.get(p.getUUID());
                    if (until != null && now < until) continue; // o aviso do golpe ainda na barra
                    p.displayClientMessage(msg, true);
                }
                return;
            }
            data.released = true;
            data.setDirty();
            WARNED_UNTIL.clear();
            FroggydudeEntity froggy = FroggyKeeper.find(server);
            if (froggy != null) {
                froggy.holdStill(0, null);
                // (v0.7.80) o plano dos 45 s: quem caçar primeiro e o 1º ataque pelo terreno (segredo)
                ServerPlayer first = null;
                if (froggy.level() instanceof ServerLevel fl) {
                    HuntPlan.Plan plan = HuntPlan.decide(fl, froggy);
                    if (plan != null) {
                        first = server.getPlayerList().getPlayer(plan.target());
                        if (first != null) froggy.applyHuntPlan(plan);
                    }
                }
                if (first == null) first = nearestRunner(server, froggy);
                if (first != null) froggy.setTarget(first); // ao mirar alguém ele já fala ("hey, humans!")
            }
            titleAll(server, Component.translatable("froggydude.manhunt.run"), Component.empty());
        }

        if (data.manhuntMode == ManhuntMode.SOBREVIVENCIA) {
            // conta pelo tempo de jogo (dormir pula a noite, mas não pula o manhunt)
            long elapsed = now - data.manhuntStart;
            if (elapsed >= data.manhuntDays * 24000L) {
                win(server, Component.translatable("froggydude.manhunt.win.survived", data.manhuntDays));
                return;
            }
            int day = (int) (elapsed / 24000L) + 1;
            if (day > data.lastDayShown) {
                data.lastDayShown = day;
                data.setDirty();
                titleAll(server, Component.translatable("froggydude.manhunt.day", day, data.manhuntDays), Component.empty());
            }
        }
        keepOnTrail(server, data, now);
    }

    /** Ele sempre no teu rastro: volta depois de morrer, reaparece perto se ficou longe/descarregado. Também usado pela Invasion. */
    static void keepOnTrail(MinecraftServer server, FroggyWorldData data, long now) {
        List<ServerPlayer> runners = server.getPlayerList().getPlayers().stream()
                .filter(p -> p.isAlive() && !p.isSpectator() && !p.isCreative()).toList();
        if (runners.isEmpty()) return;
        FroggydudeEntity froggy = FroggyKeeper.find(server);
        if (froggy == null) {
            if (data.respawnAt >= 0) {
                if (now >= data.respawnAt) {
                    ServerPlayer r = runners.get(server.overworld().random.nextInt(runners.size()));
                    FroggydudeEntity back = FroggyKeeper.spawnNear(r, 24.0D, 40.0D, FroggyKeeper.Sight.HIDDEN, -1F);
                    if (back != null) {
                        data.respawnAt = -1;
                        data.setDirty();
                        back.setTarget(r);
                    }
                }
            } else if (data.froggyAlive) {
                // vivo, mas num pedaço do mapa que não está carregado: reaparece perto
                missingTicks += 20;
                if (missingTicks >= 200) {
                    missingTicks = 0;
                    FroggyKeeper.spawnNear(runners.get(0), 28.0D, 40.0D, FroggyKeeper.Sight.HIDDEN, data.froggyHealth);
                }
            } else {
                // morreu sem a gente ver (ex.: /kill): volta no tempo normal
                data.respawnAt = now + 20L * FroggyConfig.get(FroggyConfig.VOLTA_SEGUNDOS);
                data.setDirty();
            }
            return;
        }
        missingTicks = 0;
        data.froggyHealth = froggy.getHealth();

        ServerPlayer nearest = null;
        double best = Double.MAX_VALUE;
        for (ServerPlayer p : runners) {
            if (p.level() != froggy.level()) continue;
            double d = p.distanceTo(froggy);
            if (d < best) {
                best = d;
                nearest = p;
            }
        }
        if (nearest == null) {
            // todo mundo foi pra outra dimensão: ele vai atrás ("he's going to the Nether")
            awayTicks += 20;
            if (awayTicks >= 400) {
                awayTicks = 0;
                FroggyKeeper.bringNear(froggy, runners.get(0), 28.0D, 40.0D, FroggyKeeper.Sight.HIDDEN);
            }
            return;
        }
        awayTicks = 0;
        if (best > 72.0D) {
            farTicks += 20;
            if (farTicks >= 200) {
                farTicks = 0;
                FroggyKeeper.bringNear(froggy, nearest, 30.0D, 44.0D, FroggyKeeper.Sight.HIDDEN);
            }
        } else {
            farTicks = 0;
        }
        // (v0.7.69, LM 25/11: "ele precisa saber a localização exata do jogador, como a bússola do manhunt do Dream") volta
        // a pôr o mais perto na mira; a Mente sabe onde ele está (Mind.tracksExactly). A 0.7.68 dava só a direção e ele
        // andava como um mob qualquer.
        if (!froggy.isHolding() && (froggy.getTarget() == null || !froggy.getTarget().isAlive())) {
            froggy.setTarget(nearest);
        }
    }

    @Nullable
    private static ServerPlayer nearestRunner(MinecraftServer server, FroggydudeEntity froggy) {
        ServerPlayer best = null;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative() || p.level() != froggy.level()) continue;
            if (best == null || p.distanceTo(froggy) < best.distanceTo(froggy)) best = p;
        }
        return best;
    }

    /** O Ender Dragon morreu (speedrun) ou os dias passaram (sobrevivência). */
    public static void win(MinecraftServer server, Component reason) {
        FroggyWorldData data = FroggyWorldData.get(server);
        data.manhuntActive = false;
        data.respawnAt = -1;
        data.setDirty();
        titleAll(server, Component.translatable("froggydude.manhunt.win"), reason);
        HuntPlan.clear();
        FroggydudeEntity froggy = FroggyKeeper.find(server);
        if (froggy != null) {
            froggy.mind().setPlan(null);
            froggy.loseManhunt();
        }
    }

    /** Ele pegou alguém. */
    public static void lose(MinecraftServer server, Player victim) {
        FroggyWorldData data = FroggyWorldData.get(server);
        data.manhuntActive = false;
        data.respawnAt = -1;
        data.setDirty();
        titleAll(server, Component.translatable("froggydude.manhunt.lose"),
                Component.translatable("froggydude.manhunt.lose.sub", victim.getName()));
        HuntPlan.clear();
        FroggydudeEntity froggy = FroggyKeeper.find(server);
        if (froggy != null) {
            froggy.mind().setPlan(null);
            froggy.leaveAfterWin(160);
        }
    }

    /**
     * Pressão do manhunt na escolha da estratégia (somada à Q do cérebro): no
     * speedrun, quanto mais perto do dragão, mais direto ele vem; na sobrevivência,
     * de noite e no último dia ele para de brincar.
     */
    @Nullable
    public static float[] bias(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return null;
        FroggyWorldData data = FroggyWorldData.get(server);
        if (!data.manhuntActive) return null;
        float rush = 0F;
        if (data.manhuntMode == ManhuntMode.SPEEDRUN) {
            if (player.level().dimension() == Level.NETHER) rush += 0.5F;
            if (player.level().dimension() == Level.END) rush += 1.0F;
            if (player.getInventory().contains(Items.ENDER_EYE.getDefaultInstance())
                    || player.getInventory().contains(Items.BLAZE_ROD.getDefaultInstance())) rush += 0.3F;
        } else {
            long elapsed = server.overworld().getGameTime() - data.manhuntStart;
            if (!server.overworld().isDay()) rush += 0.4F;
            if (elapsed >= (data.manhuntDays - 1) * 24000L) rush += 0.6F;
        }
        float[] b = new float[Strategy.values().length];
        b[Strategy.RUSH.ordinal()] = rush;
        b[Strategy.STALK.ordinal()] = -rush;
        return b;
    }

    public static void titleAll(MinecraftServer server, Component title, Component subtitle) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) title(p, title, subtitle);
    }

    public static void title(ServerPlayer p, Component title, Component subtitle) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 20));
        p.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
        p.connection.send(new ClientboundSetTitleTextPacket(title));
    }
}
