/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.client.cutscene;

import com.froggydude.crossover.LookoutHeld;
import com.froggydude.entity.FroggydudeEntity;
import com.froggydude.init.ModEntityTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;

import javax.annotation.Nullable;

/**
 * (v0.7.106, o teste "você versa" do LM) O Lookout3D apanhando do FroggyDude como o jogador apanha: derrubado de bruços
 * na marreta (cada soco dá um tranco), deitado de costas quando a língua solta, jogado pra trás em cada mordida.
 *
 * O mod dele desenha a criatura com um renderer próprio (nem o das criaturas do Minecraft nem o do GeckoLib): não dá
 * pra girar o desenho por evento. Igual ao tombo do duelo (DuelCamera): antes das criaturas serem desenhadas ele sai do
 * lugar (bem pra baixo) e, depois delas, é desenhado de novo com o renderer dele, girado em volta dos pés.
 */
@Mod.EventBusSubscriber(modid = ModEntityTypes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class PreyPose {

    @Nullable
    private static Entity moved;
    /** Quem bate (achado no começo do quadro; não procura de novo no fim). */
    @Nullable
    private static FroggydudeEntity movedBy;
    @Nullable
    private static double[] saved;
    /** O renderer dele deu erro desenhado por nós: sem isso até o jogo fechar (ele volta a ser desenhado em pé). */
    private static boolean failed;

    private PreyPose() {
    }

    /** O sapo que está batendo neste Lookout3D agora (golpe do sapo, LookoutHeld.MARRETA...), ou null. */
    @Nullable
    private static FroggydudeEntity hitter(Minecraft mc) {
        if (mc.level == null) return null;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof FroggydudeEntity f && LookoutHeld.froggyHits(f.heldMove()) && f.heldBy() >= 0) return f;
        }
        return null;
    }

    /**
     * O tombo agora, em graus: + = a cabeça vai pra LONGE do sapo; ele está de frente pro sapo, então cai de costas
     * (barriga pra cima); 0 = em pé. NaN = não mexe.
     */
    static float tilt(int move, float t) {
        return switch (move) {
            case LookoutHeld.MARRETA -> {
                if (t < LookoutHeld.SMASH_START) yield 0F;
                float k = Mth.clamp((t - LookoutHeld.SMASH_START) / 6F, 0F, 1F);
                float a = 90F * k * k; // cai acelerando, como um corpo
                // cada pancada no peito: o corpo afunda um pouco e volta (no tick de cada uma, as 3 fases)
                float p = 0F;
                for (int h : LookoutHeld.SMASH_HIT_TICKS) p = Math.max(p, smack(t - LookoutHeld.SMASH_START - h));
                yield a + 5F * p;
            }
            case LookoutHeld.LINGUA -> {
                // solto na boca: cai de costas e fica no chão (o braço sai, LookoutArm); cada tranco da mordida
                // e do rasgo mexe o corpo
                if (t < LookoutHeld.TONGUE_MOUTH) yield 0F;
                float k = Mth.clamp((t - LookoutHeld.TONGUE_MOUTH) / 4F, 0F, 1F);
                float jolt = 0F;
                if (t >= LookoutHeld.RIP_BITE && t < LookoutHeld.RIP_TEAR + 2) jolt = 3F * Mth.sin((t - LookoutHeld.RIP_BITE) * 1.6F);
                yield 90F * k * k + jolt;
            }
            case LookoutHeld.MORDIDA -> {
                float p = 0F;
                for (int b : new int[] {6, 22, 38}) p = Math.max(p, pulse(t - b));
                yield 24F * p; // a cabeça vai pra trás (pra longe do sapo) com a dentada
            }
            default -> Float.NaN;
        };
    }

    /**
     * Balanço de quem está pendurado na língua (graus, de lado). Desligado: pra girar o desenho ele sai do lugar por um
     * instante, e a fita da língua (CaptureRender) é desenhada nesse meio tempo, mirando o lugar falso.
     */
    static float sway(int move, float t) {
        return 0F;
    }

    /** Sobe num tick e volta em 8. */
    private static float pulse(float d) {
        if (d < 0F || d > 9F) return 0F;
        return d < 1F ? d : 1F - (d - 1F) / 8F;
    }

    /** O tranco de uma pancada: desce num tick e volta em 3. */
    private static float smack(float d) {
        if (d < -1F || d > 4F) return 0F;
        return d < 0F ? d + 1F : Math.max(0F, 1F - d / 3F);
    }

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || failed) return;
        var stage = event.getStage();
        if (stage == RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) {
            FroggydudeEntity f = hitter(mc);
            if (f == null) return;
            Entity e = mc.level.getEntity(f.heldBy());
            float t = f.heldTime(event.getPartialTick());
            float a = tilt(f.heldMove(), t);
            if (e == null || Float.isNaN(a) || (a == 0F && sway(f.heldMove(), t) == 0F)) return;
            saved = new double[] {e.getX(), e.getY(), e.getZ(), e.xOld, e.yOld, e.zOld};
            moved = e;
            movedBy = f;
            e.setPosRaw(e.getX(), e.getY() - 4096D, e.getZ());
            e.yOld -= 4096D;
        } else if (stage == RenderLevelStageEvent.Stage.AFTER_ENTITIES && saved != null) {
            Entity e = moved;
            FroggydudeEntity f = movedBy;
            double[] v = saved;
            saved = null;
            moved = null;
            movedBy = null;
            if (e == null) return;
            e.setPosRaw(v[0], v[1], v[2]);
            e.xOld = v[3];
            e.yOld = v[4];
            e.zOld = v[5];
            if (f == null || e.isRemoved()) return;
            float partial = event.getPartialTick();
            float t = f.heldTime(partial);
            float a = tilt(f.heldMove(), t);
            if (Float.isNaN(a)) return;
            // (LM 13/12: "ele tá mirando no chão, não no lookout") o tombo vai sempre pra LONGE do sapo, pela posição
            // dos dois (não pelo giro dele: o mod dele vira a criatura sozinho e o tombo saía pro lado do sapo, com o
            // sapo batendo no chão do outro lado). +a = a cabeça vai pra longe do sapo.
            // "longe do sapo" = pra onde o sapo olha (ele sempre olha pra vítima; na marreta ele fica em pé nos pés
            // dela, então a posição dos dois não diz o lado)
            float froggyYaw = Mth.rotLerp(partial, f.yBodyRotO, f.yBodyRot);
            float fx = -Mth.sin(froggyYaw * Mth.DEG_TO_RAD), fz = Mth.cos(froggyYaw * Mth.DEG_TO_RAD);
            float awayYaw = (float) (Mth.atan2(fz, fx) * Mth.RAD_TO_DEG) - 90F;
            // sempre de frente pro sapo: tombar com a cabeça pra longe dele = de costas (barriga pra cima, como o
            // jogador na marreta; LM 13/12)
            float yaw = awayYaw + 180F;
            Vec3 cam = event.getCamera().getPosition();
            PoseStack ps = event.getPoseStack();
            var buffers = mc.renderBuffers().bufferSource();
            var dispatcher = mc.getEntityRenderDispatcher();
            @SuppressWarnings("unchecked")
            EntityRenderer<Entity> renderer = (EntityRenderer<Entity>) dispatcher.getRenderer(e);
            ps.pushPose();
            ps.translate(Mth.lerp(partial, e.xOld, e.getX()) - cam.x,
                    Mth.lerp(partial, e.yOld, e.getY()) - cam.y + 0.14D * Math.abs(a) / 90D,
                    Mth.lerp(partial, e.zOld, e.getZ()) - cam.z);
            ps.mulPose(new Quaternionf().rotateAxis(a * Mth.DEG_TO_RAD, fz, 0F, -fx));
            float sw = sway(f.heldMove(), t);
            if (sw != 0F) ps.mulPose(new Quaternionf().rotateAxis(sw * Mth.DEG_TO_RAD, fx, 0F, fz));
            // (LM 13/12) sem o braço que o sapo arrancou: os quadrados dele saem do modelo só durante este desenho
            java.util.List<Object[]> hidden = LookoutArm.armless(f, partial) ? LookoutArm.hideArm() : null;
            // o renderer dele lê o giro da própria criatura: vira ela só durante este desenho e devolve
            float[] rot = {e.getYRot(), e.yRotO, 0F, 0F, 0F, 0F};
            net.minecraft.world.entity.LivingEntity le = e instanceof net.minecraft.world.entity.LivingEntity l ? l : null;
            if (le != null) {
                rot[2] = le.yBodyRot;
                rot[3] = le.yBodyRotO;
                rot[4] = le.yHeadRot;
                rot[5] = le.yHeadRotO;
                le.yBodyRot = le.yBodyRotO = le.yHeadRot = le.yHeadRotO = yaw;
            }
            e.setYRot(yaw);
            e.yRotO = yaw;
            try {
                renderer.render(e, yaw, partial, ps, buffers, dispatcher.getPackedLightCoords(e, partial));
            } catch (RuntimeException ex) {
                failed = true;
            } finally {
                LookoutArm.restore(hidden);
                e.setYRot(rot[0]);
                e.yRotO = rot[1];
                if (le != null) {
                    le.yBodyRot = rot[2];
                    le.yBodyRotO = rot[3];
                    le.yHeadRot = rot[4];
                    le.yHeadRotO = rot[5];
                }
                ps.popPose();
                buffers.endBatch();
            }
        }
    }
}
