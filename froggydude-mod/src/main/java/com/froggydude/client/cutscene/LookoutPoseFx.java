/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.client.cutscene;

import com.froggydude.init.ModEntityTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ShieldModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

/**
 * (v0.7.107) O Lookout3D jogando (crossover.speedrun.LookoutRunner) mexe o braço como o jogador quando quebra, põe bloco ou
 * bate, e se agacha pra pôr bloco (LM 16/12: "se agachar para colocar bloco"). O desenho do mod dele não usa o balanço
 * de braço do Minecraft nem o agachar; então, só durante o desenho das criaturas, o giro "de descanso" dos ossos do
 * modelo dele (Rig$Bone.rest, em graus, Z-Y-X) ganha o balanço / a curvatura e volta ao normal logo depois.
 *
 * O modelo é um só pra todos os Lookout3D do mundo: se houver dois, os dois balançam juntos naquele quadro (na caçada é
 * um só).
 *
 * <p>O desenho dele também não mostra o que ele segura (só a espada que ele toma do jogador): a ferramenta na mão
 * direita e o escudo na esquerda (LM 16/12: "usar escudo se disponível") são desenhados aqui, presos no braço do
 * modelo dele, do jeito que o jogo desenha na mão do jogador.</p>
 */
@Mod.EventBusSubscriber(modid = ModEntityTypes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class LookoutPoseFx {

    private static final String ENTITY = "com.pkfl.lookout3d.entity.LookOutEntity";
    /** Os ossos mexidos e o quanto (graus) foi somado em cada eixo, pra devolver certinho. */
    private static final String[] BONES = {"rightArm", "waist", "leftLeg", "rightLeg", "leftArm", "head2"};
    private static final float[][] ADDED = new float[BONES.length][3];
    private static boolean applied;
    private static boolean broken;
    @Nullable
    private static Map<?, ?> byName;
    @Nullable
    private static Field rest;
    /** O sentido "pra frente" do giro X no modelo dele (conferido no vídeo de poses: -1 = o braço sobe pra frente). */
    private static final float SIGN = -1F;

    private LookoutPoseFx() {
    }

    private static boolean init() {
        if (broken) return false;
        if (byName != null && rest != null) return true;
        try {
            ClassLoader cl = LookoutPoseFx.class.getClassLoader();
            Object rig = Class.forName("com.pkfl.lookout3d.client.rig.RigLibrary", true, cl).getMethod("rig").invoke(null);
            if (rig == null) return false; // ainda carregando
            Field bn = rig.getClass().getDeclaredField("byName");
            bn.setAccessible(true);
            byName = (Map<?, ?>) bn.get(rig);
            Field r = Class.forName("com.pkfl.lookout3d.client.rig.Rig$Bone", true, cl).getDeclaredField("rest");
            r.setAccessible(true);
            rest = r;
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            broken = true;
            return false;
        }
    }

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS || applied) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float partial = event.getPartialTick();
        float swing = 0F, crouch = 0F, block = 0F, hands = Float.NaN;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof LivingEntity le) || !ENTITY.equals(e.getClass().getName())) continue;
            float a = le.getAttackAnim(partial);
            if (a > swing) swing = a;
            if (e.isShiftKeyDown()) crouch = 1F;
            if (blocking(le)) block = 1F;
            float c = LookoutGun.clockOf(le, partial);
            if (c >= 0F && c < LookoutGun.END) hands = c;
        }
        LookoutGun.clock = hands;
        boolean gun = LookoutGun.inHands();
        if (swing <= 0F && crouch <= 0F && block <= 0F && !gun) return;
        if (!init()) return;
        // o balanço do braço do jogador (HumanoidModel.setupAttackAnimation), em graus
        float f1 = 1F - swing;
        f1 = 1F - f1 * f1 * f1 * f1;
        float lift = Mth.sin(f1 * Mth.PI) * 69F + Mth.sin(swing * Mth.PI) * 23F;
        float roll = Mth.sin(swing * Mth.PI) * 23F;
        add(0, SIGN * lift, 0F, SIGN * roll);
        // agachado: o tronco vai pra frente e as pernas um pouco pra trás (o agachar do jogador)
        add(1, -SIGN * 28F * crouch, 0F, 0F);
        add(2, SIGN * 12F * crouch, 0F, 0F);
        add(3, SIGN * 12F * crouch, 0F, 0F);
        // defendendo: o braço esquerdo vai pra frente do peito, onde o escudo fica (o escudo levantado é desenhado preso
        // no corpo, não no braço: o balanço da caminhada do modelo dele entortava o escudo quando ele andava pra trás)
        if (block > 0F) add(4, SIGN * 45F, 0F, 0F);
        if (gun) { // mirando: o tronco de lado, a cabeça continua no alvo, e os braços do modelo somem (LookoutGun desenha os dobrados)
            add(1, LookoutGun.lean(), LookoutGun.twist(), 0F);
            add(5, LookoutGun.head(), -LookoutGun.twist(), 0F);
            hideArms();
        }
        applied = true;
    }

    @Nullable
    private static java.util.List<Object[]> hidden;
    private static final java.util.Map<String, java.util.List<float[]>> ARM = new java.util.HashMap<>();
    @Nullable
    private static Field quadsOf, dataOf;

    @SuppressWarnings("unchecked")
    private static java.util.List<Object> quadsOf(String bone) throws ReflectiveOperationException {
        Object b = byName == null ? null : byName.get(bone);
        if (b == null) return java.util.List.of();
        if (quadsOf == null) {
            quadsOf = b.getClass().getDeclaredField("quads");
            quadsOf.setAccessible(true);
        }
        return (java.util.List<Object>) quadsOf.get(b);
    }

    private static void hideArms() {
        if (hidden != null) return;
        for (int i = 0; i < 4; i++) armQuads(i % 2 == 0, i > 1);
        java.util.List<Object[]> out = new java.util.ArrayList<>();
        try {
            for (String n : new String[] {"rightArm", "rightSleeve", "leftArm", "leftSleeve"}) {
                java.util.List<Object> q = quadsOf(n);
                if (q.isEmpty()) continue;
                out.add(new Object[] {q, new java.util.ArrayList<>(q)});
                q.clear();
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            broken = true;
        }
        hidden = out;
    }

    /** Os lados do braço dele em pixels do corpo (r, u, f e a textura), pro LookoutGun dobrar no cotovelo. */
    static java.util.List<float[]> armQuads(boolean right, boolean lower) {
        return ARM.computeIfAbsent((right ? "right" : "left") + (lower ? "Sleeve" : "Arm"), n -> {
            java.util.List<float[]> out = new java.util.ArrayList<>();
            try {
                for (Object q : quadsOf(n)) {
                    if (dataOf == null) {
                        dataOf = q.getClass().getDeclaredField("data");
                        dataOf.setAccessible(true);
                    }
                    float[] d = (float[]) dataOf.get(q);
                    if (d.length != 20) continue;
                    float[] p = d.clone();
                    for (int i = 0; i < 4; i++) {
                        p[i * 5] = d[i * 5] * 16F;
                        p[i * 5 + 1] = d[i * 5 + 1] * 16F;
                        p[i * 5 + 2] = -d[i * 5 + 2] * 16F;
                    }
                    out.add(p);
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                broken = true;
            }
            return out;
        });
    }

    private static boolean blocking(LivingEntity le) {
        return le.isUsingItem() && le.getUseItem().getItem() instanceof ShieldItem;
    }

    // ------------------------------------------------------------------ o que ele segura nas mãos

    @Nullable
    private static Method worldPoint, actOf;
    private static boolean noPoint;
    /** A frente do modelo dele no desenho (+1/-1 no z do Blockbench); 0 = ainda não sabe. */
    private static int front;

    /**
     * Desenha o que está nas mãos dele como o jogador segura: a ferramenta na direita (o desenho do mod dele só mostra a
     * espada que ele toma do jogador, no ato DISARM) e o escudo na esquerda. O item vai preso no braço do modelo dele
     * (o mesmo jeito do jogo: o "punho" do item na mão, apontando pra frente), então acompanha o balanço e o bloqueio.
     * Antes de devolver a pose (o braço ainda está levantado).
     */
    @SubscribeEvent
    public static void onRenderHeld(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || noPoint) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float partial = event.getPartialTick();
        MultiBufferSource.BufferSource buf = null;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof LivingEntity le) || !ENTITY.equals(e.getClass().getName()) || e.isInvisible()) continue;
            ItemStack main = le.getMainHandItem(), off = le.getOffhandItem();
            LookoutGun.clock = LookoutGun.clockOf(le, partial);
            if (!Float.isNaN(LookoutGun.clock)) {
                if (buf == null) buf = mc.renderBuffers().bufferSource();
                LookoutGun.draw(event.getPoseStack(), event.getCamera().getPosition(), le, partial, buf);
                if (LookoutGun.inHands()) continue;
            }
            boolean drawMain = !main.isEmpty() && !disarm(le);
            if (!drawMain && off.isEmpty()) continue;
            if (buf == null) buf = mc.renderBuffers().bufferSource();
            if (drawMain) drawHeld(event, mc, le, main, partial, buf, false);
            if (!off.isEmpty()) {
                if (blocking(le) && off.getItem() instanceof ShieldItem) drawRaisedShield(event, mc, le, off, partial, buf);
                else drawHeld(event, mc, le, off, partial, buf, true);
            }
        }
        if (buf != null) buf.endBatch();
    }

    private static void drawHeld(RenderLevelStageEvent event, Minecraft mc, LivingEntity le, ItemStack stack, float partial,
                                 MultiBufferSource buf, boolean leftHand) {
        String bone = leftHand ? "leftSleeve" : "rightSleeve";
        float x = leftHand ? 6F : -6F;
        Vec3 hand = point(le, partial, bone, x, 12.5F, 0F);
        Vec3 up = point(le, partial, bone, x, 21F, 0F);
        Vec3 ahead = point(le, partial, bone, x, 12.5F, 2F);
        if (hand == null || up == null || ahead == null) return;
        Vec3 z = up.subtract(hand);
        if (z.lengthSqr() < 1.0E-8D) return;
        z = z.normalize(); // subindo o braço, pro ombro
        Vec3 f = ahead.subtract(hand);
        f = f.subtract(z.scale(f.dot(z)));
        if (f.lengthSqr() < 1.0E-8D) return;
        f = f.normalize();
        if (front == 0) { // qual lado é a frente: o que aponta pra frente do corpo (só decide com o braço perto do normal)
            if (le.getAttackAnim(partial) > 0F || blocking(le)) return;
            float r = Mth.rotLerp(partial, le.yBodyRotO, le.yBodyRot) * Mth.DEG_TO_RAD;
            double d = f.dot(new Vec3(-Mth.sin(r), 0D, Mth.cos(r)));
            if (Math.abs(d) > 0.8D) front = d > 0D ? 1 : -1;
            else return;
        }
        Vec3 y = f.scale(front); // pra frente
        Vec3 xa = y.cross(z); // pro lado de fora do braço direito
        // o mesmo sistema do braço do jogador (ItemInHandLayer): x = lado, y = frente, z = subindo o braço
        Matrix4f m = new Matrix4f((float) xa.x, (float) xa.y, (float) xa.z, 0F,
                (float) y.x, (float) y.y, (float) y.z, 0F,
                (float) z.x, (float) z.y, (float) z.z, 0F,
                0F, 0F, 0F, 1F);
        Vec3 cam = event.getCamera().getPosition();
        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        ps.translate(hand.x - cam.x, hand.y - cam.y, hand.z - cam.z);
        ps.mulPoseMatrix(m);
        ps.translate((leftHand ? -1F : 1F) / 16F, 0.125F, 0F);
        mc.getEntityRenderDispatcher().getItemInHandRenderer().renderItem(le, stack,
                leftHand ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, leftHand, ps, buf,
                LevelRenderer.getLightColor(mc.level, BlockPos.containing(hand)));
        ps.popPose();
    }

    @Nullable
    private static ShieldModel shieldModel;

    /**
     * O escudo levantado: de pé, virado pra frente, na frente do lado esquerdo do peito (como o jogador defendendo em
     * 3ª pessoa), preso no corpo.
     */
    private static void drawRaisedShield(RenderLevelStageEvent event, Minecraft mc, LivingEntity le, ItemStack stack, float partial,
                                         MultiBufferSource buf) {
        float yaw = Mth.rotLerp(partial, le.yBodyRotO, le.yBodyRot);
        float r = yaw * Mth.DEG_TO_RAD;
        Vec3 fwd = new Vec3(-Mth.sin(r), 0D, Mth.cos(r));
        Vec3 left = new Vec3(Mth.cos(r), 0D, Mth.sin(r));
        Vec3 c = le.getPosition(partial).add(fwd.scale(0.45D)).add(left.scale(0.16D)).add(0D, 1.08D, 0D);
        Vec3 cam = event.getCamera().getPosition();
        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        ps.translate(c.x - cam.x, c.y - cam.y, c.z - cam.z);
        ps.mulPose(Axis.YP.rotationDegrees(-yaw));
        ps.scale(1F, -1F, -1F); // o modelo do escudo: placa pra frente, alça pra trás (como o BlockEntityWithoutLevelRenderer)
        if (shieldModel == null) shieldModel = new ShieldModel(mc.getEntityModels().bakeLayer(ModelLayers.SHIELD));
        Material mat = ModelBakery.NO_PATTERN_SHIELD;
        VertexConsumer vc = mat.sprite().wrap(ItemRenderer.getFoilBufferDirect(buf, shieldModel.renderType(mat.atlasLocation()),
                true, stack.hasFoil()));
        int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(c));
        shieldModel.handle().render(ps, vc, light, OverlayTexture.NO_OVERLAY, 1F, 1F, 1F, 1F);
        shieldModel.plate().render(ps, vc, light, OverlayTexture.NO_OVERLAY, 1F, 1F, 1F, 1F);
        ps.popPose();
    }

    /** Um ponto do modelo dele (coordenadas do Blockbench, em pixel) no mundo, com a pose de agora; null = não deu. */
    @Nullable
    static Vec3 point(LivingEntity le, float partial, String bone, float x, float y, float z) {
        try {
            if (worldPoint == null) {
                worldPoint = Class.forName("com.pkfl.lookout3d.client.rig.RigAnimator", true, LookoutPoseFx.class.getClassLoader())
                        .getMethod("worldPoint", le.getClass(), float.class, String.class, float.class, float.class, float.class);
            }
            return (Vec3) worldPoint.invoke(null, le, partial, bone, x, y, z);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            noPoint = true;
            return null;
        }
    }

    /** O meio da cabeça dele no mundo e um ponto 1/4 de bloco adiante no eixo do rosto (com a pose do ato); null = não deu. */
    @Nullable
    static Vec3[] head(LivingEntity le, float partial) {
        if (noPoint) return null;
        Vec3 at = point(le, partial, "head", 0F, 28F, 0F), ahead = at == null ? null : point(le, partial, "head", 0F, 28F, -4F);
        return ahead == null ? null : new Vec3[] {at, ahead};
    }

    /** No ato DISARM o mod dele já desenha a espada que tomou do jogador. */
    private static boolean disarm(LivingEntity le) {
        try {
            if (actOf == null) actOf = le.getClass().getMethod("act");
            Object a = actOf.invoke(le);
            return a instanceof Enum<?> en && "DISARM".equals(en.name());
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    /** Devolve depois de tudo (até depois do redesenho do PreyPose, que também é no fim das criaturas). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderStageEnd(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || !applied) return;
        applied = false;
        if (hidden != null) {
            for (Object[] h : hidden) {
                @SuppressWarnings("unchecked")
                java.util.List<Object> q = (java.util.List<Object>) h[0];
                @SuppressWarnings("unchecked")
                java.util.List<Object> was = (java.util.List<Object>) h[1];
                if (q.isEmpty()) q.addAll(was);
            }
            hidden = null;
        }
        for (int i = 0; i < BONES.length; i++) {
            float[] r = restOf(BONES[i]);
            if (r != null) for (int k = 0; k < 3 && k < r.length; k++) r[k] -= ADDED[i][k];
            ADDED[i][0] = ADDED[i][1] = ADDED[i][2] = 0F;
        }
    }

    private static void add(int i, float x, float y, float z) {
        float[] r = restOf(BONES[i]);
        if (r == null || r.length < 3) return;
        r[0] += x;
        r[1] += y;
        r[2] += z;
        ADDED[i][0] += x;
        ADDED[i][1] += y;
        ADDED[i][2] += z;
    }

    @Nullable
    private static float[] restOf(String bone) {
        if (byName == null || rest == null) return null;
        Object b = byName.get(bone);
        if (b == null) return null;
        try {
            return (float[]) rest.get(b);
        } catch (IllegalAccessException | ClassCastException e) {
            return null;
        }
    }
}
