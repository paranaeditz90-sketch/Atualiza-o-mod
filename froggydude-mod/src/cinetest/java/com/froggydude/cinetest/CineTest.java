/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.cinetest;

import com.froggydude.client.screen.GoreScreens;
import com.froggydude.client.screen.GoreWarningScreen;
import com.froggydude.config.GoreLevel;
import com.froggydude.crossover.Lookout3DCompat;
import com.froggydude.crossover.LookoutDuel;
import com.froggydude.init.ModEntityTypes;
import com.froggydude.world.AntiCheat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * SÓ PRA GRAVAR O VÍDEO DE TESTE (workflow video-duelo.yml, ./gradlew runClient -PcineTest). Fica em src/cinetest,
 * fora do jar do mod: o jar de release não tem esta classe nem o boneco.
 *
 * Da tela inicial: cria um mundo plano no criativo (com as trapaças liberadas, senão o anti-trapaça mata), deixa meio-dia
 * sem mobs, põe um husk chamado "LookOut3D" no lugar do caçador (o mod dele não está aqui), roda
 * /froggydude vs lookout3d, espera a cena acabar e fecha o jogo. Marca no run/cinetest-marks.txt quando o comando saiu
 * e quando a cena acabou (o workflow corta o vídeo por essas marcas).
 */
@Mod.EventBusSubscriber(modid = ModEntityTypes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class CineTest {

    private static final boolean ON = Boolean.getBoolean("froggydude.cineTest");
    private static final String WORLD = "cinetest";
    /** (v0.7.105) Outra cena em vez do duelo (-PcineScene=lookoutMoves: os golpes do LookOut3D num jogador). */
    private static final String SCENE = System.getProperty("froggydude.cineScene", "");
    private static final int TIMEOUT = SCENE.isEmpty() ? 20 * 240
            : Math.max(20 * 600, Integer.getInteger("froggydude.runTicks", 0) + 20 * 150); // a partida longa do Lookout3D

    private static int stage;
    private static int ticks;
    private static int total;

    private CineTest() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (!ON || event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        ticks++;
        if (++total > TIMEOUT && stage < 9) {
            mark("timeout stage=" + stage);
            stage = 9;
            mc.stop();
            return;
        }
        if (total % 20 == 0 && stage >= 2) {
            // quadros por segundo de verdade (o vídeo travado: medir onde pesa)
            System.out.println("[CINETEST] fps=" + mc.getFps() + " etapa=" + stage + " " + mc.fpsString);
        }
        if (total % 100 == 0) {
            System.out.println("[CINETEST] etapa " + stage + ", tela: " + (mc.screen == null ? "nenhuma" : mc.screen.getClass().getName()));
        }
        switch (stage) {
            case 0 -> { // tela inicial: cria o mundo
                if (mc.screen instanceof GoreWarningScreen) { // o aviso de gore da primeira vez: fica no padrão (forte)
                    GoreScreens.apply(GoreLevel.HEAVY);
                    mc.setScreen(new TitleScreen());
                    ticks = 0;
                    return;
                }
                if (!(mc.screen instanceof TitleScreen) || ticks < 60) return;
                Lookout3DCompat.standIn("boneco-de-teste", level -> {
                    Husk h = new Husk(EntityType.HUSK, level) {
                        @Override
                        public SpawnGroupData finalizeSpawn(ServerLevelAccessor l, DifficultyInstance d, MobSpawnType t,
                                                            @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
                            return data; // sem filhote nem item aleatório
                        }
                    };
                    h.setCustomName(Component.literal("LookOut3D (boneco)"));
                    h.setCustomNameVisible(true);
                    return h;
                });
                AntiCheat.choose(true);
                mark("criando o mundo");
                mc.createWorldOpenFlows().createFreshLevel(WORLD,
                        new LevelSettings(WORLD, GameType.CREATIVE, false, Difficulty.EASY, true, new GameRules(),
                                WorldDataConfiguration.DEFAULT),
                        // (etapa 3 do Lookout3D) a fortaleza do Nether precisa das estruturas ligadas; os outros testes ficam
                        // como sempre foram (sem estruturas: o mesmo mundo dos testes de antes)
                        new WorldOptions(20261212L, "lookoutRun".equals(SCENE) && Integer.getInteger("froggydude.runUntil", 2) >= 3, false),
                        ra -> ra.registryOrThrow(Registries.WORLD_PRESET)
                                .getHolderOrThrow("lookoutRun".equals(SCENE) ? WorldPresets.NORMAL : WorldPresets.FLAT).value()
                                .createWorldDimensions());
                next();
            }
            case 1 -> { // dentro do mundo: arruma o dia
                if (mc.level == null || mc.player == null || mc.screen != null) return;
                if (ticks < 60) return;
                cmd(mc, "gamerule sendCommandFeedback false");
                cmd(mc, "time set 6000");
                cmd(mc, "gamerule doDaylightCycle false");
                cmd(mc, "gamerule doMobSpawning false");
                cmd(mc, "weather clear");
                next();
            }
            case 2 -> { // espera o chat sumir e os pedaços carregarem
                if (ticks < 260) return;
                mc.player.setYRot(0F);
                mc.player.setXRot(0F);
                mark("comando");
                if (!SCENE.isEmpty()) {
                    if ("froggyHeld".equals(SCENE)) HeldScene.start(mc);
                    else if ("lookoutRun".equals(SCENE)) RunScene.start(mc);
                    else MovesScene.start(mc);
                    stage = 5;
                    ticks = 0;
                    return;
                }
                cmd(mc, "froggydude vs lookout3d");
                next();
            }
            case 5 -> { // a outra cena (MovesScene)
                boolean done = "froggyHeld".equals(SCENE) ? HeldScene.tick(mc)
                        : "lookoutRun".equals(SCENE) ? RunScene.tick(mc) : MovesScene.tick(mc);
                if (!done) return;
                mark("fim");
                stage = 4;
                ticks = 0;
            }
            case 3 -> { // a cena rodando
                if (ticks < 60 || LookoutDuel.running()) return;
                mark("fim");
                next();
            }
            case 4 -> {
                if (ticks < 40) return;
                stage = 9;
                mark("fechando");
                mc.stop();
            }
            default -> {
            }
        }
    }

    private static void next() {
        stage++;
        ticks = 0;
    }

    private static void cmd(Minecraft mc, String c) {
        if (mc.player != null) mc.player.connection.sendCommand(c);
    }

    static void markPublic(String what) {
        mark(what);
    }

    private static void mark(String what) {
        String line = what + " " + System.currentTimeMillis() + "\n";
        System.out.println("[CINETEST] " + line.trim());
        try {
            Files.writeString(Path.of("cinetest-marks.txt"), line, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.out.println("[CINETEST] não deu pra escrever a marca: " + e);
        }
    }
}
