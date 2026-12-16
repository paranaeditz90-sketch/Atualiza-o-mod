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

    private static boolean on;
    private static int t;
    private static int bodyId = -1;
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
        cmd(mc, "gamemode spectator");
        mc.options.hideGui = true;
    }

    /** Um tick do cliente; true = acabou. */
    public static boolean tick(Minecraft mc) {
        if (!on || mc.player == null) return false;
        t++;
        MinecraftServer server = mc.getSingleplayerServer();
        if (server == null) return false;
        if (t == 40) server.execute(() -> spawn(server));
        if (MOBS_AT > 0 && t == MOBS_AT) server.execute(() -> mobs(server));
        if (t > 40 + LENGTH || (doneAt > 0 && t > doneAt + 140) || (POSE && t > 340)) {
            on = false;
            if (mc.getCameraEntity() == cam) mc.setCameraEntity(mc.player);
            cam = null;
            return true;
        }
        return false;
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
        body.setPersistenceRequired();
        lv.addFreshEntity(body);
        bodyId = body.getId();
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
        System.out.println("[RUN-STAT] começou em " + body.blockPosition().toShortString() + " árvore=" + (tree == null ? "-" : tree.toShortString()));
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

    private static void spawnMob(ServerLevel lv, EntityType<? extends Mob> type, Vec3 at) {
        Mob m = type.create(lv);
        if (m == null) return;
        int y = lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(at.x), Mth.floor(at.z));
        m.moveTo(at.x, y, at.z, 0F, 0F);
        m.finalizeSpawn(lv, lv.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.COMMAND, null, null);
        m.setPersistenceRequired();
        // de dia o zumbi pega fogo: um capacete de couro (o teste é do Lookout3D, não do sol)
        if (type == EntityType.ZOMBIE) m.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LEATHER_HELMET));
        lv.addFreshEntity(m);
    }

    @Mod.EventBusSubscriber(modid = ModEntityTypes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class Server {
        /** O jogador (espectador) acompanha de longe, pros pedaços do mundo carregarem; e o log a cada 5 s. */
        @SubscribeEvent
        public static void onServerTick(TickEvent.ServerTickEvent event) {
            if (!on || event.phase != TickEvent.Phase.END || bodyId < 0) return;
            MinecraftServer server = event.getServer();
            if (!(server.overworld().getEntity(bodyId) instanceof Mob body)) return;
            ServerPlayer p = server.getPlayerList().getPlayers().isEmpty() ? null : server.getPlayerList().getPlayers().get(0);
            if (p != null && server.getTickCount() % 40 == 0 && p.distanceToSqr(body) > 36D) {
                p.teleportTo(server.overworld(), body.getX(), body.getY() + 3D, body.getZ(), p.getYRot(), p.getXRot());
            }
            if (POSE) {
                pose(body);
                return;
            }
            LookoutRunner r = LookoutRunner.of(body);
            if (server.getTickCount() % 100 == 0 && r != null) {
                System.out.printf("[RUN-STAT] t=%d %s vida=%.0f tick=%.1fms | %s%n", t, body.blockPosition().toShortString(),
                        body.getHealth(), server.getAverageTickTime(), r.describe());
            }
            if (doneAt < 0 && r != null && r.thought().startsWith("fase 1 pronta")) {
                doneAt = t;
                CineTest.markPublic("fase 1 pronta");
            }
        }
    }

    /** As poses, uma de cada vez: quebrando (o braço batendo sem parar), agachado pondo bloco, escudo levantado. */
    private static void pose(Mob body) {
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
    public static final class Camera {
        /** Distância e ângulos que a câmera testa em volta dele (0 = atrás, 35 = atrás à direita; inclinação pra cima). */
        private static final double DIST = 5.0D;
        private static final float[] OFFS = {35F, -35F, 0F, 70F, -70F, 110F, -110F, 150F, -150F, 180F};
        private static final float[] PITCHES = {14F, 34F, 54F};
        private static float baseYaw, off = 35F, wantOff = 35F, pitch = 14F, wantPitch = 14F;
        private static int frame;
        private static boolean leavesSeeThrough;

        /**
         * Em volta dele, um pouco acima, sem entrar em bloco nem no corpo dele: a cada 5 quadros testa uns ângulos
         * (atrás, de lado, na frente, por cima, mais inclinado no túnel da escada) e vai devagar pro que vê mais longe;
         * troca só se o novo for bem melhor, pra não ficar pulando; se a câmera já está quase dentro do corpo, troca na
         * hora.
         */
        @SubscribeEvent
        public static void onRenderTick(TickEvent.RenderTickEvent event) {
            if (!on || event.phase != TickEvent.Phase.START) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || mc.player == null) return;
            Entity target = mc.level.getEntity(bodyId);
            if (target == null) return;
            float partial = event.renderTickTime;
            Vec3 at = target.getPosition(partial);
            float bodyYaw = target instanceof net.minecraft.world.entity.LivingEntity le
                    ? Mth.rotLerp(partial, le.yBodyRotO, le.yBodyRot) : target.getYRot();
            Vec3 aim = at.add(0D, 1.3D, 0D);
            if (camPos == null) baseYaw = bodyYaw;
            baseYaw = Mth.rotLerp(0.05F, baseYaw, bodyYaw);
            if (POSE) { // girando devagar em volta, de perto
                off = wantOff = t < 200 ? 90F + t * 1.2F : 150F; // no escudo: parada, de frente-esquerda
                pitch = wantPitch = 10F;
                baseYaw = bodyYaw;
            }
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
            double free = free(mc, aim, aim.add(dir.scale(DIST)));
            Vec3 want = aim.add(dir.scale(Math.max(0.3D, Math.min(POSE ? 3.2D : DIST, free - 0.35D))));
            boolean closer = camPos != null && want.distanceTo(aim) < camPos.distanceTo(aim) - 0.2D;
            camPos = camPos == null || closer || camPos.distanceTo(want) > 24D ? want : camPos.lerp(want, 0.15D);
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

        /** Pra onde a câmera sai dele: atrás do corpo (yaw do corpo + o ângulo), inclinada pra cima p graus. */
        private static Vec3 dir(float yaw, float p) {
            float r = yaw * Mth.DEG_TO_RAD, e = p * Mth.DEG_TO_RAD;
            return new Vec3(Mth.sin(r) * Mth.cos(e), Mth.sin(e), -Mth.cos(r) * Mth.cos(e));
        }

        /** Quanto dá pra afastar sem bater; perto demais (dentro do corpo) é o pior; prefere atrás à direita e baixa. */
        private static double score(Minecraft mc, Vec3 aim, float yaw, float o, float p) {
            double free = Math.min(DIST, free(mc, aim, aim.add(dir(yaw + o, p).scale(DIST))));
            return free - (free < 2.4D ? 3D : 0D) - Math.abs(Mth.wrapDegrees(o - 35F)) * 0.006D - (p - 14F) * 0.012D;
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
