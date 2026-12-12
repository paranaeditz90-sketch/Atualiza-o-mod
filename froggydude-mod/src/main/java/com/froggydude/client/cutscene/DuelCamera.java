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
 * (v0.7.102) A câmera do FroggyDude vs Lookout3D (crossover.LookoutDuel), em 5 planos e o corte:
 *
 *   1. aberto, do lado de quem assiste, andando devagar: o sapo agachado de costas, o caçador chegando da beira;
 *   2. baixo, por cima do ombro do sapo: ele farejou e virou, o Lookout3D para na frente;
 *   3. close no rosto do Lookout3D, chegando perto, a câmera tombando de leve (o coração batendo);
 *   4. a cara do sapo: a contorção tremendo a cada estalo, e no grito a câmera avança e o zoom fecha;
 *   5. de lado e baixo, correndo junto: o galope e o pulo; no meio do pulo, preto, a pancada e o título.
 *
 * Sem HUD (só as faixas pretas e o título), sem mão, sem andar, sem o corpo de quem assiste.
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
    /** Onde a câmera estava (o plano 5 segue o sapo com atraso). */
    @Nullable
    private static Vec3 follow;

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
        if (f != null && t < LookoutDuel.CUT) place(mc, f, mc.level.getEntity(lookoutId), t, event.renderTickTime);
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
        Vec3 lp = lookout != null ? lookout.getPosition(partial) : center.add(u.scale(7));
        double lh = lookout != null ? lookout.getBbHeight() : 2.6D;
        Vec3 lookHead = lp.add(0, lh * 0.88D, 0);
        Vec3 pos, aim;
        float wantFov = 70F, wantRoll = 0F;
        double shake = 0D;
        if (t < LookoutDuel.SHOT2) {
            // 1. aberto, do lado de quem assiste, andando de lado devagar
            double s = t / LookoutDuel.SHOT2;
            pos = center.subtract(fwd.scale(9.5D)).add(u.scale(-3.0D + 4.0D * s)).add(0, 2.4D - 0.4D * s, 0);
            aim = fp.lerp(lp, 0.4D).add(0, 1.2D, 0);
            wantFov = 62F;
        } else if (t < LookoutDuel.SHOT3) {
            // 2. baixo, atrás do ombro do sapo, o caçador na frente
            double s = (t - LookoutDuel.SHOT2) / (LookoutDuel.SHOT3 - LookoutDuel.SHOT2);
            pos = fp.subtract(u.scale(1.9D - 0.4D * s)).subtract(fwd.scale(0.95D)).add(0, 0.75D, 0);
            aim = lookHead.add(0, -0.3D, 0);
            wantFov = 58F;
        } else if (t < LookoutDuel.SHOT4) {
            // 3. o rosto do Lookout3D, chegando perto, tombando
            double s = (t - LookoutDuel.SHOT3) / (LookoutDuel.SHOT4 - LookoutDuel.SHOT3);
            pos = lookHead.subtract(u.scale(3.4D - 1.5D * s)).subtract(fwd.scale(0.35D)).add(0, -0.15D, 0);
            aim = lookHead;
            wantFov = 50F;
            wantRoll = (float) Mth.lerp(s, -3D, 2D);
        } else if (t < LookoutDuel.SHOT5) {
            // 4. a cara do sapo: a contorção, e o grito
            double s = Mth.clamp((t - LookoutDuel.ROAR) / 12D, 0D, 1D);
            double dist = Mth.lerp(s, 2.7D, 1.6D);
            pos = fp.add(u.scale(dist)).subtract(fwd.scale(0.7D)).add(0, 0.9D, 0);
            aim = fp.add(0, f.getBbHeight() * 0.55D, 0);
            wantFov = (float) Mth.lerp(s, 66D, 52D);
            int c = (int) (t - LookoutDuel.CONTORT);
            for (int k : new int[]{3, 10, 12, 18, 22, 25, 31, 37, 45, 51}) if (c >= k && c < k + 3) shake = Math.max(shake, 0.05D);
            if (t >= LookoutDuel.ROAR) shake = Math.max(shake, 0.09D * (1D - Mth.clamp((t - LookoutDuel.ROAR - 10) / 10D, 0D, 1D)));
        } else {
            // 5. de lado, baixo, correndo junto (com atraso); no pulo, olha pro alvo
            Vec3 want = fp.subtract(fwd.scale(4.6D)).subtract(u.scale(1.2D)).add(0, 0.45D, 0);
            follow = follow == null ? want : follow.lerp(want, 0.18D);
            pos = follow;
            aim = t < LookoutDuel.POUNCE ? fp.add(u.scale(3.0D)).add(0, 1.0D, 0) : fp.lerp(lookHead, 0.5D);
            wantFov = t < LookoutDuel.POUNCE ? 78F : 70F;
            shake = t < LookoutDuel.POUNCE ? 0.035D : 0.02D;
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
        if (active && !OVERLAY_ID.equals(event.getOverlay().id())) event.setCanceled(true);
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
