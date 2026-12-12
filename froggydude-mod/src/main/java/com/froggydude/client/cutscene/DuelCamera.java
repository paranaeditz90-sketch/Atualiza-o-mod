/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.client.cutscene;

import com.froggydude.crossover.LookoutDuel;
import com.froggydude.entity.CutsceneCamera;
import com.froggydude.init.ModEntityTypes;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.Input;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;

/**
 * (v0.7.103) A câmera do FroggyDude vs Lookout3D (crossover.LookoutDuel), em 5 planos e o corte:
 *
 *   1. aberto, do lado de quem assiste, andando devagar: o Lookout3D vem andando da beira, o lugar do sapo vazio;
 *   2. baixo, por cima do ombro do sapo (de costas pra câmera): ele surge na fumaça, o Lookout3D lá na frente;
 *   3. o uivo: atrás dele, baixo e de lado, olhando pro céu por cima da cabeça (como na entrada dele);
 *   4. de lado, os dois no quadro, seguindo com atraso: o Lookout3D dispara, o sapo sai de quatro;
 *   5. o golpe: parada no ponto do encontro, o zoom fecha e treme no impacto; depois, preto, a pancada e o título.
 *
 * Os dois ficam travados de frente um pro outro também aqui no cliente (lockFacing): o mod do Lookout3D pode virar
 * a criatura sozinho, e o corpo não pode girar atrasado (LM 12/12: "nascem de costas e depois se viram, fica estranho").
 * Sem HUD (só as faixas pretas, o chat do "entrou no jogo" e o título), sem mão, sem andar, sem o corpo de quem assiste.
 */
@Mod.EventBusSubscriber(modid = ModEntityTypes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class DuelCamera {

    private static final ResourceLocation OVERLAY_ID = new ResourceLocation(ModEntityTypes.MOD_ID, "cutscene");

    private static boolean active;
    private static int froggyId, lookoutId;
    private static long start;
    private static Vec3 center = Vec3.ZERO, fwd = new Vec3(0, 0, 1), u = new Vec3(-1, 0, 0);
    @Nullable
    private static CutsceneCamera cam;
    @Nullable
    private static CameraType savedType;
    private static float fov = 70F, roll;
    private static boolean thud;
    /** Onde a câmera estava (o plano 4 segue os dois com atraso). */
    @Nullable
    private static Vec3 follow;
    /** O ponto do encontro (o plano 5 fica parado ali). */
    @Nullable
    private static Vec3 anchor;

    private DuelCamera() {
    }

    public static boolean active() {
        return active;
    }

    public static void onPacket(byte kind, int froggy, int lookout, long startTick, double cx, double cy, double cz, float fx, float fz) {
        Minecraft mc = Minecraft.getInstance();
        if (kind == com.froggydude.network.DuelPacket.END) {
            stop(mc);
            return;
        }
        froggyId = froggy;
        lookoutId = lookout;
        start = startTick;
        center = new Vec3(cx, cy, cz);
        fwd = new Vec3(fx, 0, fz).normalize();
        u = new Vec3(-fwd.z, 0, fwd.x);
        thud = false;
        follow = null;
        anchor = null;
        active = true;
    }

    private static void stop(Minecraft mc) {
        if (!active) return;
        active = false;
        if (mc.player != null && mc.getCameraEntity() == cam) mc.setCameraEntity(mc.player);
        if (savedType != null) mc.options.setCameraType(savedType);
        savedType = null;
        fov = 70F;
        roll = 0F;
    }

    private static float t(Minecraft mc, float partial) {
        return mc.level.getGameTime() - start + partial;
    }

    // ---------------------------------------------------------------- câmera

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !active) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            active = false;
            savedType = null;
            return;
        }
        float t = t(mc, event.renderTickTime);
        Entity f = mc.level.getEntity(froggyId);
        if (t > LookoutDuel.END + 40 || f == null && t < LookoutDuel.CUT) {
            stop(mc);
            return;
        }
        if (cam == null || cam.level() != mc.level) {
            cam = new CutsceneCamera(ModEntityTypes.CUTSCENE_CAMERA.get(), mc.level);
            cam.setId(-91_7102);
        }
        if (savedType == null) savedType = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        if (f != null && t < LookoutDuel.CUT) {
            Entity lookout = mc.level.getEntity(lookoutId);
            lockFacing(f, lookout, event.renderTickTime);
            place(mc, f, lookout, t, event.renderTickTime);
        }
        if (mc.getCameraEntity() != cam) mc.setCameraEntity(cam);
        if (!thud && t >= LookoutDuel.CUT) {
            // o corte: some tudo, uma pancada seca no preto
            thud = true;
            mc.getSoundManager().stop();
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ANVIL_LAND, 0.55F, 0.9F));
        }
    }

    private static void place(Minecraft mc, Entity f, @Nullable Entity lookout, float t, float partial) {
        Vec3 fp = f.getPosition(partial);
        if (t < LookoutDuel.APPEAR + 4) fp = center.add(u.scale(-7.0D)); // debaixo do chão / subindo: o lugar onde surge
        Vec3 lp = lookout != null ? lookout.getPosition(partial) : center.add(u.scale(4));
        double lh = lookout != null ? lookout.getBbHeight() : 2.6D;
        Vec3 lookHead = lp.add(0, lh * 0.88D, 0);
        Vec3 pos, aim;
        float wantFov = 70F, wantRoll = 0F;
        double shake = 0D;
        if (t < LookoutDuel.SHOT2) {
            // 1. aberto, do lado de quem assiste, andando de lado devagar: o caçador chegando
            double s = t / LookoutDuel.SHOT2;
            pos = center.subtract(fwd.scale(9.5D)).add(u.scale(-2.0D + 3.0D * s)).add(0, 2.2D - 0.3D * s, 0);
            aim = fp.lerp(lp, 0.6D).add(0, 1.2D, 0);
            wantFov = 62F;
        } else if (t < LookoutDuel.SHOT3) {
            // 2. baixo, atrás do ombro do sapo: ele surge; o Lookout3D lá na frente, vindo
            double s = (t - LookoutDuel.SHOT2) / (LookoutDuel.SHOT3 - LookoutDuel.SHOT2);
            pos = fp.subtract(u.scale(2.1D - 0.5D * s)).subtract(fwd.scale(0.95D)).add(0, 0.75D, 0);
            aim = lookHead.add(0, -0.3D, 0);
            wantFov = 58F;
            if (t >= LookoutDuel.APPEAR && t < LookoutDuel.APPEAR + 5) shake = 0.06D;
        } else if (t < LookoutDuel.SHOT4) {
            // 3. o uivo: atrás dele, baixo e de lado, olhando pro céu por cima da cabeça
            Vec3 left = new Vec3(u.z, 0, -u.x);
            double s = (t - LookoutDuel.SHOT3) / (LookoutDuel.SHOT4 - LookoutDuel.SHOT3);
            pos = fp.subtract(u.scale(1.5D + 0.3D * s)).add(left.scale(0.8D)).add(0, 0.35D, 0);
            aim = fp.add(u.scale(3.0D)).add(0, 6.5D - 2.0D * s, 0);
            wantFov = 66F;
            if (t >= LookoutDuel.HOWL && t < LookoutDuel.HOWL + 14) shake = 0.03D;
        } else if (t < LookoutDuel.SHOT5) {
            // 4. de lado, os dois no quadro, seguindo com atraso: a disparada
            Vec3 mid = fp.lerp(lp, 0.5D);
            double dist = Math.max(5.0D, fp.distanceTo(lp) * 0.62D);
            Vec3 want = mid.subtract(fwd.scale(dist)).add(0, 0.7D, 0);
            follow = follow == null ? want : follow.lerp(want, 0.15D);
            pos = follow;
            aim = mid.add(0, 1.0D, 0);
            wantFov = 74F;
            shake = t >= LookoutDuel.RUN ? 0.03D : 0D;
        } else {
            // 5. o golpe: parada onde eles se encontram, fechando; treme no impacto
            if (anchor == null) anchor = fp.lerp(lp, 0.5D);
            pos = anchor.subtract(fwd.scale(3.4D)).subtract(u.scale(0.6D)).add(0, 0.95D, 0);
            aim = fp.lerp(lookHead, 0.5D).add(0, 0.2D, 0);
            float k = Mth.clamp((t - LookoutDuel.IMPACT) / 6F, 0F, 1F);
            wantFov = t < LookoutDuel.IMPACT ? 64F - 8F * (t - LookoutDuel.SHOT5) / (LookoutDuel.IMPACT - LookoutDuel.SHOT5)
                    : 56F + 10F * k;
            if (t >= LookoutDuel.IMPACT) shake = 0.14D * (1D - Mth.clamp((t - LookoutDuel.IMPACT) / 10D, 0D, 1D));
        }
        if (shake > 0D) {
            double k = t * 2.3D;
            pos = pos.add(Math.sin(k * 7.1D) * shake, Math.sin(k * 9.3D + 1D) * shake, Math.cos(k * 8.7D) * shake);
        }
        // sem atravessar parede
        var hit = mc.level.clip(new ClipContext(aim, pos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
        if (hit.getType() == HitResult.Type.BLOCK) pos = hit.getLocation().add(aim.subtract(pos).normalize().scale(0.2D));
        fov = wantFov;
        roll = wantRoll;
        Vec3 d = aim.subtract(pos);
        float yawDeg = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90F;
        float pitch = (float) -(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG);
        cam.setPos(pos.x, pos.y - cam.getEyeHeight(), pos.z);
        cam.xo = cam.xOld = cam.getX();
        cam.yo = cam.yOld = cam.getY();
        cam.zo = cam.zOld = cam.getZ();
        cam.setYRot(yawDeg);
        cam.setXRot(pitch);
        cam.yRotO = yawDeg;
        cam.xRotO = pitch;
    }

    /**
     * Os dois de frente um pro outro, aqui no cliente também: corpo, cabeça e os valores de antes (sem o giro
     * interpolado de quando a criatura nasce, e sem o mod do Lookout3D virar ele pra quem joga).
     */
    private static void lockFacing(Entity f, @Nullable Entity lookout, float partial) {
        if (lookout == null || lookout.isRemoved()) return;
        Vec3 d = f.getPosition(partial).subtract(lookout.getPosition(partial));
        if (d.x * d.x + d.z * d.z < 1.0E-4D) return;
        float toFroggy = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90F;
        lock(lookout, toFroggy);
        lock(f, toFroggy + 180F);
    }

    private static void lock(Entity e, float yaw) {
        yaw = Mth.wrapDegrees(yaw);
        e.setYRot(yaw);
        e.yRotO = yaw;
        if (e instanceof net.minecraft.world.entity.LivingEntity le) {
            le.yBodyRot = yaw;
            le.yBodyRotO = yaw;
            le.yHeadRot = yaw;
            le.yHeadRotO = yaw;
        }
    }

    @SubscribeEvent
    public static void onClientTickEnd(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !active) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity f = mc.level.getEntity(froggyId);
        if (f != null && t(mc, 0F) < LookoutDuel.CUT) lockFacing(f, mc.level.getEntity(lookoutId), 1F);
    }

    // ---------------------------------------------------------------- controle e tela

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !active) return;
        Minecraft mc = Minecraft.getInstance();
        KeyMapping[] keys = {mc.options.keyInventory, mc.options.keyDrop, mc.options.keySwapOffhand,
                mc.options.keyTogglePerspective, mc.options.keyPickItem, mc.options.keyAttack, mc.options.keyUse,
                mc.options.keyAdvancements};
        for (KeyMapping k : keys) {
            while (k.consumeClick()) {
                // engole
            }
        }
        for (KeyMapping k : mc.options.keyHotbarSlots) {
            while (k.consumeClick()) {
                // engole
            }
        }
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!active) return;
        Input in = event.getInput();
        in.up = in.down = in.left = in.right = in.jumping = in.shiftKeyDown = false;
        in.forwardImpulse = 0F;
        in.leftImpulse = 0F;
    }

    @SubscribeEvent
    public static void onInteract(InputEvent.InteractionKeyMappingTriggered event) {
        if (!active) return;
        event.setSwingHand(false);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (active) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        if (active && event.getEntity() == Minecraft.getInstance().player) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Pre event) {
        // o chat fica (o "entrou no jogo" de quando ele surge, como na entrada dele)
        if (active && !OVERLAY_ID.equals(event.getOverlay().id())
                && !net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.CHAT_PANEL.id().equals(event.getOverlay().id())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onAngles(ViewportEvent.ComputeCameraAngles event) {
        if (active && Minecraft.getInstance().getCameraEntity() == cam) event.setRoll(event.getRoll() + roll);
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        if (active && event.usedConfiguredFov() && Minecraft.getInstance().getCameraEntity() == cam) event.setFOV(fov);
    }

    /** As faixas pretas, o preto do corte e o título (ClientModEvents, overlay "cutscene"). */
    public static void renderOverlay(GuiGraphics gfx, float partial, int w, int h) {
        if (!active) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float t = t(mc, partial);
        float in = Mth.clamp(t / 12F, 0F, 1F);
        int bar = (int) (h * 0.11F * (in * in * (3F - 2F * in)));
        if (bar > 0) {
            gfx.fill(0, 0, w, bar, 0xFF000000);
            gfx.fill(0, h - bar, w, h, 0xFF000000);
        }
        float black = 1F - Mth.clamp(t / 8F, 0F, 1F);
        if (t >= LookoutDuel.CUT) black = 1F;
        if (black > 0.004F) gfx.fill(0, 0, w, h, ((int) (Mth.clamp(black, 0F, 1F) * 255F) << 24));
        if (t >= LookoutDuel.TITLE && t < LookoutDuel.TITLE_END) {
            float a = Math.min(Mth.clamp((t - LookoutDuel.TITLE) / 8F, 0F, 1F),
                    Mth.clamp((LookoutDuel.TITLE_END - t) / 8F, 0F, 1F));
            int alpha = Math.max(5, (int) (a * 255F)) << 24;
            var pose = gfx.pose();
            pose.pushPose();
            pose.translate(w / 2F, h / 2F - 14F, 0F);
            pose.scale(2.4F, 2.4F, 1F);
            Component title = Component.translatable("froggydude.duel.title");
            gfx.drawString(mc.font, title, -mc.font.width(title) / 2, -4, 0xE01010 | alpha, false);
            pose.popPose();
            if (t >= LookoutDuel.TITLE + 14) {
                Component more = Component.translatable("froggydude.duel.continue");
                float a2 = Math.min(a, Mth.clamp((t - LookoutDuel.TITLE - 14) / 8F, 0F, 1F));
                gfx.drawString(mc.font, more, (w - mc.font.width(more)) / 2, h / 2 + 18,
                        0xBBBBBB | (Math.max(5, (int) (a2 * 255F)) << 24), false);
            }
        }
    }
}
