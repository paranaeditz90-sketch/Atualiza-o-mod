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
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * (v0.7.106, LM 13/12: "ele come o braço dele, o sangue jorra. Igual para o jogador") O braço esquerdo do Lookout3D que
 * o sapo arranca: some do corpo dele e vai pra boca do sapo, que come (igual ao braço do jogador, drawHeldArm).
 *
 * O modelo dele é do mod dele (client.rig.Rig: ossos com quadrados, a textura de lá). Pra tirar o braço, os quadrados
 * do osso "leftArm" (e da manga, "leftSleeve") saem da lista só enquanto o corpo dele é desenhado por nós (PreyPose) e
 * voltam logo depois; pra desenhar o braço na boca, o próprio desenho de um osso do rig dele, com a textura dele. Tudo
 * por reflexão: se o mod dele mudar, o braço só não some (nada quebra).
 */
public final class LookoutArm {

    private static final String[] ARM_BONES = {"leftArm", "leftSleeve"};

    private static boolean ready;
    private static boolean broken;
    @Nullable
    private static Object rig;
    @Nullable
    private static Map<?, ?> byName;
    @Nullable
    private static Field quads;
    @Nullable
    private static Field pivot;
    @Nullable
    private static Method drawBone;
    @Nullable
    private static Constructor<?> poseCtor;
    @Nullable
    private static Method sizeOf;
    @Nullable
    private static ResourceLocation texture;

    private LookoutArm() {
    }

    private static boolean init() {
        if (ready) return !broken;
        ready = true;
        try {
            ClassLoader cl = LookoutArm.class.getClassLoader();
            Class<?> lib = Class.forName("com.pkfl.lookout3d.client.rig.RigLibrary", true, cl);
            rig = lib.getMethod("rig").invoke(null);
            if (rig == null) throw new IllegalStateException("sem rig");
            Class<?> rigCls = rig.getClass();
            Field bn = rigCls.getDeclaredField("byName");
            bn.setAccessible(true);
            byName = (Map<?, ?>) bn.get(rig);
            Class<?> boneCls = Class.forName("com.pkfl.lookout3d.client.rig.Rig$Bone", true, cl);
            quads = boneCls.getDeclaredField("quads");
            quads.setAccessible(true);
            pivot = boneCls.getDeclaredField("pivot");
            pivot.setAccessible(true);
            Class<?> poseCls = Class.forName("com.pkfl.lookout3d.client.rig.RigPose", true, cl);
            poseCtor = poseCls.getConstructor(int.class);
            sizeOf = rigCls.getMethod("size");
            drawBone = rigCls.getDeclaredMethod("draw", boneCls, PoseStack.class, VertexConsumer.class, poseCls, int.class,
                    int.class, float.class);
            drawBone.setAccessible(true);
            Field tx = Class.forName("com.pkfl.lookout3d.client.render.LookOutRenderer", true, cl).getDeclaredField("TEXTURES");
            tx.setAccessible(true);
            Object[] all = (Object[]) tx.get(null);
            // o braço arrancado vem sujo: a textura "medium_blood" dele (a 3ª)
            texture = (ResourceLocation) all[Math.min(2, all.length - 1)];
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            broken = true;
            return false;
        }
    }

    /** O braço já saiu do corpo dele (o golpe da língua, depois do rasgo). */
    static boolean armless(FroggydudeEntity f, float partial) {
        return f.heldMove() == LookoutHeld.LINGUA && f.heldTime(partial) >= LookoutHeld.RIP_TEAR;
    }

    /**
     * Quanto do braço ainda está na boca do sapo (1 = inteiro, 0 = nada): inteiro do rasgo até começar a comer, aí
     * encurta até sobrar um toco, e some quando ele engole.
     */
    public static float inMouth(FroggydudeEntity f, float partial) {
        if (f.heldMove() != LookoutHeld.LINGUA) return 0F;
        float t = f.heldTime(partial);
        if (t < LookoutHeld.RIP_TEAR || t >= LookoutHeld.EAT_SWALLOW) return 0F;
        if (t < LookoutHeld.EAT_START) return 1F;
        return 1F - 0.75F * Mth.clamp((t - LookoutHeld.EAT_START) / 80F, 0F, 1F);
    }

    /** Tira os quadrados do braço do modelo dele (devolve o que tirou, pra restore). null = não deu. */
    @Nullable
    static List<Object[]> hideArm() {
        if (!init() || byName == null || quads == null) return null;
        List<Object[]> out = new ArrayList<>();
        try {
            for (String n : ARM_BONES) {
                Object bone = byName.get(n);
                if (bone == null) continue;
                @SuppressWarnings("unchecked")
                List<Object> q = (List<Object>) quads.get(bone);
                out.add(new Object[] {q, new ArrayList<>(q)});
                q.clear();
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            restore(out);
            broken = true;
            return null;
        }
        return out;
    }

    /** Devolve os quadrados tirados por hideArm. */
    @SuppressWarnings("unchecked")
    static void restore(@Nullable List<Object[]> hidden) {
        if (hidden == null) return;
        for (Object[] h : hidden) {
            List<Object> q = (List<Object>) h[0];
            if (q.isEmpty()) q.addAll((List<Object>) h[1]);
        }
    }

    /**
     * Desenha o braço dele atravessado na boca do sapo (o poseStack está no osso da cabeça do sapo; mouthY/mouthZ em
     * blocos), encurtando enquanto ele come. A pose do braço é a de agora do Lookout3D (o rig dele).
     */
    public static void drawInMouth(PoseStack ps, FroggydudeEntity f, MultiBufferSource buffers, int light, float partial,
                                   float mouthY, float mouthZ) {
        float left = inMouth(f, partial);
        if (left <= 0F || !init() || rig == null || byName == null || drawBone == null || poseCtor == null || sizeOf == null
                || pivot == null || texture == null) return;
        Entity lookout = f.level().getEntity(f.heldBy());
        if (lookout == null) return;
        try {
            Object bone = byName.get(ARM_BONES[0]);
            if (bone == null) return;
            Object pose = poseCtor.newInstance((Integer) sizeOf.invoke(rig));
            Vector3f pv = (Vector3f) pivot.get(bone);
            ps.pushPose();
            // atravessado na boca: o braço (que pende do ombro, 0,75 bloco) deitado de lado a lado do rosto
            ps.translate(0F, mouthY, mouthZ);
            ps.mulPose(Axis.ZP.rotationDegrees(90F));
            ps.scale(1F, left, 1F);
            ps.translate(-pv.x(), -(pv.y() - 0.375F), -pv.z());
            VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
            drawBone.invoke(rig, bone, ps, vc, pose, light, OverlayTexture.NO_OVERLAY, 1F);
            ps.popPose();
        } catch (ReflectiveOperationException | RuntimeException e) {
            broken = true;
        }
    }
}
