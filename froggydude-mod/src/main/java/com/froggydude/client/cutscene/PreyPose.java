/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.client.cutscene;

import com.froggydude.client.gore.BodyStains;
import com.froggydude.crossover.LookoutHeld;
import com.froggydude.entity.FroggydudeEntity;
import com.froggydude.init.ModEntityTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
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

    /** Os corpos tirados do lugar neste quadro: a criatura, quem bate nela (null = só suja) e onde ela estava. */
    private record Moved(Entity e, @Nullable FroggydudeEntity by, double[] at) {
    }

    private static final java.util.List<Moved> MOVED = new java.util.ArrayList<>();

    /** Um corpo que não é do nosso mod (o Lookout3D) com sangue grudado (BodyStains): desenhado por nós, com o sangue. */
    private static boolean stainedOther(Entity e) {
        return !(e instanceof FroggydudeEntity) && BodyStains.has(e) && !e.isRemoved() && !e.isInvisible();
    }

    private static void move(Entity e, @Nullable FroggydudeEntity by) {
        for (Moved m : MOVED) if (m.e == e) return;
        MOVED.add(new Moved(e, by, new double[] {e.getX(), e.getY(), e.getZ(), e.xOld, e.yOld, e.zOld}));
        e.setPosRaw(e.getX(), e.getY() - 4096D, e.getZ());
        e.yOld -= 4096D;
    }

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || failed) return;
        var stage = event.getStage();
        if (stage == RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) {
            MOVED.clear();
            float partial = event.getPartialTick();
            FroggydudeEntity f = hitter(mc);
            if (f != null) {
                Entity e = mc.level.getEntity(f.heldBy());
                float t = f.heldTime(partial);
                float a = tilt(f.heldMove(), t);
                if (e != null && !Float.isNaN(a) && (a != 0F || sway(f.heldMove(), t) != 0F
                        || LookoutArm.armless(f, partial))) {
                    move(e, f);
                }
            }
        } else if (stage == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            java.util.List<Moved> list = new java.util.ArrayList<>(MOVED);
            MOVED.clear();
            for (Moved m : list) {
                Entity e = m.e;
                double[] v = m.at;
                e.setPosRaw(v[0], v[1], v[2]);
                e.xOld = v[3];
                e.yOld = v[4];
                e.zOld = v[5];
            }
            for (Moved m : list) {
                if (failed) return;
                if (!m.e.isRemoved()) draw(event, mc, m.e, m.by);
            }
            // (v0.7.106) o sangue grudado de quem ficou no lugar (de pé, ou erguido pela língua): só o sangue, por
            // cima do desenho normal. Sem tirar ele do lugar: a língua e tudo que mira nele continuam achando ele
            // (LM 14/12: a língua ia reta pro canto da tela quando ele já estava sujo da marreta)
            if (failed) return;
            for (Integer id : BodyStains.stained()) {
                Entity e = mc.level.getEntity(id);
                if (e == null || !stainedOther(e)) continue;
                boolean redrawn = false;
                for (Moved m : list) redrawn |= m.e == e;
                if (!redrawn) stainsOnly(event, mc, e);
            }
        }
    }

    /** Só o sangue grudado, por cima do corpo já desenhado: o renderer dele passa de novo, sem desenhar nada. */
    private static void stainsOnly(RenderLevelStageEvent event, Minecraft mc, Entity e) {
        Vec3 cam = event.getCamera().getPosition();
        var dispatcher = mc.getEntityRenderDispatcher();
        if (!dispatcher.shouldRender(e, event.getFrustum(), cam.x, cam.y, cam.z)) return;
        @SuppressWarnings("unchecked")
        EntityRenderer<Entity> renderer = (EntityRenderer<Entity>) dispatcher.getRenderer(e);
        BodyStains.Recorder rec = BodyStains.recorder(e, renderer.getTextureLocation(e));
        if (rec == null) return;
        float partial = event.getPartialTick();
        PoseStack ps = event.getPoseStack();
        var buffers = mc.renderBuffers().bufferSource();
        ps.pushPose();
        ps.translate(Mth.lerp(partial, e.xOld, e.getX()) - cam.x, Mth.lerp(partial, e.yOld, e.getY()) - cam.y,
                Mth.lerp(partial, e.zOld, e.getZ()) - cam.z);
        try {
            renderer.render(e, Mth.lerp(partial, e.yRotO, e.getYRot()), partial, ps, BodyStains.capture(rec),
                    dispatcher.getPackedLightCoords(e, partial));
            rec.flush(buffers);
        } catch (RuntimeException ex) {
            failed = true;
        } finally {
            rec.discard();
            ps.popPose();
            buffers.endBatch();
        }
    }

    /** Desenha de novo com o renderer dele: tombado pelo golpe (se tem quem bate), sem o braço e com o sangue. */
    private static void draw(RenderLevelStageEvent event, Minecraft mc, Entity e, @Nullable FroggydudeEntity f) {
        float partial = event.getPartialTick();
        float t = f == null ? 0F : f.heldTime(partial);
        float a = f == null ? 0F : tilt(f.heldMove(), t);
        float sw = f == null ? 0F : sway(f.heldMove(), t);
        if (Float.isNaN(a)) return;
        boolean posed = f != null && (a != 0F || sw != 0F);
        Vec3 cam = event.getCamera().getPosition();
        PoseStack ps = event.getPoseStack();
        var buffers = mc.renderBuffers().bufferSource();
        var dispatcher = mc.getEntityRenderDispatcher();
        @SuppressWarnings("unchecked")
        EntityRenderer<Entity> renderer = (EntityRenderer<Entity>) dispatcher.getRenderer(e);
        float yaw = Mth.lerp(partial, e.yRotO, e.getYRot());
        float fx = 0F, fz = 0F;
        if (posed) {
            // (LM 13/12: "ele tá mirando no chão, não no lookout") o tombo vai sempre pra LONGE do sapo, pela posição
            // dos dois (não pelo giro dele: o mod dele vira a criatura sozinho e o tombo saía pro lado do sapo, com o
            // sapo batendo no chão do outro lado). +a = a cabeça vai pra longe do sapo.
            // "longe do sapo" = pra onde o sapo olha (ele sempre olha pra vítima; na marreta ele fica em pé nos pés
            // dela, então a posição dos dois não diz o lado)
            float froggyYaw = Mth.rotLerp(partial, f.yBodyRotO, f.yBodyRot);
            fx = -Mth.sin(froggyYaw * Mth.DEG_TO_RAD);
            fz = Mth.cos(froggyYaw * Mth.DEG_TO_RAD);
            float awayYaw = (float) (Mth.atan2(fz, fx) * Mth.RAD_TO_DEG) - 90F;
            // sempre de frente pro sapo: tombar com a cabeça pra longe dele = de costas (barriga pra cima, como o
            // jogador na marreta; LM 13/12)
            yaw = awayYaw + 180F;
        }
        ps.pushPose();
        ps.translate(Mth.lerp(partial, e.xOld, e.getX()) - cam.x,
                Mth.lerp(partial, e.yOld, e.getY()) - cam.y + (posed ? 0.14D * Math.abs(a) / 90D : 0D),
                Mth.lerp(partial, e.zOld, e.getZ()) - cam.z);
        if (posed) {
            ps.mulPose(new Quaternionf().rotateAxis(a * Mth.DEG_TO_RAD, fz, 0F, -fx));
            if (sw != 0F) ps.mulPose(new Quaternionf().rotateAxis(sw * Mth.DEG_TO_RAD, fx, 0F, fz));
        }
        // (LM 13/12) sem o braço que o sapo arrancou: os quadrados dele saem do modelo só durante este desenho
        java.util.List<Object[]> hidden = f != null && LookoutArm.armless(f, partial) ? LookoutArm.hideArm() : null;
        // o renderer dele lê o giro da própria criatura: vira ela só durante este desenho e devolve
        float[] rot = {e.getYRot(), e.yRotO, 0F, 0F, 0F, 0F};
        net.minecraft.world.entity.LivingEntity le = e instanceof net.minecraft.world.entity.LivingEntity l ? l : null;
        if (posed) {
            if (le != null) {
                rot[2] = le.yBodyRot;
                rot[3] = le.yBodyRotO;
                rot[4] = le.yHeadRot;
                rot[5] = le.yHeadRotO;
                le.yBodyRot = le.yBodyRotO = le.yHeadRot = le.yHeadRotO = yaw;
            }
            e.setYRot(yaw);
            e.yRotO = yaw;
        }
        // (v0.7.106) o sangue no lugar do golpe: as faces do corpo vão junto pro gravador (BodyStains)
        BodyStains.Recorder rec = BodyStains.recorder(e, renderer.getTextureLocation(e));
        MultiBufferSource out = rec == null ? buffers : BodyStains.tee(buffers, rec);
        try {
            renderer.render(e, yaw, partial, ps, out, dispatcher.getPackedLightCoords(e, partial));
            if (rec != null) rec.flush(buffers);
        } catch (RuntimeException ex) {
            failed = true;
        } finally {
            if (rec != null) rec.discard();
            LookoutArm.restore(hidden);
            if (posed) {
                e.setYRot(rot[0]);
                e.yRotO = rot[1];
                if (le != null) {
                    le.yBodyRot = rot[2];
                    le.yBodyRotO = rot[3];
                    le.yHeadRot = rot[4];
                    le.yHeadRotO = rot[5];
                }
            }
            ps.popPose();
            buffers.endBatch();
        }
    }
}
