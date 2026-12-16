/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.cinetest;

import com.froggydude.crossover.LookoutHeld;
import com.froggydude.entity.CutsceneCamera;
import com.froggydude.entity.FroggydudeEntity;
import com.froggydude.init.ModEntityTypes;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;

/**
 * SÓ PRA GRAVAR O TESTE (-PcineScene=froggyHeld; fora do jar do mod). O teste de animação que o LM pediu (13/12): os
 * mesmos golpes do Lookout3D que o jogador levou na referência (MovesScene), agora no FroggyDude (crossover.LookoutHeld
 * + client.cutscene.HeldPose), com a mesma câmera de lado, pra comparar lado a lado. Marca cada golpe no
 * run/cinetest-marks.txt.
 */
@Mod.EventBusSubscriber(modid = ModEntityTypes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
final class HeldScene {

    static final String[] MOVES = System.getProperty("froggydude.cineMoves", "stomp,jump,powerhold,barrage,slam,swing").split(",");
    private static final boolean CLOSE = Boolean.getBoolean("froggydude.cineClose");

    private static boolean on;
    private static int t;
    private static int next;
    private static int nextAt;
    @Nullable
    private static Vec3 spot;
    @Nullable
    private static CutsceneCamera cam;
    @Nullable
    private static Vec3 camPos;
    private static int froggyId = -1;
    /** TESTE "vitrine": os dois de pé, parados, e a câmera dando a volta neles (ver o sangue grudado de todo lado). */
    private static int showAt = -1;
    private static final int SHOW = 200;
    private static int lookoutId = -1;

    private HeldScene() {
    }

    static void start(Minecraft mc) {
        on = true;
        t = 0;
        next = 0;
        nextAt = 60;
        cmd(mc, "gamemode creative");
        cmd(mc, "effect give @s minecraft:invisibility 100000 0 true");
        cmd(mc, "kill @e[type=froggydude:froggydude]");
        cmd(mc, "kill @e[type=lookout3d:lookout3d]");
        cmd(mc, "time set 6000");
        cmd(mc, "gamerule doDaylightCycle false");
        mc.options.hideGui = true;
    }

    private static int move(String name) {
        return switch (name) {
            case "stomp" -> LookoutHeld.STOMP;
            case "jump", "pin" -> LookoutHeld.PIN;
            case "powerhold" -> LookoutHeld.POWERHOLD;
            case "barrage" -> LookoutHeld.BARRAGE;
            case "slam" -> LookoutHeld.SLAM;
            case "swing" -> LookoutHeld.SWING;
            case "marreta" -> LookoutHeld.MARRETA;
            case "lingua" -> LookoutHeld.LINGUA;
            case "mordida" -> LookoutHeld.MORDIDA;
            default -> 0;
        };
    }

    /** Um tick do roteiro; true = acabou. */
    static boolean tick(Minecraft mc) {
        if (!on || mc.player == null) return false;
        t++;
        MinecraftServer server = mc.getSingleplayerServer();
        if (server == null) return false;
        if (t == 20) {
            server.execute(() -> setup(server, mc));
        }
        if (t == 40) probeRig();
        if (t >= nextAt && spot != null) {
            if (next >= MOVES.length) {
                server.execute(() -> {
                    ServerLevel lv = server.overworld();
                    if (lv.getEntity(froggyId) instanceof FroggydudeEntity f) LookoutHeld.stop(f);
                });
                on = false;
                stopCamera(mc);
                return true;
            }
            String name = MOVES[next++];
            if ("vitrine".equals(name)) {
                nextAt = t + SHOW;
                showAt = t;
                CineTest.markPublic("golpe vitrine");
                server.execute(() -> showcase(server));
                return false;
            }
            showAt = -1;
            int mv = move(name);
            nextAt = t + LookoutHeld.length(mv) + 25;
            CineTest.markPublic("golpe " + name);
            server.execute(() -> begin(server, mv));
        }
        return false;
    }

    /** TESTE: os nomes dos ossos do modelo do Lookout3D (o rig do mod dele), pro braço arrancado. */
    private static void probeRig() {
        try {
            Object rig = Class.forName("com.pkfl.lookout3d.client.rig.RigLibrary").getMethod("rig").invoke(null);
            java.lang.reflect.Field f = rig.getClass().getDeclaredField("byName");
            f.setAccessible(true);
            java.util.Map<?, ?> m = (java.util.Map<?, ?>) f.get(rig);
            StringBuilder sb = new StringBuilder();
            for (var e : m.entrySet()) {
                Object bone = e.getValue();
                java.lang.reflect.Field par = bone.getClass().getDeclaredField("parent");
                par.setAccessible(true);
                Object p = par.get(bone);
                String pn = "-";
                if (p != null) {
                    java.lang.reflect.Field nm = p.getClass().getDeclaredField("name");
                    nm.setAccessible(true);
                    pn = (String) nm.get(p);
                }
                java.lang.reflect.Field q = bone.getClass().getDeclaredField("quads");
                q.setAccessible(true);
                java.lang.reflect.Field pv = bone.getClass().getDeclaredField("pivot");
                pv.setAccessible(true);
                sb.append(e.getKey()).append("<-").append(pn).append(" q=").append(((java.util.List<?>) q.get(bone)).size())
                        .append(" piv=").append(pv.get(bone)).append(" | ");
            }
            java.lang.reflect.Field tx = Class.forName("com.pkfl.lookout3d.client.render.LookOutRenderer").getDeclaredField("TEXTURES");
            tx.setAccessible(true);
            sb.append(" TEX=").append(java.util.Arrays.toString((Object[]) tx.get(null)));
            System.out.println("[RIGPROBE] " + sb);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            System.out.println("[RIGPROBE] falhou: " + e);
        }
    }

    /** O sapo e o Lookout3D no lugar da cena (perto do jogador, no chão). */
    private static void setup(MinecraftServer server, Minecraft mc) {
        ServerLevel lv = server.overworld();
        var p = server.getPlayerList().getPlayers().get(0);
        int x = Mth.floor(p.getX()) + 6, z = Mth.floor(p.getZ());
        int y = lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        spot = new Vec3(x + 0.5D, y, z + 0.5D);
        FroggydudeEntity f = ModEntityTypes.FROGGYDUDE.get().create(lv);
        EntityType<?> lt = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation("lookout3d", "lookout3d"));
        Entity l = lt == null ? null : lt.create(lv);
        if (f == null || !(l instanceof Mob lookout)) {
            CineTest.markPublic("sem o lookout3d");
            return;
        }
        f.moveTo(spot.x, spot.y, spot.z, 90F, 0F);
        f.setPersistenceRequired();
        lv.addFreshEntity(f);
        lookout.moveTo(spot.x + 4D, spot.y, spot.z, 90F, 0F);
        lookout.setNoAi(true);
        lookout.setPersistenceRequired();
        lv.addFreshEntity(lookout);
        froggyId = f.getId();
        lookoutId = lookout.getId();
        f.setTarget(null);
        f.setFroggyState(com.froggydude.entity.FroggyState.DUEL);
        LookoutHeld.stop(f);
    }

    private static void showcase(MinecraftServer server) {
        ServerLevel lv = server.overworld();
        if (spot == null || !(lv.getEntity(froggyId) instanceof FroggydudeEntity f) || !(lv.getEntity(lookoutId) instanceof Mob l)) return;
        LookoutHeld.stop(f);
        // parado de verdade (solto do golpe ele volta a ter IA e sai andando)
        f.setNoAi(true);
        f.setDeltaMovement(Vec3.ZERO);
        f.moveTo(spot.x, spot.y, spot.z, 0F, 0F);
        f.setYBodyRot(0F);
        f.setYHeadRot(0F);
        l.setDeltaMovement(Vec3.ZERO);
        l.moveTo(spot.x + 2.4D, spot.y, spot.z, 0F, 0F);
        l.setYBodyRot(0F);
        l.setYHeadRot(0F);
    }

    private static void begin(MinecraftServer server, int mv) {
        ServerLevel lv = server.overworld();
        if (spot == null || !(lv.getEntity(froggyId) instanceof FroggydudeEntity f) || !(lv.getEntity(lookoutId) instanceof Mob l)) return;
        LookoutHeld.stop(f);
        f.setNoAi(false);
        f.moveTo(spot.x, spot.y, spot.z, 90F, 0F);
        f.setDeltaMovement(Vec3.ZERO);
        Vec3 dir = new Vec3(1D, 0D, 0D);
        Vec3 from = spot.add(dir.scale(LookoutHeld.leaps(mv) ? 9D : LookoutHeld.reach(mv)));
        if (!LookoutHeld.start(lv, f, l, mv, from)) CineTest.markPublic("golpe falhou " + mv);
    }

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (!on || event.phase != TickEvent.Phase.START) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        Entity f = mc.level.getEntity(froggyId);
        Entity l = mc.level.getEntity(lookoutId);
        if (f == null || l == null) return;
        float partial = event.renderTickTime;
        Vec3 p = f.getPosition(partial);
        Vec3 lp = l.getPosition(partial);
        Vec3 mid = p.lerp(lp, 0.5D);
        // o lado da câmera é fixo (a cena é sempre na linha +x): quando o sapo passa pro outro lado do corpo dele (o
        // braço arrancado), a câmera não dá a volta por dentro dos dois
        Vec3 side = new Vec3(0, 0, 1);
        // um pouco mais longe e mais alto que a do jogador: o sapo é maior e o giro por cima da cabeça sai do quadro
        double dist = (CLOSE ? Math.max(3.8D, p.distanceTo(lp) * 0.8D + 2.4D) : Math.max(5.5D, p.distanceTo(lp) * 0.9D + 3.0D)) + 0.7D;
        Vec3 want = mid.add(side.scale(dist)).add(0, 1.7D, 0);
        Vec3 aim = mid.add(0, 1.35D, 0);
        if (showAt >= 0) {
            // a volta: começa de frente (eles olham pra +z), passa pelo lado, pelas costas e volta
            double k = Mth.clamp((t - showAt - 10 + partial) / (SHOW - 30D), 0D, 1D) * Math.PI * 2D;
            want = mid.add(Math.sin(k) * 3.6D, 1.25D, Math.cos(k) * 3.6D);
            aim = mid.add(0, 1.05D, 0);
            camPos = want;
        } else {
            camPos = camPos == null || camPos.distanceTo(want) > 12D ? want : camPos.lerp(want, 0.05D);
        }
        if (cam == null || cam.level() != mc.level) {
            cam = new CutsceneCamera(ModEntityTypes.CUTSCENE_CAMERA.get(), mc.level);
            cam.setId(-91_7998);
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
