/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.cinetest;

import com.froggydude.entity.CutsceneCamera;
import com.froggydude.init.ModEntityTypes;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;

/**
 * SÓ PRA GRAVAR REFERÊNCIA (-PcineScene=lookoutMoves; fora do jar do mod). O teste de animação que o LM pediu (13/12):
 * antes da caçada, ver como cada golpe do LookOut3D fica num JOGADOR, pra depois o FroggyDude fazer igual quando for
 * ele a vítima. Chama o mod dele, aparece com o /lookout3d summon e roda /lookout3d attack &lt;golpe&gt; um por um, a
 * cada 10 s, com uma câmera parada de lado (os dois no quadro). Morreu: renasce e segue. Marca cada golpe no
 * run/cinetest-marks.txt.
 */
@Mod.EventBusSubscriber(modid = ModEntityTypes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
final class MovesScene {

    static final String[] LOOKOUT_MOVES = System.getProperty("froggydude.cineMoves",
            "punch,grab,slam,powerhold,clash,swing,barrage,stomp,disarm,jump,laugh,behead,split_middle,split_waist,finish")
            .split(",");
    /**
     * (-PcineScene=froggyMoves) Ao contrário: o FroggyDude fazendo os golpes dele num jogador (a referência do teste
     * "você versa": marreta, língua, mordida), cada um com um sapo novo que só faz aquele golpe (DebugAttack).
     */
    private static final boolean FROGGY = "froggyMoves".equals(System.getProperty("froggydude.cineScene", ""));
    /** Câmera mais perto (-PcineClose): pra ver a pose de quem apanha. */
    private static final boolean CLOSE = Boolean.getBoolean("froggydude.cineClose");
    @Nullable
    private static java.io.PrintWriter log;
    @Nullable
    private static String current;
    @Nullable
    private static java.io.PrintWriter poseLog;
    /** Tick do cliente em que o golpe atual começou (pro tempo do log de pose). */
    private static long moveStart;
    private static final int EVERY = 200;

    private static boolean on;
    private static int t;
    private static int next;
    @Nullable
    private static CutsceneCamera cam;
    @Nullable
    private static Vec3 camPos;

    private MovesScene() {
    }

    static void start(Minecraft mc) {
        on = true;
        t = 0;
        next = 0;
        cmd(mc, "gamemode survival");
        buffs(mc);
        cmd(mc, "kill @e[type=froggydude:froggydude]");
        if (FROGGY) cmd(mc, "kill @e[type=lookout3d:lookout3d]");
        else cmd(mc, "lookout3d summon");
        mc.options.hideGui = true;
        try {
            log = new java.io.PrintWriter(java.nio.file.Files.newBufferedWriter(java.nio.file.Path.of("cinetest-pos.csv")));
            log.println("t,golpe,frente,lado,altura,yaw_rel,pitch,lookout_yaw,ato,etapa,atoTicks,rate,grind,hits");
            poseLog = new java.io.PrintWriter(java.nio.file.Files.newBufferedWriter(java.nio.file.Path.of("cinetest-pose.csv")));
            poseLog.println("t,golpe,ato,etapa,preso,tx,ty,tz,qx,qy,qz,qw,ldx,ldy,ldz,lyaw,pyaw,"
                    + "head_x,head_y,head_z,body_x,body_y,body_z,rarm_x,rarm_y,rarm_z,larm_x,larm_y,larm_z,"
                    + "rleg_x,rleg_y,rleg_z,lleg_x,lleg_y,lleg_z,rarm_px,rarm_py,rarm_pz,body_px,body_py,body_pz");
        } catch (java.io.IOException e) {
            log = null;
        }
    }

    private static void buffs(Minecraft mc) {
        cmd(mc, "effect give @s minecraft:resistance 100000 4 true");
        cmd(mc, "effect give @s minecraft:regeneration 100000 4 true");
        cmd(mc, "effect give @s minecraft:saturation 100000 4 true");
    }

    /** Um tick do roteiro; true = acabou. */
    static boolean tick(Minecraft mc) {
        if (!on || mc.player == null) return false;
        t++;
        if (mc.screen instanceof DeathScreen || mc.player.isDeadOrDying()) {
            if (t % 20 == 0) {
                mc.player.respawn();
                mc.setScreen(null);
                CineTest.markPublic("renasceu");
            }
            return false;
        }
        logPos(mc);
        noLookoutCamera();
        if (t % 100 == 50) {
            if (!FROGGY) cmd(mc, "kill @e[type=froggydude:froggydude]");
            buffs(mc);
        }
        if (t >= 60 && (t - 60) % (FROGGY ? 300 : EVERY) == 0) {
            if (next >= LOOKOUT_MOVES.length) {
                on = false;
                stopCamera(mc);
                if (log != null) log.close();
                if (poseLog != null) poseLog.close();
                poseLog = null;
                return true;
            }
            String move = LOOKOUT_MOVES[next++];
            current = move;
            moveStart = mc.level == null ? 0L : mc.level.getGameTime();
            if (FROGGY) {
                // um sapo novo a 5 blocos que só faz este golpe (o mesmo teste das NOTES: {DebugAttack:...})
                String kind = switch (move) {
                    case "smash", "marreta" -> "SMASH";
                    case "tongue", "lingua" -> "TONGUE_CAPTURE";
                    default -> "BITE";
                };
                cmd(mc, "kill @e[type=froggydude:froggydude]");
                cmd(mc, "summon froggydude:froggydude ~5 ~ ~ {DebugAttack:\"" + kind + "\"}");
                CineTest.markPublic("golpe " + move);
                return false;
            }
            // o mod dele pode ter tirado o caçador (depois de matar): chama de novo antes do golpe
            if (lookout(mc) == null) cmd(mc, "lookout3d summon");
            CineTest.markPublic("golpe " + move);
            cmd(mc, "lookout3d attack " + move);
        }
        return false;
    }

    /**
     * (-PcineNoCam) A câmera de cinema do mod dele toma a tela quando o jogador é pego (o pin vira 1ª pessoa): pra
     * gravar a referência de lado, desliga a dele a cada tick (Director.reset, público).
     */
    private static void noLookoutCamera() {
        if (!Boolean.getBoolean("froggydude.cineNoCam")) return;
        try {
            Class.forName("com.pkfl.lookout3d.client.cinema.Director").getMethod("reset").invoke(null);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            // sem o mod dele
        }
    }

    /** Onde o jogador está em relação ao Lookout3D (na frente dele, ao lado, a altura), a cada tick. */
    private static void logPos(Minecraft mc) {
        Entity l = lookout(mc);
        if (log == null || l == null || mc.player == null || current == null) return;
        float ly = l.getYRot();
        double fx = -Mth.sin(ly * Mth.DEG_TO_RAD), fz = Mth.cos(ly * Mth.DEG_TO_RAD);
        Vec3 d = mc.player.position().subtract(l.position());
        double ahead = d.x * fx + d.z * fz, side = d.x * -fz + d.z * fx;
        log.printf(java.util.Locale.ROOT, "%d,%s,%.3f,%.3f,%.3f,%.1f,%.1f,%.1f,%s%n", t, current, ahead, side, d.y,
                Mth.wrapDegrees(mc.player.getYRot() - ly), mc.player.getXRot(), ly, act(l));
    }

    /**
     * Captura de movimento (só pra medir): depois de desenhar o jogador, pergunta pro mod do Lookout3D qual giro ele põe
     * no corpo do jogador agarrado neste quadro (a mesma conta que ele faz no desenho) e lê os ângulos dos braços,
     * pernas e cabeça que ficaram no modelo. Com isso o sapo copia a POSE (medida), sem usar o código dele no mod.
     */
    @SubscribeEvent
    public static void onPlayerDrawn(net.minecraftforge.client.event.RenderPlayerEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!on || poseLog == null || current == null || event.getEntity() != mc.player || mc.level == null) return;
        Entity l = lookout(mc);
        if (l == null) return;
        float partial = event.getPartialTick();
        boolean held = false;
        com.mojang.blaze3d.vertex.PoseStack ps = new com.mojang.blaze3d.vertex.PoseStack();
        try {
            Class<?> vp = Class.forName("com.pkfl.lookout3d.client.render.VictimPose", false, l.getClass().getClassLoader());
            java.lang.reflect.Method turn = vp.getDeclaredMethod("turn", net.minecraft.client.player.AbstractClientPlayer.class,
                    com.mojang.blaze3d.vertex.PoseStack.class, float.class);
            turn.setAccessible(true);
            held = (Boolean) turn.invoke(null, mc.player, ps, partial);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            held = false;
        }
        org.joml.Matrix4f m = ps.last().pose();
        org.joml.Vector3f tr = m.getTranslation(new org.joml.Vector3f());
        org.joml.Quaternionf q = m.getUnnormalizedRotation(new org.joml.Quaternionf());
        double px = Mth.lerp(partial, mc.player.xo, mc.player.getX()), py = Mth.lerp(partial, mc.player.yo, mc.player.getY()),
                pz = Mth.lerp(partial, mc.player.zo, mc.player.getZ());
        double lx = Mth.lerp(partial, l.xo, l.getX()) - px, ly = Mth.lerp(partial, l.yo, l.getY()) - py,
                lz = Mth.lerp(partial, l.zo, l.getZ()) - pz;
        var mdl = event.getRenderer().getModel();
        String a = act(l);
        String[] parts = a.split(",");
        float t = mc.level.getGameTime() - moveStart + partial;
        poseLog.printf(java.util.Locale.ROOT, "%.2f,%s,%s,%s,%d,%.3f,%.3f,%.3f,%.4f,%.4f,%.4f,%.4f,%.3f,%.3f,%.3f,%.1f,%.1f,%s,%s,%s,%s,%s,%s,%s,%s%n",
                t, current, parts[0], parts[1], held ? 1 : 0, tr.x, tr.y, tr.z, q.x, q.y, q.z, q.w, lx, ly, lz,
                Mth.lerp(partial, l.yRotO, l.getYRot()), Mth.lerp(partial, mc.player.yBodyRotO, mc.player.yBodyRot),
                rot(mdl.head), rot(mdl.body), rot(mdl.rightArm), rot(mdl.leftArm), rot(mdl.rightLeg), rot(mdl.leftLeg),
                pos(mdl.rightArm), pos(mdl.body));
    }

    private static String rot(net.minecraft.client.model.geom.ModelPart p) {
        return String.format(java.util.Locale.ROOT, "%.1f,%.1f,%.1f", p.xRot * Mth.RAD_TO_DEG, p.yRot * Mth.RAD_TO_DEG, p.zRot * Mth.RAD_TO_DEG);
    }

    private static String pos(net.minecraft.client.model.geom.ModelPart p) {
        return String.format(java.util.Locale.ROOT, "%.2f,%.2f,%.2f", p.x, p.y, p.z);
    }

    /** O ato do Lookout3D como o cliente recebe (act(), stage(), actTicks() e os números RATE/GRIND/HITS sincronizados). */
    private static String act(Entity l) {
        try {
            Object a = l.getClass().getMethod("act").invoke(l);
            Object st = l.getClass().getMethod("stage").invoke(l);
            Object at = l.getClass().getMethod("actTicks").invoke(l);
            return a + "," + st + "," + at + "," + data(l, "RATE") + "," + data(l, "GRIND") + "," + data(l, "HITS");
        } catch (ReflectiveOperationException | RuntimeException e) {
            return "?,?,?,?,?,?";
        }
    }

    private static Object data(Entity l, String name) throws ReflectiveOperationException {
        java.lang.reflect.Field f = l.getClass().getDeclaredField(name);
        f.setAccessible(true);
        @SuppressWarnings("unchecked")
        var acc = (net.minecraft.network.syncher.EntityDataAccessor<Object>) f.get(null);
        return l.getEntityData().get(acc);
    }

    @Nullable
    private static Entity lookout(Minecraft mc) {
        if (mc.level == null || mc.player == null) return null;
        Entity best = null;
        double bd = Double.MAX_VALUE;
        ResourceLocation id = FROGGY ? new ResourceLocation("froggydude", "froggydude") : new ResourceLocation("lookout3d", "lookout3d");
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!id.equals(ForgeRegistries.ENTITY_TYPES.getKey(e.getType()))) continue;
            double d = e.distanceToSqr(mc.player);
            if (d < bd) {
                bd = d;
                best = e;
            }
        }
        return best;
    }

    /** A câmera de lado: os dois no quadro, parada (só anda devagar se eles saírem do quadro). */
    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (!on || event.phase != TickEvent.Phase.START) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        float partial = event.renderTickTime;
        Vec3 p = mc.player.getPosition(partial);
        Entity l = lookout(mc);
        Vec3 lp = l != null ? l.getPosition(partial) : p.add(0, 0, 4);
        Vec3 mid = p.lerp(lp, 0.5D);
        Vec3 dir = lp.subtract(p).multiply(1, 0, 1);
        if (dir.lengthSqr() < 1.0E-3D) dir = new Vec3(0, 0, 1);
        dir = dir.normalize();
        Vec3 side = new Vec3(-dir.z, 0, dir.x);
        double dist = CLOSE ? Math.max(3.8D, p.distanceTo(lp) * 0.8D + 2.4D) : Math.max(5.5D, p.distanceTo(lp) * 0.9D + 3.0D);
        Vec3 want = mid.add(side.scale(dist)).add(0, 1.6D, 0);
        camPos = camPos == null || camPos.distanceTo(want) > 12D ? want : camPos.lerp(want, 0.05D);
        Vec3 aim = mid.add(0, 1.1D, 0);
        if (cam == null || cam.level() != mc.level) {
            cam = new CutsceneCamera(ModEntityTypes.CUTSCENE_CAMERA.get(), mc.level);
            cam.setId(-91_7999);
        }
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        Vec3 d = aim.subtract(camPos);
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90F;
        float pitch = (float) -(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG);
        cam.setPos(camPos.x, camPos.y - cam.getEyeHeight(), camPos.z);
        cam.xo = cam.xOld = cam.getX();
        cam.yo = cam.yOld = cam.getY();
        cam.zo = cam.zOld = cam.getZ();
        cam.setYRot(yaw);
        cam.setXRot(pitch);
        cam.yRotO = yaw;
        cam.xRotO = pitch;
        if (mc.getCameraEntity() != cam) mc.setCameraEntity(cam);
    }

    private static void stopCamera(Minecraft mc) {
        if (mc.player != null && mc.getCameraEntity() == cam) mc.setCameraEntity(mc.player);
        cam = null;
        camPos = null;
    }

    private static void cmd(Minecraft mc, String c) {
        if (mc.player != null) mc.player.connection.sendCommand(c);
    }
}
