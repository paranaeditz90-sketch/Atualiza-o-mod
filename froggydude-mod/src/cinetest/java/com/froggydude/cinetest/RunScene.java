/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.cinetest;

import com.froggydude.crossover.Lookout3DCompat;
import com.froggydude.crossover.speedrun.LookoutRunner;
import com.froggydude.entity.CutsceneCamera;
import com.froggydude.init.ModEntityTypes;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;

/**
 * TESTE (src/cinetest, fora do jar; -PcineTest -PcineScene=lookoutRun -PlookoutJar=...): o Lookout3D jogando como
 * jogador (crossover.speedrun.LookoutRunner) num mundo normal. Ele nasce perto de uma árvore, começa a jogar e a câmera vai
 * atrás dele (sem entrar em bloco). A cada 5 s o log diz o que ele pensa, onde está e o que tem; -PrunMobs=ticks solta
 * um creeper e um zumbi perto dele nessa hora (o teste do "viu creeper"); -PrunShield=true dá um escudo pra ele.
 */
public final class RunScene {

    private static final int LENGTH = Integer.getInteger("froggydude.runTicks", 20 * 240);
    private static final int MOBS_AT = Integer.getInteger("froggydude.runMobs", -1);
    /** -PrunPose=true: só as poses (bater, agachar, escudo) com a câmera girando em volta, sem jogar. */
    private static final boolean POSE = Boolean.getBoolean("froggydude.runPose");
    /**
     * -PrunSenses=true: o teste dos sentidos (v0.7.108): uma vaca do lado, um zumbi atrás dele (geme), um creeper que
     * chega quieto por trás e um esqueleto de lado; na tela, o que ele está vendo, ouvindo e lembrando.
     */
    private static final boolean SENSES = Boolean.getBoolean("froggydude.runSenses");
    /** -PrunHud=true: a tela com o que ele pensa/planeja/vê/ouve/lembra, sem soltar os bichos do teste dos sentidos. */
    private static final boolean HUD = SENSES || Boolean.getBoolean("froggydude.runHud");
    /** O que ele percebe, pra tela (escrito no servidor, lido no cliente). */
    private static volatile String[] hud = new String[0];

    private static boolean on;
    private static int t;
    /** O corpo (o id muda quando ele atravessa o portal: o jogo recria o corpo do outro lado; o UUID fica). */
    private static volatile int bodyId = -1;
    @Nullable
    private static java.util.UUID bodyUuid;
    /** -PrunUntil=N: o teste acaba quando ele termina a etapa N (1 ferro, 2 portal, 3 fortaleza e blaze). */
    private static final int UNTIL = Integer.getInteger("froggydude.runUntil", 2);
    /**
     * -PrunNether=D: o teste da etapa 3: ele começa no Nether (com o que teria no fim da etapa 2) a uns D blocos da
     * fortaleza. A câmera vai de criativo invisível (a gaiola do blaze só solta blaze com um jogador perto, e o
     * espectador não conta) e os monstros nascem (os blazes da fortaleza).
     */
    private static final int NETHER = Integer.getInteger("froggydude.runNether", -1);
    /**
     * -PrunWarped=D: o teste da etapa 4 (as pérolas): ele começa no Nether a uns D blocos da floresta distorcida mais
     * perto, com o que teria no fim da etapa 3 (as varas de blaze) e um pouco de comida.
     */
    private static final int WARPED = Integer.getInteger("froggydude.runWarped", -1);
    /** -PrunDragon=true: a etapa 6: ele chega no End, na plataforma, com as 5 camas e o que tinha na corrida inteira. */
    private static final boolean DRAGON = Boolean.getBoolean("froggydude.runDragon");
    @Nullable
    private static BlockPos netherSpot;
    private static int doneAt = -1;
    @Nullable
    private static CutsceneCamera cam;
    @Nullable
    private static Vec3 camPos;

    private RunScene() {
    }

    public static void start(Minecraft mc) {
        on = true;
        t = 0;
        LookoutRunner.verbose = true;
        LookoutRunner.longStride = !Boolean.getBoolean("froggydude.runNoStride");
        // -PrunFull: a corrida inteira, do zero, num mundo de verdade (monstro nascendo, o dia passando, começando de manhã)
        boolean full = Boolean.getBoolean("froggydude.runFull");
        if (FILM) {
            cmd(mc, "gamemode survival");
            cmd(mc, "gamerule doMobSpawning true");
            cmd(mc, "gamerule doDaylightCycle true");
            cmd(mc, "time set 0");
            mc.options.hideGui = false;
            return;
        }
        if (NETHER >= 0 || WARPED >= 0 || DRAGON || full) {
            cmd(mc, "gamemode creative");
            cmd(mc, "effect give @s minecraft:invisibility infinite 0 true");
            cmd(mc, "effect give @s minecraft:night_vision infinite 0 true"); // (o vídeo do túnel saía preto)
            cmd(mc, "gamerule doMobSpawning true");
            // a câmera de criativo tem corpo: sem isto ela empurrava ele no poço estreito (20 s travado na superfície)
            cmd(mc, "team add camera");
            cmd(mc, "team modify camera collisionRule never");
            cmd(mc, "team join camera @s");
            if (full) {
                cmd(mc, "time set 0");
                cmd(mc, "gamerule doDaylightCycle true");
            }
        } else {
            cmd(mc, "gamemode spectator");
        }
        com.froggydude.client.cutscene.HuntCamera.on = Integer.getInteger("froggydude.runFroggy", 0) > 0;
        mc.options.hideGui = !HUD; // com a tela do teste, mostra o que ele percebe (o resto da tela some)
    }

    /** Um tick do cliente; true = acabou. */
    public static boolean tick(Minecraft mc) {
        if (!on || mc.player == null) return false;
        t++;
        MinecraftServer server = mc.getSingleplayerServer();
        if (server == null) return false;
        // atravessando pro Nether (e na volta) o cliente perde a visão noturna, e o servidor acha que ele ainda tem: o vídeo
        // da corrida inteira saiu preto dali em diante
        if (!FILM && t > 100 && t % 40 == 0 && (NETHER >= 0 || WARPED >= 0 || DRAGON || Boolean.getBoolean("froggydude.runFull"))
                && !mc.player.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION)) {
            cmd(mc, "effect clear @s minecraft:night_vision");
            cmd(mc, "effect give @s minecraft:night_vision infinite 0 true");
        }
        if (FILM && t == 40 + LENGTH - 60) cmd(mc, "froggydude lookout filmar"); // para: a volta
        if (FILM && t == 40 + LENGTH - 20) server.execute(() -> filmCheck(server, "depois"));
        if (t == 40) server.execute(() -> {
            if (DRAGON) toEnd(server);
            else if (NETHER >= 0 || WARPED >= 0) toNether(server);
            else spawn(server);
        });
        if (Boolean.getBoolean("froggydude.runGunNow") && t % 100 == 0) server.execute(com.froggydude.crossover.LookoutHunt::gunNow);
        if (t == 80 && (NETHER >= 0 || WARPED >= 0)) server.execute(() -> spawnNether(server));
        if (DRAGON && t == 120) server.execute(() -> spawnEnd(server));
        if (MOBS_AT > 0 && t == MOBS_AT) server.execute(() -> mobs(server));
        if (SENSES && (t == 200 || t == 300 || t == 320 || t == 650 || t == 1000)) {
            int step = t;
            server.execute(() -> sensesStep(server, step));
        }
        if (t > 40 + LENGTH || (doneAt > 0 && t > doneAt + 140 && !SENSES) || (POSE && t > (Boolean.getBoolean("froggydude.runGun") ? 330 : 340))) {
            on = false;
            if (mc.getCameraEntity() == cam) mc.setCameraEntity(mc.player);
            cam = null;
            return true;
        }
        return false;
    }

    private static void filmCheck(MinecraftServer server, String when) {
        ServerPlayer p = server.getPlayerList().getPlayers().get(0);
        System.out.println("[FILM] " + when + ": " + p.gameMode.getGameModeForPlayer().getName() + " em " + p.blockPosition().toShortString() + " "
                + p.level().dimension().location() + " voando=" + p.getAbilities().flying + " visao=" + p.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION));
    }

    private static void spawn(MinecraftServer server) {
        ServerLevel lv = server.overworld();
        ServerPlayer p = server.getPlayerList().getPlayers().get(0);
        Mob body = Lookout3DCompat.create(lv);
        if (body == null) {
            CineTest.markPublic("sem o lookout3d");
            return;
        }
        BlockPos tree = findTree(lv, p.blockPosition());
        BlockPos center = tree != null ? tree : p.blockPosition();
        // um lugar livre longe da árvore (fora da copa: no meio das folhas ele nasce preso; longe: ele tem que achar a
        // árvore e correr até ela, o teste do "corre pulando")
        boolean placed = false;
        for (int r = Integer.getInteger("froggydude.runFar", 6); r < 40 && !placed; r++) {
            for (int a = 0; a < 16 && !placed; a++) {
                double ang = a * Math.PI / 8D;
                int x = center.getX() + (int) Math.round(Math.cos(ang) * r), z = center.getZ() + (int) Math.round(Math.sin(ang) * r);
                int y = lv.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                if (y != lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z)) continue;
                if (!lv.getBlockState(new BlockPos(x, y - 1, z)).getFluidState().isEmpty()) continue;
                float yaw = (float) (Mth.atan2(center.getZ() - z, center.getX() - x) * Mth.RAD_TO_DEG) - 90F;
                body.moveTo(x + 0.5D, y, z + 0.5D, yaw + 70F, 0F); // de lado pra árvore: ele tem que olhar em volta
                placed = lv.noCollision(body);
            }
        }
        // -PrunAt=x,z: começa nesse lugar (repetir um teste no mesmo ponto: o mundo nasce sempre igual, o jogador não)
        String at = System.getProperty("froggydude.runAt", "");
        if (!at.isEmpty()) { // x,z (no chão de cima) ou x,y,z (num lugar exato: a caverna do teste do portal)
            String[] xz = at.split(",");
            int x = Integer.parseInt(xz[0].trim()), z = Integer.parseInt(xz[xz.length - 1].trim());
            for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) lv.getChunk((x >> 4) + i, (z >> 4) + j); // longe do começo: gera antes (a altura vinha -64 e ele caía no vazio)
            int y = xz.length >= 3 ? Integer.parseInt(xz[1].trim()) : lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            float yaw = (float) (Mth.atan2(center.getZ() - z, center.getX() - x) * Mth.RAD_TO_DEG) - 90F;
            body.moveTo(x + 0.5D, y, z + 0.5D, yaw + 70F, 0F);
            p.teleportTo(lv, x + 0.5D, y + 3D, z + 0.5D, p.getYRot(), p.getXRot());
        }
        BlockPos near = END >= 0 && at.isEmpty() ? nearStronghold(lv, p.blockPosition()) : null;
        if (near != null) {
            body.moveTo(near.getX() + 0.5D, near.getY(), near.getZ() + 0.5D, 0F, 0F);
            p.teleportTo(lv, near.getX() + 0.5D, near.getY() + 3D, near.getZ() + 0.5D, p.getYRot(), p.getXRot());
        }
        if (Boolean.getBoolean("froggydude.runGun")) { // um chao de deserto vermelho no alto, como no video
            net.minecraft.core.BlockPos c = new net.minecraft.core.BlockPos(body.getBlockX(), 180, body.getBlockZ());
            var rr = net.minecraft.util.RandomSource.create(7L);
            for (int x = -22; x <= 22; x++) for (int z = -22; z <= 22; z++) {
                if (x * x + z * z > 22 * 22) continue;
                int h = x * x + z * z > 13 * 13 ? (int) ((Math.sqrt(x * x + z * z) - 13D) * 0.55D) : 0;
                for (int y = 0; y <= h; y++) lv.setBlock(c.offset(x, y - 1, z), (h > 0 && y == h && (x + z) % 5 != 0 ? net.minecraft.world.level.block.Blocks.SMOOTH_SANDSTONE : net.minecraft.world.level.block.Blocks.ORANGE_TERRACOTTA).defaultBlockState(), 2);
                if (h == 0 && x * x + z * z > 40 && rr.nextInt(26) == 0) {
                    lv.setBlock(c.offset(x, 0, z), net.minecraft.world.level.block.Blocks.DEAD_BUSH.defaultBlockState(), 2);
                }
            }
            float turned = Float.parseFloat(System.getProperty("froggydude.gunYaw", "0"));
            body.moveTo(c.getX() + 0.5D, c.getY(), c.getZ() - 10.5D, turned, 0F);
            body.setYBodyRot(turned);
            body.setYHeadRot(turned);
            com.froggydude.crossover.LookoutHeld.arm(body, true);
            var f = ModEntityTypes.FROGGYDUDE.get().create(lv);
            com.froggydude.world.FroggyWorldData.get(server).introDone = true;
            f.moveTo(c.getX() + 0.5D, c.getY(), c.getZ() - 5.7D, 180F, 0F);
            f.finalizeSpawn(lv, lv.getCurrentDifficultyAt(c), net.minecraft.world.entity.MobSpawnType.COMMAND, null, null);
            f.setPersistenceRequired();
            f.setNoAi(true);
            lv.addFreshEntity(f);
            gunFrog = f.getUUID();
            p.teleportTo(lv, c.getX() + 0.5D, c.getY() + 3D, c.getZ() + 0.5D, 0F, 0F);
            lv.setDayTime(3000L);
        }
        body.setPersistenceRequired();
        lv.addFreshEntity(body);
        bodyId = body.getId();
        bodyUuid = body.getUUID();
        if (POSE) {
            body.setNoAi(true);
            body.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE_PICKAXE));
            body.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SHIELD));
            System.out.println("[RUN-STAT] poses: bater 60-140, agachar 140-185, escudo 200-290");
            return;
        }
        LookoutRunner.start(body);
        LookoutRunner r = LookoutRunner.of(body);
        if (r != null && Boolean.getBoolean("froggydude.runShield")) r.give(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SHIELD));
        if (r != null && Boolean.getBoolean("froggydude.runKit")) kit(r);
        if (r != null && Boolean.getBoolean("froggydude.runSmelt")) smeltKit(r);
        if (r != null && (END >= 0 || Boolean.getBoolean("froggydude.runBeds"))) bedsKit(r);
        if (r != null && END >= 0) {
            if (!WORN) r.give(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COBBLESTONE, 20));
            r.give(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK, WORN ? 1 : 3));
            for (int i = 0; i < 5; i++) r.give(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WHITE_BED));
            r.testDoneUpTo(5);
        }
        if (FILM) {
            filmCheck(server, "antes");
            server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), "froggydude lookout filmar");
            filmCheck(server, "filmando");
        }
        // -PrunFroggy=N: o FroggyDude caça ele (a primeira onda depois de N ticks)
        int hunt = Integer.getInteger("froggydude.runFroggy", 0);
        if (hunt > 0) com.froggydude.crossover.LookoutHunt.start(body, hunt);
        System.out.println("[RUN-STAT] começou em " + body.blockPosition().toShortString() + " árvore=" + (tree == null ? "-" : tree.toShortString()));
    }

    /**
     * -PrunKit: o que ele tem no fim da etapa 1 (pra testar a do portal sem esperar 8 min): as ferramentas, o escudo, um
     * balde, as 4 barras de ferro que sobram (o segundo balde e o isqueiro), a mesa, a fornalha, pedra e madeira.
     */
    /**
     * -PrunSmelt: o ferro todo minerado e ainda por fundir (o teste da fornalha: enquanto o ferro funde ele vai buscar o
     * sílex e cava em volta, em vez de ficar 2 min parado olhando o fogo).
     */
    private static void smeltKit(LookoutRunner r) {
        net.minecraft.world.item.Item[] one = {net.minecraft.world.item.Items.STONE_PICKAXE, net.minecraft.world.item.Items.STONE_SWORD,
                net.minecraft.world.item.Items.CRAFTING_TABLE, net.minecraft.world.item.Items.FURNACE, net.minecraft.world.item.Items.WOODEN_PICKAXE};
        for (net.minecraft.world.item.Item it : one) r.give(new net.minecraft.world.item.ItemStack(it));
        r.give(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.RAW_IRON, 13));
        r.give(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL, 2));
        r.give(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COBBLESTONE, WORN ? 1 : 10));
        r.give(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.OAK_PLANKS, 10));
        r.give(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK, 6));
        System.out.println("[RUN-STAT] kit da fornalha: " + r.inventory());
    }

    /** -PrunEnd=D: a etapa 5: ele começa a uns D blocos da fortaleza do End, com os 14 olhos e as 5 camas. */
    private static final int END = Integer.getInteger("froggydude.runEnd", -1);
    private static final boolean WORN = Boolean.getBoolean("froggydude.runWorn");
    /** -PrunFilm=true: grava pelo comando de verdade (/froggydude lookout filmar), com o jogador no sobrevivência; no fim, para e confere a volta. */
    private static final boolean FILM = Boolean.getBoolean("froggydude.runFilm");

    /** Um chão seco a uns END blocos da fortaleza do End (null = não achou). */
    @Nullable
    private static BlockPos nearStronghold(ServerLevel lv, BlockPos from) {
        BlockPos st = lv.findNearestMapStructure(net.minecraft.tags.StructureTags.EYE_OF_ENDER_LOCATED, from, 100, false);
        if (st == null) return null;
        for (int a = 0; a < 16; a++) {
            double ang = a * Math.PI / 8D;
            int x = st.getX() + (int) Math.round(Math.cos(ang) * END), z = st.getZ() + (int) Math.round(Math.sin(ang) * END);
            lv.getChunk(x >> 4, z >> 4);
            int y = lv.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            if (y == lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) && lv.getBlockState(new BlockPos(x, y - 1, z)).getFluidState().isEmpty()) {
                for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) lv.getChunk((x >> 4) + i, (z >> 4) + j);
                System.out.println("[RUN-STAT] fortaleza do End em " + st.toShortString() + "; começo em " + x + "," + y + "," + z);
                return new BlockPos(x, y, z);
            }
        }
        return null;
    }

    /**
     * -PrunBeds: de volta do Nether com os 14 olhos (o fim da etapa 4 até a volta): o teste das camas (as ovelhas, a lã em
     * dobro, as tábuas e a mesa).
     */
    private static void bedsKit(LookoutRunner r) {
        // (-PrunWorn=true: só com a de madeira, 1 graveto e quase sem pedra, como ele voltou na corrida inteira de 22/12)
        net.minecraft.world.item.Item[] one = {net.minecraft.world.item.Items.STONE_SWORD, net.minecraft.world.item.Items.SHIELD,
                WORN ? net.minecraft.world.item.Items.WOODEN_PICKAXE : net.minecraft.world.item.Items.STONE_PICKAXE, net.minecraft.world.item.Items.FLINT_AND_STEEL,
                net.minecraft.world.item.Items.BUCKET, net.minecraft.world.item.Items.BUCKET, net.minecraft.world.item.Items.CRAFTING_TABLE};
        for (net.minecraft.world.item.Item it : one) r.give(new net.minecraft.world.item.ItemStack(it));
        r.give(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ENDER_EYE, 14));
        r.give(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BREAD, 4));
        r.give(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COBBLESTONE, 10));
        r.testDoneUpTo(4);
        System.out.println("[RUN-STAT] kit da volta do Nether (12 olhos): " + r.inventory());
    }

    private static void kit(LookoutRunner r) {
        net.minecraft.world.item.Item[] one = {net.minecraft.world.item.Items.STONE_PICKAXE, net.minecraft.world.item.Items.STONE_SWORD,
                net.minecraft.world.item.Items.IRON_PICKAXE, net.minecraft.world.item.Items.IRON_SWORD, net.minecraft.world.item.Items.SHIELD,
                net.minecraft.world.item.Items.BUCKET, net.minecraft.world.item.Items.CRAFTING_TABLE, net.minecraft.world.item.Items.FURNACE,
                net.minecraft.world.item.Items.WOODEN_PICKAXE};
        for (net.minecraft.world.item.Item it : one) r.give(new net.minecraft.world.item.ItemStack(it));
        r.give(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 4));
        r.give(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COBBLESTONE, 24));
        r.give(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.OAK_PLANKS, 8));
        r.give(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK, 4));
        System.out.println("[RUN-STAT] kit da etapa 1: " + r.inventory());
    }

    /**
     * O teste da etapa 3: acha a fortaleza do Nether (a mais perto do 0,0), escolhe um lugar seguro a uns NETHER blocos
     * dela (do lado do 0,0: como quem chega pelo portal) e leva a câmera pra lá (o corpo nasce depois, com o mundo já
     * carregado em volta).
     */
    private static void toNether(MinecraftServer server) {
        ServerLevel nl = server.getLevel(net.minecraft.world.level.Level.NETHER);
        ServerPlayer p = server.getPlayerList().getPlayers().get(0);
        if (nl == null) return;
        var holder = nl.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                .getHolder(net.minecraft.world.level.levelgen.structure.BuiltinStructures.FORTRESS);
        var found = holder.isEmpty() ? null : nl.getChunkSource().getGenerator().findNearestMapStructure(nl,
                net.minecraft.core.HolderSet.direct(holder.get()), new BlockPos(0, 64, 0), 6, false);
        if (found == null) {
            CineTest.markPublic("sem fortaleza");
            return;
        }
        BlockPos fort = found.getFirst().offset(8, 0, 8);
        if (WARPED >= 0) { // o teste das pérolas: perto da floresta distorcida (no lugar da fortaleza)
            var forest = nl.findClosestBiome3d(h -> h.is(net.minecraft.world.level.biome.Biomes.WARPED_FOREST), BlockPos.ZERO.atY(64),
                    1500, 32, 64);
            if (forest == null) {
                CineTest.markPublic("sem floresta distorcida");
                return;
            }
            fort = forest.getFirst();
            System.out.println("[RUN-STAT] floresta distorcida em " + fort.toShortString());
        }
        // TESTE: as peças da fortaleza (onde ficam as pontes e a gaiola do blaze: MonsterThrone), pra ler o log
        var start = nl.getChunk(found.getFirst().getX() >> 4, found.getFirst().getZ() >> 4).getStartForStructure(found.getSecond().value());
        if (start != null) {
            StringBuilder sb = new StringBuilder();
            for (var piece : start.getPieces()) {
                String n = piece.getClass().getSimpleName();
                if (n.contains("Throne") || n.contains("Bridge") || n.contains("Start") || n.contains("Room")) {
                    var bb = piece.getBoundingBox();
                    sb.append(' ').append(n).append('[').append(bb.minX()).append(',').append(bb.minY()).append(',').append(bb.minZ())
                            .append("..").append(bb.maxX()).append(',').append(bb.maxY()).append(',').append(bb.maxZ()).append(']');
                }
            }
            System.out.println("[RUN-STAT] peças da fortaleza (" + start.getPieces().size() + "):" + sb);
        }
        Vec3 dir = new Vec3(-fort.getX(), 0D, -fort.getZ());
        dir = dir.lengthSqr() < 1D ? new Vec3(1D, 0D, 0D) : dir.normalize();
        int dist = WARPED >= 0 ? WARPED : NETHER;
        int tx = fort.getX() + (int) Math.round(dir.x * dist), tz = fort.getZ() + (int) Math.round(dir.z * dist);
        // -PrunNetherAt=x,y,z: começa num lugar exato (perto da gaiola do blaze: o teste da luta sem a caminhada)
        String at = System.getProperty("froggydude.runNetherAt", "");
        if (!at.isEmpty()) {
            String[] c = at.split(",");
            netherSpot = new BlockPos(Integer.parseInt(c[0].trim()), Integer.parseInt(c[1].trim()), Integer.parseInt(c[2].trim()));
            nl.getChunk(netherSpot.getX() >> 4, netherSpot.getZ() >> 4);
        } else {
            netherSpot = safeNetherSpot(nl, tx, tz);
        }
        System.out.println("[RUN-STAT] fortaleza em " + fort.getX() + "," + fort.getZ() + "; começo em "
                + (netherSpot == null ? "lugar nenhum" : netherSpot.toShortString()));
        if (netherSpot == null) {
            CineTest.markPublic("sem lugar no Nether");
            return;
        }
        p.teleportTo(nl, netherSpot.getX() + 0.5D, netherSpot.getY() + 5D, netherSpot.getZ() + 0.5D, p.getYRot(), p.getXRot());
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        p.setNoGravity(true); // a câmera de criativo esbarra nele: fica parada lá em cima (não cai nele nem empurra)
    }

    private static void toEnd(MinecraftServer server) {
        ServerLevel end = server.getLevel(net.minecraft.world.level.Level.END);
        if (end == null) return;
        ServerLevel.makeObsidianPlatform(end);
        ServerPlayer p = server.getPlayerList().getPlayers().get(0);
        p.teleportTo(end, 100.5D, 55D, 0.5D, 90F, 20F);
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        p.setNoGravity(true);
    }

    private static void spawnEnd(MinecraftServer server) {
        ServerLevel end = server.getLevel(net.minecraft.world.level.Level.END);
        Mob body = end == null ? null : Lookout3DCompat.create(end);
        if (body == null) {
            CineTest.markPublic("sem o lookout3d");
            return;
        }
        body.moveTo(100.5D, 49D, 0.5D, 90F, 0F);
        body.setPersistenceRequired();
        end.addFreshEntity(body);
        bodyId = body.getId();
        bodyUuid = body.getUUID();
        LookoutRunner.start(body);
        LookoutRunner r = LookoutRunner.of(body);
        if (r == null) return;
        // o que ele levava na corrida inteira que chegou no End (22/12)
        net.minecraft.world.item.Item[] one = {net.minecraft.world.item.Items.STONE_SWORD, net.minecraft.world.item.Items.SHIELD,
                net.minecraft.world.item.Items.STONE_PICKAXE, net.minecraft.world.item.Items.CRAFTING_TABLE, net.minecraft.world.item.Items.WATER_BUCKET};
        for (net.minecraft.world.item.Item it : one) r.give(new net.minecraft.world.item.ItemStack(it));
        r.give(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COBBLESTONE, 53));
        r.give(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COBBLED_DEEPSLATE, 29));
        for (int i = 0; i < Integer.getInteger("froggydude.runDragonBeds", 5); i++) r.give(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WHITE_BED));
        r.testDoneUpTo(6);
        ServerPlayer p = server.getPlayerList().getPlayers().get(0);
        if (FILM) server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), "froggydude lookout filmar");
        int hunt = Integer.getInteger("froggydude.runFroggy", 0);
        if (hunt > 0) com.froggydude.crossover.LookoutHunt.start(body, hunt);
        System.out.println("[RUN-STAT] no End com " + r.inventory());
    }

    /** Ele nasce no lugar escolhido, com o que teria no fim da etapa 2, e começa a jogar. */
    private static void spawnNether(MinecraftServer server) {
        ServerLevel nl = server.getLevel(net.minecraft.world.level.Level.NETHER);
        if (nl == null || netherSpot == null) return;
        Mob body = Lookout3DCompat.create(nl);
        if (body == null) {
            CineTest.markPublic("sem o lookout3d");
            return;
        }
        BlockPos at = netherSpot;
        if (WARPED >= 0) { // a etapa 4 volta pelo portal por onde chegou: ele começa em cima de um aceso, como quem chegou
            var made = nl.getPortalForcer().createPortal(netherSpot, net.minecraft.core.Direction.Axis.X);
            if (made.isPresent()) at = made.get().minCorner;
            body.setPortalCooldown(); // (como quem chega: senão o portal leva ele de volta na hora)
        }
        body.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, 37F, 0F);
        body.setPersistenceRequired();
        nl.addFreshEntity(body);
        bodyId = body.getId();
        bodyUuid = body.getUUID();
        LookoutRunner.start(body);
        LookoutRunner r = LookoutRunner.of(body);
        if (r != null) {
            // (0.7.111: o speedrunner não faz picareta nem espada de ferro) a espada é a de pedra, como na corrida de verdade
            net.minecraft.world.item.Item[] one = {net.minecraft.world.item.Items.STONE_SWORD,
                    net.minecraft.world.item.Items.SHIELD, net.minecraft.world.item.Items.STONE_PICKAXE,
                    net.minecraft.world.item.Items.FLINT_AND_STEEL, net.minecraft.world.item.Items.BUCKET,
                    net.minecraft.world.item.Items.BUCKET, net.minecraft.world.item.Items.CRAFTING_TABLE};
            for (net.minecraft.world.item.Item it : one) r.give(new net.minecraft.world.item.ItemStack(it));
            r.give(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COBBLESTONE, System.getProperty("froggydude.runBack", "").isEmpty() ? 10 : 3));
            if (WARPED >= 0) { // o fim da etapa 3: as varas (e a fortaleza achada) e a comida que ele juntou no caminho
                r.give(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BLAZE_ROD, 7));
                r.give(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COOKED_PORKCHOP, 3));
                r.give(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BREAD, 4));
                r.testDoneUpTo(4);
                // -PrunLostPortal: já com os 12 olhos; 1 = não sabe por qual portal chegou (o mundo salvo numa versão antiga);
                // 2 = o portal dele apagou (o ghast): tem que achar ou acender de novo
                int lost = Integer.getInteger("froggydude.runLostPortal", 0);
                if (lost > 0) r.give(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ENDER_EYE, 14));
                if (lost != 1) r.testArrivedBy(body.blockPosition());
                // -PrunBack=x,y,z,tijolos: longe do portal, com 5 netherracks e esses tijolos (a volta que travou em 22/12)
                String back = System.getProperty("froggydude.runBack", "");
                if (!back.isEmpty()) {
                    String[] c = back.split(",");
                    int[] v = new int[4];
                    for (int i = 0; i < 4; i++) v[i] = Integer.parseInt(c[i].trim());
                    r.give(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERRACK, 5));
                    if (v[3] > 0) r.give(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHER_BRICKS, v[3]));
                    nl.getChunk(v[0] >> 4, v[2] >> 4);
                    body.moveTo(v[0] + 0.5D, v[1], v[2] + 0.5D, 37F, 0F);
                    System.out.println("[RUN-STAT] volta: portal em " + at.toShortString() + ", ele em " + body.blockPosition().toShortString());
                }
                if (lost == 2) {
                    for (BlockPos q : BlockPos.betweenClosed(at.offset(-3, -1, -3), at.offset(3, 4, 3))) {
                        if (nl.getBlockState(q).is(net.minecraft.world.level.block.Blocks.NETHER_PORTAL)) nl.removeBlock(q, false);
                    }
                }
            }
            // (o que sobrou na corrida inteira: 3 gravetos; sem eles não tem outra picareta)
            r.give(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK, 3));
            System.out.println("[RUN-STAT] no Nether com o kit da etapa " + (WARPED >= 0 ? 3 : 2) + ": " + r.inventory());
        }
        System.out.println("[RUN-STAT] começou no Nether em " + body.blockPosition().toShortString());
    }

    /** Um chão firme com 2 blocos livres em cima e sem lava em volta, perto de (x, z), entre as alturas 33 e 100. */
    @Nullable
    private static BlockPos safeNetherSpot(ServerLevel nl, int x0, int z0) {
        for (int r = 0; r <= 40; r += 4) {
            int n = r == 0 ? 1 : 12;
            for (int a = 0; a < n; a++) {
                double ang = a * Math.PI * 2D / n;
                int x = x0 + (int) Math.round(Math.cos(ang) * r), z = z0 + (int) Math.round(Math.sin(ang) * r);
                nl.getChunk(x >> 4, z >> 4); // gera o pedaço (o teste pode esperar)
                for (int y = 90; y >= 33; y--) {
                    BlockPos f = new BlockPos(x, y, z);
                    var floor = nl.getBlockState(f.below());
                    if (!floor.isSolidRender(nl, f.below()) || floor.is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK)) continue;
                    if (!nl.getBlockState(f).isAir() || !nl.getBlockState(f.above()).isAir()) continue;
                    boolean lava = false;
                    for (BlockPos q : BlockPos.betweenClosed(f.offset(-3, -2, -3), f.offset(3, 2, 3))) {
                        if (nl.getFluidState(q).is(net.minecraft.tags.FluidTags.LAVA)) {
                            lava = true;
                            break;
                        }
                    }
                    if (!lava) return f;
                }
            }
        }
        return null;
    }

    /** O corpo, em qualquer dimensão (depois do portal ele é outra entidade, com o mesmo UUID). */
    @Nullable
    private static Mob findBody(MinecraftServer server) {
        if (bodyUuid == null) return null;
        for (ServerLevel lv : server.getAllLevels()) {
            if (lv.getEntity(bodyUuid) instanceof Mob m && m.isAlive()) {
                if (m.getId() != bodyId) {
                    bodyId = m.getId();
                    System.out.println("[RUN-STAT] o corpo agora está em " + lv.dimension().location() + " " + m.blockPosition().toShortString());
                }
                return m;
            }
        }
        return null;
    }

    /** A árvore mais perto (um tronco na superfície) até ~40 blocos. */
    @Nullable
    private static BlockPos findTree(ServerLevel lv, BlockPos from) {
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (int dx = -40; dx <= 40; dx += 2) {
            for (int dz = -40; dz <= 40; dz += 2) {
                int x = from.getX() + dx, z = from.getZ() + dz;
                int top = lv.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                for (int y = top; y > top - 10; y--) {
                    BlockPos q = new BlockPos(x, y, z);
                    if (!lv.getBlockState(q).is(BlockTags.LOGS)) continue;
                    double d = from.distSqr(q);
                    if (d < bestD && d > 9D * 9D) {
                        bestD = d;
                        best = q;
                    }
                    break;
                }
            }
        }
        return best;
    }

    private static void mobs(MinecraftServer server) {
        ServerLevel lv = server.overworld();
        if (!(lv.getEntity(bodyId) instanceof Mob body)) return;
        Vec3 look = body.getLookAngle().multiply(1D, 0D, 1D).normalize();
        spawnMob(lv, EntityType.CREEPER, body.position().add(look.scale(8D)));
        spawnMob(lv, EntityType.ZOMBIE, body.position().add(look.yRot(1.6F).scale(9D)));
        System.out.println("[RUN-STAT] soltei um creeper e um zumbi perto dele");
    }

    private static int groanId = -1;

    /** Os testes dos sentidos, um de cada vez (as posições são em volta de onde ele está e pra onde o corpo vira). */
    private static void sensesStep(MinecraftServer server, int step) {
        ServerLevel lv = server.overworld();
        if (!(lv.getEntity(bodyId) instanceof Mob body)) return;
        float r = body.yBodyRot * Mth.DEG_TO_RAD;
        Vec3 fwd = new Vec3(-Mth.sin(r), 0D, Mth.cos(r)), left = new Vec3(Mth.cos(r), 0D, Mth.sin(r));
        switch (step) {
            case 200 -> {
                spawnMob(lv, EntityType.COW, body.position().add(left.scale(7D)));
                System.out.println("[RUN-STAT] teste: uma vaca à esquerda dele");
            }
            case 300 -> {
                Mob z = spawnMob(lv, EntityType.ZOMBIE, body.position().add(fwd.scale(-9D)));
                if (z != null) groanId = z.getId();
                System.out.println("[RUN-STAT] teste: um zumbi ATRÁS dele (ele não vê); vai gemer daqui a 1 s");
            }
            case 320 -> {
                if (lv.getEntity(groanId) instanceof Mob z) z.playAmbientSound();
                System.out.println("[RUN-STAT] teste: o zumbi gemeu");
            }
            case 650 -> {
                spawnMob(lv, EntityType.CREEPER, body.position().add(fwd.scale(-6D)));
                System.out.println("[RUN-STAT] teste: um creeper chegando quieto por trás");
            }
            default -> {
                spawnMob(lv, EntityType.SKELETON, body.position().add(left.scale(-14D)));
                System.out.println("[RUN-STAT] teste: um esqueleto à direita, a 14 blocos");
            }
        }
    }

    @Nullable
    private static Mob spawnMob(ServerLevel lv, EntityType<? extends Mob> type, Vec3 at) {
        Mob m = type.create(lv);
        if (m == null) return null;
        int y = lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(at.x), Mth.floor(at.z));
        m.moveTo(at.x, y, at.z, 0F, 0F);
        m.finalizeSpawn(lv, lv.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.COMMAND, null, null);
        m.setPersistenceRequired();
        // de dia zumbi e esqueleto pegam fogo: um capacete de couro (o teste é do Lookout3D, não do sol)
        if (type == EntityType.ZOMBIE || type == EntityType.SKELETON) m.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LEATHER_HELMET));
        lv.addFreshEntity(m);
        return m;
    }

    @Mod.EventBusSubscriber(modid = ModEntityTypes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class Server {
        /** O jogador (espectador) acompanha de longe, pros pedaços do mundo carregarem; e o log a cada 5 s. */
        /** A câmera de criativo não pega nada do chão (ela roubava os olhos do Ender que caíam perto dele). */
        @SubscribeEvent
        public static void onPickup(net.minecraftforge.event.entity.player.EntityItemPickupEvent event) {
            if (on) event.setCanceled(true);
        }

        @SubscribeEvent
        public static void onServerTick(TickEvent.ServerTickEvent event) {
            if (!on || event.phase != TickEvent.Phase.END || bodyId < 0) return;
            MinecraftServer server = event.getServer();
            Mob body = findBody(server);
            if (body == null) return;
            ServerPlayer p = server.getPlayerList().getPlayers().isEmpty() ? null : server.getPlayerList().getPlayers().get(0);
            // o espectador vai junto (pro Nether também: lá a câmera precisa do mundo carregado em volta dele)
            // (no criativo a câmera tem corpo: fica 5 blocos acima dele e só vai junto quando ele se afasta 10)
            if (!FILM && p != null && p.isCreative()) p.blocksBuilding = false; // a câmera no poço não deixava ele pôr o bloco da torre
            double far = p != null && p.isCreative() ? 10D : 6D;
            if (!FILM && p != null && (p.level() != body.level() || (server.getTickCount() % 40 == 0 && p.distanceToSqr(body) > far * far))) {
                p.teleportTo((ServerLevel) body.level(), body.getX(), body.getY() + (p.isCreative() ? 5D : 3D), body.getZ(), p.getYRot(), p.getXRot());
                if (p.isCreative()) { // a câmera de criativo (o teste do Nether) fica voando
                    p.getAbilities().flying = true;
                    p.onUpdateAbilities();
                }
            }
            if (POSE) {
                pose(body);
                return;
            }
            int life = Integer.getInteger("froggydude.runDragonLife", 0); // o fim da luta sem a luta inteira
            if (life > 0 && server.getTickCount() % 20 == 0 && body.level() instanceof ServerLevel e) {
                for (var dr : e.getDragons()) if (dr.getHealth() > life) dr.setHealth(life);
            }
            LookoutRunner r = LookoutRunner.of(body);
            if (HUD && r != null && server.getTickCount() % 5 == 0) {
                hud = new String[] {"PENSA: " + r.thought(), "PLANO: " + r.planText(), "VÊ: " + r.seen(), "OUVE: " + r.heard(),
                        "LEMBRA: " + r.remembers(), "CORPO: " + r.bodyStatus()};
            }
            if (server.getTickCount() % 100 == 0 && r != null) {
                System.out.printf("[RUN-STAT] t=%d %s vida=%.0f tick=%.1fms mudos=%d | %s%n", t, body.blockPosition().toShortString(),
                        body.getHealth(), server.getAverageTickTime(), LookoutRunner.voicesMuted, r.describe());
                if (server.getTickCount() % 500 == 0) System.out.println("[RUN-STAT] " + r.stillSummary());
            }
            if (doneAt < 0 && r != null && r.stage() > UNTIL) {
                doneAt = t;
                CineTest.markPublic("fase pronta");
                System.out.println("[RUN-STAT] etapa " + UNTIL + " pronta em t=" + t + " | " + r.describe());
            }
        }
    }

    /** As poses, uma de cada vez: quebrando (o braço batendo sem parar), agachado pondo bloco, escudo levantado. */
    @Nullable
    private static java.util.UUID gunFrog;
    /** O tick do teste em que a cena da escopeta começa. */
    static final int GUN_AT = 80;

    private static void pose(Mob body) {
        if (Boolean.getBoolean("froggydude.runGun")) {
            body.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, net.minecraft.world.item.ItemStack.EMPTY);
            body.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, net.minecraft.world.item.ItemStack.EMPTY);
            if (gunFrog != null && ((ServerLevel) body.level()).getEntity(gunFrog) instanceof com.froggydude.entity.FroggydudeEntity f) {
                if (t >= GUN_AT) {
                    gunFrog = null;
                    f.setNoAi(false);
                    System.out.println("[ARMA] começou: " + com.froggydude.crossover.LookoutHeld.start((ServerLevel) body.level(), f, body,
                            com.froggydude.crossover.LookoutHeld.SHOTGUN, body.position()));
                }
            }
            return;
        }
        if (t >= 60 && t < 140) body.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        if (t == 140) body.setShiftKeyDown(true);
        if (t == 158) body.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        if (t == 185) body.setShiftKeyDown(false);
        if (t == 200 && !body.isUsingItem()) body.startUsingItem(net.minecraft.world.InteractionHand.OFF_HAND);
        if (t >= 200 && t < 290) { // defendendo andando pra trás e pra frente (o balanço da caminhada não pode entortar o escudo)
            if (body.isNoAi()) body.setNoAi(false);
            body.getMoveControl().strafe(t < 245 ? -0.5F : 0.5F, 0F);
        }
        if (t == 290) {
            if (body.isUsingItem()) body.stopUsingItem();
            body.setNoAi(true);
        }
    }

    @Mod.EventBusSubscriber(modid = ModEntityTypes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class Hud {
        private static final int[] COLORS = {0xFFFFFF, 0xFFB26B, 0x9CFF9C, 0xFFE066, 0x9CD8FF};

        /** Tira tudo da tela do jogo (barra, mira, chat) durante o teste dos sentidos. */
        /** Na caverna a câmera do teste (o jogador) fica com a cabeça na pedra e o jogo tapava a tela inteira. */
        @SubscribeEvent
        public static void onBlockOverlay(net.minecraftforge.client.event.RenderBlockScreenEffectEvent event) {
            if (on) event.setCanceled(true);
        }

        @SubscribeEvent
        public static void onOverlay(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre event) {
            if (on && HUD) event.setCanceled(true);
        }

        /** Sem a plaquinha com o nome em cima dele (a tela do teste já diz quem é). */
        @SubscribeEvent
        public static void onNameTag(net.minecraftforge.client.event.RenderNameTagEvent event) {
            if (on && HUD) event.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
        }

        /** O que ele está pensando, vendo, ouvindo e lembrando, no canto da tela (letra grande: o LM vê no celular). */
        @SubscribeEvent
        public static void onHud(net.minecraftforge.client.event.RenderGuiEvent.Post event) {
            if (!on || !HUD) return;
            Minecraft mc = Minecraft.getInstance();
            var g = event.getGuiGraphics();
            var font = mc.font;
            float sc = 1.35F;
            int max = (int) ((event.getWindow().getGuiScaledWidth() - 10) / sc);
            g.pose().pushPose();
            g.pose().scale(sc, sc, 1F);
            int y = 4;
            String[] lines = hud;
            for (int i = 0; i < lines.length; i++) {
                String line = lines[i];
                if (line == null || line.isEmpty()) continue;
                for (var part : font.split(net.minecraft.network.chat.Component.literal(line), max)) {
                    g.fill(2, y - 2, 6 + font.width(part), y + 9, 0xA0000000);
                    g.drawString(font, part, 4, y, COLORS[i % COLORS.length], false);
                    y += 11;
                }
                y += 2;
            }
            g.pose().popPose();
        }
    }

    @Mod.EventBusSubscriber(modid = ModEntityTypes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class Camera {
        /** Distância e ângulos que a câmera testa em volta dele (0 = atrás, 35 = atrás à direita; inclinação pra cima). */
        private static final double DIST = 5.0D;
        private static final boolean GUN = Boolean.getBoolean("froggydude.runGun");
        private static final float[] OFFS = {35F, -35F, 0F, 70F, -70F, 110F, -110F, 150F, -150F, 180F};
        private static final float[] PITCHES = {14F, 34F, 54F};
        private static float baseYaw, off = 35F, wantOff = 35F, pitch = 14F, wantPitch = 14F;
        private static int frame;
        private static boolean leavesSeeThrough;
        /** Os dois da briga (null = só ele) e a distância da câmera até o meio deles. */
        @Nullable
        private static Vec3 duelA, duelB;
        private static double duelDist;

        /** Desconto do ângulo que não mostra os dois (um tronco na frente) ou que fica colado num deles (0 = mostra bem). */
        private static double hidden(Minecraft mc, Vec3 aim, Vec3 dir) {
            if (duelA == null || duelB == null) return 0D;
            Vec3 c = aim.add(dir.scale(Math.max(0.3D, Math.min(duelDist, free(mc, aim, aim.add(dir.scale(duelDist))) - 0.35D))));
            double bad = 0D;
            for (Vec3 who : new Vec3[] {duelA, duelB}) {
                double far = c.distanceTo(who);
                if (free(mc, c, who) < far - 0.3D) bad += 4D;
                if (far < 2.2D) bad += 3D;
            }
            return bad;
        }

        /**
         * Em volta dele, um pouco acima, sem entrar em bloco nem no corpo dele: a cada 5 quadros testa uns ângulos
         * (atrás, de lado, na frente, por cima, mais inclinado no túnel da escada) e vai devagar pro que vê mais longe;
         * troca só se o novo for bem melhor, pra não ficar pulando; se a câmera já está quase dentro do corpo, troca na
         * hora.
         */
        @SubscribeEvent
        public static void onRenderTick(TickEvent.RenderTickEvent event) {
            if (!on || FILM || event.phase != TickEvent.Phase.START) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || mc.player == null) return;
            Entity target = mc.level.getEntity(bodyId);
            if (target == null) return;
            float partial = event.renderTickTime;
            for (var e : mc.level.getEntitiesOfClass(com.froggydude.entity.FroggydudeEntity.class, target.getBoundingBox().inflate(30D))) {
                if (e.heldMove() != com.froggydude.crossover.LookoutHeld.SHOTGUN || t == lastYawT || t % 4 != 0 || !(target instanceof net.minecraft.world.entity.LivingEntity le)) continue;
                lastYawT = t;
                double dx = e.getX() - le.getX(), dz = e.getZ() - le.getZ();
                System.out.printf("[ARMA] c=%.0f certo=%.0f giro=%.0f corpo=%.0f cabeca=%.0f longe=%.1f%n", e.heldTime(partial), Mth.wrapDegrees(Mth.atan2(dz, dx) * Mth.RAD_TO_DEG - 90D),
                        Mth.wrapDegrees(le.getYRot()), Mth.wrapDegrees(le.yBodyRot), Mth.wrapDegrees(le.yHeadRot), Math.sqrt(dx * dx + dz * dz));
            }
            Vec3 at = target.getPosition(partial);
            float bodyYaw = target instanceof net.minecraft.world.entity.LivingEntity le
                    ? Mth.rotLerp(partial, le.yBodyRotO, le.yBodyRot) : target.getYRot();
            Vec3 aim = at.add(0D, 1.3D, 0D);
            if (camPos == null) baseYaw = bodyYaw;
            // a caçada: com o sapo perto, a câmera fica do lado contrário dele (o Lookout3D na frente, o sapo vindo atrás);
            // colados, de lado, com os dois no quadro
            Entity frog = null;
            double frogD = com.froggydude.client.cutscene.HuntCamera.on ? 36D : 20D;
            for (Entity e : mc.level.getEntitiesOfClass(com.froggydude.entity.FroggydudeEntity.class, target.getBoundingBox().inflate(frogD))) {
                if (e.distanceTo(target) < frogD) {
                    frog = e;
                    frogD = e.distanceTo(target);
                }
            }
            // a caçada com a câmera de vídeo (corta sozinha); sem plano bom, a de sempre
            if (frog instanceof com.froggydude.entity.FroggydudeEntity fd && target instanceof net.minecraft.world.entity.LivingEntity tl
                    && com.froggydude.client.cutscene.HuntCamera.on) {
                if (cam == null || cam.level() != mc.level) {
                    cam = new CutsceneCamera(ModEntityTypes.CUTSCENE_CAMERA.get(), mc.level);
                    cam.setId(-91_7996);
                }
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                if (com.froggydude.client.cutscene.HuntCamera.frame(mc, cam, tl, fd, partial)) {
                    camPos = null; // na volta, a câmera de sempre começa do lugar certo
                    return;
                }
                if (frogD > 20D) frog = null; // longe ou escondido: segue só o Lookout3D
            }
            double more = 0D;
            duelA = duelB = null;
            if (frog != null) {
                Vec3 fp = frog.getPosition(partial);
                float toFrog = (float) (Mth.atan2(fp.z - at.z, fp.x - at.x) * Mth.RAD_TO_DEG) - 90F;
                baseYaw = Mth.rotLerp(0.08F, baseYaw, frogD < 6.5D ? toFrog + 90F : toFrog);
                aim = aim.lerp(fp.add(0D, 1.0D, 0D), frogD < 6.5D ? 0.5D : 0.25D);
                more = Math.min(4D, frogD * 0.3D);
                if (frogD < 9D) { // se pegando: só vale o ângulo de onde se veem os dois
                    duelA = at.add(0D, 1.1D, 0D);
                    duelB = fp.add(0D, 1.0D, 0D);
                    duelDist = DIST + more;
                }
            } else {
                baseYaw = Mth.rotLerp(0.05F, baseYaw, bodyYaw);
            }
            if (POSE) { // girando devagar em volta, de perto
                off = wantOff = t < 200 ? 90F + t * 1.2F : 150F; // no escudo: parada, de frente-esquerda
                pitch = wantPitch = 10F;
                baseYaw = bodyYaw;
            }
            if (GUN && gunCamera(mc, target, partial)) return;
            double curFree = free(mc, aim, aim.add(dir(baseYaw + off, pitch).scale(DIST)));
            boolean cramped = curFree < 1.6D;
            if (!POSE && (frame++ % 5 == 0 || cramped)) {
                double cur = score(mc, aim, baseYaw, wantOff, wantPitch);
                float bo = wantOff, bp = wantPitch;
                double bs = cur;
                for (float pp : PITCHES) {
                    for (float o : OFFS) {
                        double sc = score(mc, aim, baseYaw, o, pp);
                        if (sc > bs) {
                            bs = sc;
                            bo = o;
                            bp = pp;
                        }
                    }
                }
                // tudo tapado (no meio da copa, cortando o tronco): olha por entre as folhas (o teste grava com folhas
                // transparentes), melhor que de dentro da cabeça dele
                if (bs < 2.0D) {
                    leavesSeeThrough = true;
                    for (float pp : PITCHES) {
                        for (float o : OFFS) {
                            double sc = score(mc, aim, baseYaw, o, pp);
                            if (sc > bs) {
                                bs = sc;
                                bo = o;
                                bp = pp;
                            }
                        }
                    }
                    if (bs < 2.0D) leavesSeeThrough = false;
                } else {
                    leavesSeeThrough = false;
                }
                if (bs > cur + 0.6D || (cramped && bs > cur)) {
                    wantOff = bo;
                    wantPitch = bp;
                    if (cramped) { // quase dentro do corpo: pula direto pro ângulo bom
                        off = bo;
                        pitch = bp;
                    }
                }
            }
            off += Mth.clamp(Mth.wrapDegrees(wantOff - off), -3F, 3F);
            pitch += Mth.clamp(wantPitch - pitch, -2F, 2F);
            Vec3 dir = dir(baseYaw + off, pitch);
            double free = free(mc, aim, aim.add(dir.scale(DIST + more)));
            Vec3 want = aim.add(dir.scale(Math.max(0.3D, Math.min(POSE ? (GUN ? 1.95D : 3.2D) : DIST + more, free - 0.35D))));
            boolean closer = camPos != null && want.distanceTo(aim) < camPos.distanceTo(aim) - 0.2D;
            camPos = camPos == null || GUN || closer || camPos.distanceTo(want) > 24D ? want : camPos.lerp(want, 0.15D);
            if (cam == null || cam.level() != mc.level) {
                cam = new CutsceneCamera(ModEntityTypes.CUTSCENE_CAMERA.get(), mc.level);
                cam.setId(-91_7996);
            }
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            Vec3 d = aim.subtract(camPos);
            float cy = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90F;
            float cp = (float) -(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG);
            cam.setPos(camPos.x, camPos.y - cam.getEyeHeight(), camPos.z);
            cam.xo = cam.xOld = cam.getX();
            cam.yo = cam.yOld = cam.getY();
            cam.zo = cam.zOld = cam.getZ();
            cam.setYRot(cy);
            cam.setXRot(cp);
            cam.yRotO = cy;
            cam.xRotO = cp;
            if (mc.getCameraEntity() != cam) mc.setCameraEntity(cam);
        }

        private static int frogId = -1;
        private static float gunT0 = Float.NaN;
        private static int lastYawT;
        private static Vec3 look;

        /** Os planos da prévia da escopeta: {de onde, pra onde} (x = lado, y = altura, z = pra frente do Lookout3D, a partir dele). */
        private static boolean gunCamera(Minecraft mc, Entity l, float partial) {
            com.froggydude.entity.FroggydudeEntity f = null;
            for (var e : mc.level.getEntitiesOfClass(com.froggydude.entity.FroggydudeEntity.class, l.getBoundingBox().inflate(40D))) f = e;
            if (f == null) return false;
            float c = f.heldMove() == com.froggydude.crossover.LookoutHeld.SHOTGUN ? f.heldTime(partial) : Float.NaN;
            if (!Float.isNaN(c)) gunT0 = mc.level.getGameTime() + partial - c;
            c = Float.isNaN(gunT0) ? t + partial - GUN_AT : mc.level.getGameTime() + partial - gunT0;
            Vec3 o = new Vec3(l.getX(), 180D, Mth.floor(l.getZ()) + 0.5D), fp = f.getPosition(partial);
            if (t != lastYawT && t % 6 == 0 && l instanceof net.minecraft.world.entity.LivingEntity le) {
                lastYawT = t;
                System.out.printf("[ARMA] c=%.0f giro=%.0f corpo=%.0f cabeca=%.0f (certo 0)%n", c, le.getYRot(), le.yBodyRot, le.yHeadRot);
            }
            Vec3 from, to;
            double fov = 0D;
            if (c < 13F) { // sacando: de frente-esquerda dele, chegando
                from = o.add(1.9D, 1.6D, 1.6D - 0.01D * c);
                to = o.add(0D, 1.35D, 0D);
            } else if (c < 47F) { // os três tiros: de lado, os dois no quadro
                from = o.add(5.4D, 1.9D, 1.6D);
                to = o.add(0D, 2.35D, 2.7D);
            } else if (c < 60F) { // girando a arma: de perto, como no vídeo de referência
                from = o.add(1.75D, 1.75D, 1.75D);
                to = o.add(-0.1D, 1.45D, 0.35D);
            } else if (c < 88F) { // o bote e o tiro: por trás do ombro dele, e o sapo voando pra longe
                from = o.add(-1.7D, 2.0D, -2.6D);
                to = o.add(0D, 1.3D, 3D);
                Vec3 want = fp.add(0D, 0.8D, 0D);
                to = to.lerp(want, Mth.clamp((c - 80F) / 5F, 0F, 0.75F));
            } else if (c < 104F) { // engatilha: de perto, do lado da arma
                from = o.add(-2.2D, 1.7D, 1.7D);
                to = o.add(0D, 1.35D, 0D);
            } else { // o sapo caído na frente, ele guardando a arma lá atrás
                from = fp.add(1.6D, 0.9D, 3.4D);
                to = fp.add(0D, 0.45D, 0D).lerp(o.add(0D, 1.2D, 0D), 0.25D);
            }
            if (cam == null || cam.level() != mc.level) {
                cam = new CutsceneCamera(ModEntityTypes.CUTSCENE_CAMERA.get(), mc.level);
                cam.setId(-91_7996);
            }
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            Vec3 d = to.subtract(from);
            float cy = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90F, cp = (float) -(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG);
            for (int s : com.froggydude.crossover.LookoutHeld.impacts(com.froggydude.crossover.LookoutHeld.SHOTGUN)) { // o tranco do tiro na câmera
                float k = c - s;
                if (k >= 0F && k < 6F) cp += (1F - k / 6F) * 1.6F * Mth.sin(k * 2.6F);
            }
            cam.setPos(from.x, from.y - cam.getEyeHeight(), from.z);
            cam.xo = cam.xOld = cam.getX();
            cam.yo = cam.yOld = cam.getY();
            cam.zo = cam.zOld = cam.getZ();
            cam.setYRot(cy);
            cam.setXRot(cp);
            cam.yRotO = cy;
            cam.xRotO = cp;
            if (mc.getCameraEntity() != cam) mc.setCameraEntity(cam);
            return true;
        }

        /** Pra onde a câmera sai dele: atrás do corpo (yaw do corpo + o ângulo), inclinada pra cima p graus. */
        private static Vec3 dir(float yaw, float p) {
            float r = yaw * Mth.DEG_TO_RAD, e = p * Mth.DEG_TO_RAD;
            return new Vec3(Mth.sin(r) * Mth.cos(e), Mth.sin(e), -Mth.cos(r) * Mth.cos(e));
        }

        /** Quanto dá pra afastar sem bater; perto demais (dentro do corpo) é o pior; prefere atrás à direita e baixa. */
        private static double score(Minecraft mc, Vec3 aim, float yaw, float o, float p) {
            double free = Math.min(DIST, free(mc, aim, aim.add(dir(yaw + o, p).scale(DIST))));
            return free - (free < 2.4D ? 3D : 0D) - Math.abs(Mth.wrapDegrees(o - 35F)) * 0.006D - (p - 14F) * 0.012D
                    - hidden(mc, aim, dir(yaw + o, p));
        }

        /** Até onde o raio vai sem bater em bloco (folha conta, menos quando tudo em volta é folha). */
        private static double free(Minecraft mc, Vec3 from, Vec3 to) {
            var hit = mc.level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player) {
                @Override
                public net.minecraft.world.phys.shapes.VoxelShape getBlockShape(net.minecraft.world.level.block.state.BlockState st,
                        net.minecraft.world.level.BlockGetter lv, BlockPos pos) {
                    return leavesSeeThrough && st.is(BlockTags.LEAVES) ? net.minecraft.world.phys.shapes.Shapes.empty()
                            : super.getBlockShape(st, lv, pos);
                }
            });
            return hit.getType() == HitResult.Type.MISS ? from.distanceTo(to) : from.distanceTo(hit.getLocation());
        }
    }

    private static void cmd(Minecraft mc, String c) {
        if (mc.player != null) mc.player.connection.sendCommand(c);
    }
}
