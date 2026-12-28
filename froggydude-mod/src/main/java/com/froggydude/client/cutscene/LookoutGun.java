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
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * A shotgun do Lookout3D (LM 28/12, do vídeo "Battle of the FREAKS": "Tu vai precisar fazer um 3D cirurgicamente"; "Ele guarda nas
 * costas a arma"). O modelo é nosso, medido dos prints (tools/shotgun/modelo.py). Na mão, os braços dele são desenhados aqui, com
 * cotovelo (os do modelo dele são inteiriços e não alcançam a arma), com a textura dele.
 *
 * <p>Tudo em pixels do corpo dele: r = pra direita dele, u = pra cima (0 = o chão), f = pra frente do peito.</p>
 */
public final class LookoutGun {

    /** Onde está na sequência (ticks); NaN = sem arma nenhuma. Abaixo de 0 ou depois do fim: nas costas. */
    public static float clock = Float.NaN;

    /**
     * A sequência (medida nos vídeos que o LM mandou, 28/12): saca, mira, três tiros seguidos (um a cada 0,45 s, sem engatilhar), gira a
     * arma na mão, mira de novo, o tiro que joga o sapo longe, engatilha e guarda.
     */
    public static final float AIMED = 18F, SPIN = 47F, SPUN = 66F, STOW = 106F, END = 122F;
    private static final float[] SHOTS = {LookoutHeld.GUN_SHOTS[0], LookoutHeld.GUN_SHOTS[1], LookoutHeld.GUN_SHOTS[2], LookoutHeld.GUN_LAST};
    private static final float LAST = LookoutHeld.GUN_LAST;
    /** Os cartuchos que caem: três quando ele começa a girar, um quando engatilha. */
    private static final float[] SHELLS = {SPIN, SPIN + 1.5F, SPIN + 3F, LAST + 12F};
    /** Quanto ele vira o tronco pra mirar (o ombro esquerdo vai pra frente e a mão alcança o cano). */
    private static final float TWIST = 48F;
    /** 1 unidade da arma (meia altura do cano) em pixels do corpo dele. */
    private static final float SC = 0.6F;

    private static final ResourceLocation WHITE = new ResourceLocation(ModEntityTypes.MOD_ID, "textures/entity/tongue.png");
    private static final ResourceLocation MODEL = new ResourceLocation(ModEntityTypes.MOD_ID, "gun/shotgun.json");

    private record Face(float[] v, int r, int g, int b, boolean pump) {
    }

    @Nullable
    private static List<Face> faces;

    private LookoutGun() {
    }

    private static List<Face> faces() {
        if (faces != null) return faces;
        List<Face> out = new ArrayList<>();
        try (Reader in = new InputStreamReader(Minecraft.getInstance().getResourceManager().open(MODEL), StandardCharsets.UTF_8)) {
            for (var e : JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("faces")) {
                JsonObject o = e.getAsJsonObject();
                JsonArray c = o.getAsJsonArray("c"), v = o.getAsJsonArray("v");
                float[] p = new float[12];
                for (int i = 0; i < 12; i++) p[i] = v.get(i).getAsFloat();
                out.add(new Face(p, c.get(0).getAsInt(), c.get(1).getAsInt(), c.get(2).getAsInt(), o.get("p").getAsInt() == 1));
            }
        } catch (java.io.IOException | RuntimeException e) {
            out.clear();
        }
        return faces = out;
    }

    /** A hora da sequência pra este Lookout3D: no golpe da escopeta, o relógio do golpe; com ela nas costas, -1; sem ela, NaN. */
    static float clockOf(LivingEntity le, float partial) {
        for (var e : le.level().getEntitiesOfClass(FroggydudeEntity.class, le.getBoundingBox().inflate(48D))) {
            if (e.heldMove() == LookoutHeld.SHOTGUN && e.heldBy() == le.getId()) {
                if (e.heldTime(partial) < LAST) far = (float) e.getPosition(partial).subtract(le.getPosition(partial)).horizontalDistance();
                return e.heldTime(partial);
            }
        }
        return LookoutHeld.armed(le) ? -1F : Float.NaN;
    }

    /** A arma está nas mãos (o corpo dele gira e os braços de sempre somem). */
    static boolean inHands() {
        return clock >= 0F && clock < END;
    }

    private static float ease(float x) {
        x = Mth.clamp(x, 0F, 1F);
        return x * x * (3F - 2F * x);
    }

    /** Quanto ele está mirando: 0 = arma nas costas, 1 = no ombro. */
    private static float aim() {
        return ease((clock - 3F) / (AIMED - 3F)) * (1F - ease((clock - STOW) / (END - STOW - 2F)));
    }

    /** A distância até o sapo (blocos): pra saber onde está a língua que ele mira. */
    private static float far = 5F;

    /** O quanto ele levanta a arma pra acertar a língua lá no alto (radianos): vai de um tiro pro outro. */
    private static float track() {
        float a = 0F;
        for (int i = 0; i < 3; i++) {
            float s = SHOTS[i];
            float[] p = com.froggydude.crossover.GunTongue.points(s, far)[com.froggydude.crossover.GunTongue.GOMOS];
            // (a boca dele a 1,65 do chão e 0,3 à frente; o ombro deste a 1,2)
            float want = Mth.clamp((float) Mth.atan2(p[1] + 0.45F, Math.max(0.8F, far - 0.3F - p[0])), -0.1F, 0.95F);
            a = Mth.lerp(ease((clock - s + (i == 0 ? 8F : 5F)) / (i == 0 ? 7F : 4F)), a, want);
        }
        return a * (1F - ease((clock - SPIN + 2F) / 4F));
    }

    /** O coice: um quadro depois do clarão a arma já está lá em cima; volta pro alvo em 0,25 s (o último, mais forte, em 0,45 s). */
    private static float kick() {
        float k = 0F;
        for (float s : SHOTS) {
            float d = clock - s, len = s == LAST ? 9F : 5.2F;
            if (d <= 0.7F || d >= len) continue;
            float down = d < 1.6F ? 1F : 1F - ease((d - 1.6F) / (len - 1.6F));
            k = Math.max(k, Math.min(1F, (d - 0.7F) / 0.8F) * down * (s == LAST ? 1.18F : 1F));
        }
        return k;
    }

    /** O quanto ele está com a arma solta na mão, girando (0 a 1), e o ângulo dela: três voltas, o cano pra frente, pra cima e por trás. */
    private static float spin() {
        return ease((clock - SPIN + 2F) / 4F) * (1F - ease((clock - SPUN - 1F) / 6F));
    }

    private static float spinAngle() {
        float p = Mth.clamp((clock - SPIN) / (SPUN - SPIN), 0F, 1F);
        float up = 0.42F * ease((clock - SPUN + 5F) / 5F) * (1F - ease((clock - LAST - 3F) / 6F)); // termina apontada pra cima: o sapo vem pelo alto
        return 3F * Mth.TWO_PI * (0.4F * ease(p) + 0.6F * p) + up;
    }

    /** A mão puxando o guarda-mão pra trás e devolvendo (0 a 1). */
    private static float pump() {
        float p = 0F;
        float t = clock - LAST - 9F;
        if (t > 0F && t < 12F) p = t < 5F ? ease(t / 5F) : 1F - ease((t - 6F) / 5F);
        return p;
    }

    /** O giro do tronco pra mirar (graus, pra direita dele) e a inclinação do coice. */
    static float twist() {
        return inHands() ? side() * aim() : 0F;
    }

    /** Girando a arma ele fica mais de frente. */
    private static float side() {
        return TWIST * (1F - 0.55F * spin());
    }

    /** O tronco: um tiquinho pra frente mirando; o coice joga ele pra trás. */
    static float lean() {
        return inHands() ? -21F * kick() + 6F * aim() * (1F - spin()) : 0F;
    }

    /** A cabeça vai pra trás com o coice. */
    static float head() {
        return inHands() ? -17F * kick() - 0.45F * track() * Mth.RAD_TO_DEG : 0F;
    }

    // ------------------------------------------------------------------ onde ela está

    /** Do espaço da arma (x = pra frente, y = pra cima, z = pra direita) pro corpo dele. */
    private static Matrix4f frame(Vector3f fwd, Vector3f up, Vector3f origin) {
        Vector3f x = new Vector3f(fwd).normalize();
        Vector3f y = new Vector3f(up).sub(new Vector3f(x).mul(x.dot(up))).normalize();
        Vector3f z = new Vector3f(y).cross(x); // (r, u, f) é um sistema canhoto: a direita da arma sai trocada
        return new Matrix4f(x.x, x.y, x.z, 0F, y.x, y.y, y.z, 0F, z.x, z.y, z.z, 0F, origin.x, origin.y, origin.z, 1F).scale(SC);
    }

    /** Nas costas, na diagonal: o cano por cima do ombro direito, a coronha no quadril esquerdo (medido do print). */
    private static Matrix4f back() {
        Vector3f f = new Vector3f(0.697F, 0.717F, 0F);
        Vector3f muzzle = new Vector3f(9.6F, 28.8F, -3.3F);
        return frame(f, new Vector3f(-0.717F, 0.697F, 0F), muzzle.sub(new Vector3f(f).mul(25.9F * SC)));
    }

    /** No ombro direito, apontada pra onde ele olha (o tronco está de lado: na conta do corpo, o alvo fica pra esquerda). */
    private static Matrix4f shoulder() {
        float a = side() * Mth.DEG_TO_RAD, k = kick(), sp = spin();
        float pitch = 0.05F + (0.85F - 0.45F * track()) * k + spinAngle() + track(), c = Mth.cos(pitch), s = Mth.sin(pitch);
        Vector3f ahead = new Vector3f(-Mth.sin(a), 0F, Mth.cos(a));
        Vector3f f = new Vector3f(ahead).mul(c).add(0F, s, 0F), up = new Vector3f(ahead).mul(-s).add(0F, c, 0F);
        // no coice ela vai pra trás e sobe; girando, fica na mão direita esticada na frente, do quadril até a altura do ombro
        Vector3f grip = new Vector3f(4.6F, 18.6F, 3.4F).sub(new Vector3f(ahead).mul(1.8F * k)).add(0F, 1.6F * k, 0F);
        grip.lerp(new Vector3f(7.8F, 15F + 5F * Mth.clamp((clock - SPIN) / (SPUN - SPIN), 0F, 1F), 8.2F), sp);
        Matrix4f m = frame(f, up, new Vector3f());
        Vector3f g = m.transformPosition(new Vector3f(-7.5F, -2.6F, 0F));
        return frame(f, up, grip.sub(g));
    }

    private static Matrix4f gun() {
        Matrix4f b = back();
        if (!inHands()) return b;
        float w = aim();
        if (w <= 0F) return b;
        Matrix4f s = shoulder();
        if (w >= 1F) return s;
        // no meio do caminho ela está de pé, com o cano pra cima e a mira virada pra ele; daí desce apontando pra frente
        Quaternionf qb = turn(b), qs = turn(s), qv = turn(frame(new Vector3f(0.05F, 0.95F, 0.3F), new Vector3f(0.25F, 0.3F, -0.95F), new Vector3f()));
        Quaternionf q = qb.slerp(qv, w).slerp(new Quaternionf(qv).slerp(qs, w), w);
        // passa por fora do ombro direito, por cima, e não por dentro do corpo
        Vector3f mb = b.transformPosition(new Vector3f(2F, -1.5F, 0F)), ms = s.transformPosition(new Vector3f(2F, -1.5F, 0F));
        Vector3f via = new Vector3f(10.5F, 25.5F, 4.5F);
        float i = 1F - w;
        Vector3f c = new Vector3f(mb).mul(i * i).add(new Vector3f(via).mul(2F * i * w)).add(new Vector3f(ms).mul(w * w));
        Matrix4f m = new Matrix4f().rotation(q).scale(SC, SC, -SC);
        Vector3f o = m.transformPosition(new Vector3f(2F, -1.5F, 0F));
        return new Matrix4f().translation(c.sub(o)).rotate(q).scale(SC, SC, -SC);
    }

    /** O giro da arma. O corpo dele (r, u, f) é um sistema canhoto: o terceiro eixo é refeito, senão a conta sai espelhada. */
    private static Quaternionf turn(Matrix4f m) {
        Vector3f x = m.getColumn(0, new Vector3f()).normalize(), y = m.getColumn(1, new Vector3f()).normalize(), z = new Vector3f(x).cross(y);
        return new Quaternionf().setFromNormalized(new Matrix3f(x, y, z));
    }

    // ------------------------------------------------------------------ desenhar

    /** Chamado no fim do desenho das criaturas, com a pose dele ainda valendo. */
    static void draw(PoseStack ps, Vec3 cam, LivingEntity le, float partial, MultiBufferSource buf) {
        if (Float.isNaN(clock) || faces().isEmpty()) return;
        Vec3 o = LookoutPoseFx.point(le, partial, "body2", 0F, 0F, 0F), r = LookoutPoseFx.point(le, partial, "body2", -1F, 0F, 0F),
                u = LookoutPoseFx.point(le, partial, "body2", 0F, 1F, 0F), f = LookoutPoseFx.point(le, partial, "body2", 0F, 0F, -1F);
        if (o == null || r == null || u == null || f == null) return;
        r = r.subtract(o);
        u = u.subtract(o);
        f = f.subtract(o);
        Matrix4f body = new Matrix4f((float) r.x, (float) r.y, (float) r.z, 0F, (float) u.x, (float) u.y, (float) u.z, 0F,
                (float) f.x, (float) f.y, (float) f.z, 0F, (float) (o.x - cam.x), (float) (o.y - cam.y), (float) (o.z - cam.z), 1F);
        int light = LevelRenderer.getLightColor(le.level(), BlockPos.containing(o.add(u.scale(20D))));
        Matrix4f gun = gun();
        ps.pushPose();
        ps.mulPoseMatrix(body);
        gunFaces(ps, gun, buf.getBuffer(RenderType.entityCutoutNoCull(WHITE)), light, inHands() ? pump() : 0F);
        if (inHands()) {
            arms(ps, gun, le, buf, light);
            flash(ps, gun, buf);
            shells(ps, buf, light);
            sounds(le, new Matrix4f(body).mul(gun), cam);
        }
        ps.popPose();
        was = clock;
    }

    private static float was = Float.NaN;

    private static boolean crossed(float at) {
        return was < at && clock >= at;
    }

    /** O tiro, a fumaça e o guarda-mão indo e voltando. */
    private static void sounds(LivingEntity le, Matrix4f gun, Vec3 cam) {
        if (Minecraft.getInstance().level == null) return;
        var lv = Minecraft.getInstance().level;
        var src = net.minecraft.sounds.SoundSource.HOSTILE;
        Vector3f m = gun.transformPosition(new Vector3f(26.5F, 0F, 0F)), d = gun.transformDirection(new Vector3f(1F, 0F, 0F)).normalize();
        double x = m.x + cam.x, y = m.y + cam.y, z = m.z + cam.z;
        if (crossed(2F) || crossed(STOW + 12F)) lv.playLocalSound(x, y, z, net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_LEATHER, src, 1F, 0.9F, false);
        for (float s : SHOTS) {
            if (crossed(s)) {
                float low = s == LAST ? 0.82F : 1F;
                lv.playLocalSound(x, y, z, com.froggydude.init.ModSounds.GUN_CRACK.get(), src, 2F, low, false);
                lv.playLocalSound(x, y, z, com.froggydude.init.ModSounds.GUN_BOOM.get(), src, 2F, low, false);
                lv.playLocalSound(x, y, z, com.froggydude.init.ModSounds.GUN_ECHO.get(), src, 2F, low, false);
                for (int i = 0; i < (s == LAST ? 22 : 12); i++) { // as faíscas e o fogo saindo do cano
                    double k = 0.15D + le.getRandom().nextDouble() * 0.45D, sp = 0.16D;
                    lv.addParticle(i % 4 == 0 ? net.minecraft.core.particles.ParticleTypes.LAVA : net.minecraft.core.particles.ParticleTypes.FLAME, x, y, z,
                            d.x * k + (le.getRandom().nextDouble() - 0.5D) * sp, d.y * k + (le.getRandom().nextDouble() - 0.5D) * sp, d.z * k + (le.getRandom().nextDouble() - 0.5D) * sp);
                }
                for (int i = 0; i < 6; i++) { // um fio de fumaça
                    double k = 0.05D + le.getRandom().nextDouble() * 0.28D, sp = 0.05D;
                    lv.addParticle(net.minecraft.core.particles.ParticleTypes.SMOKE, x, y, z,
                            d.x * k + (le.getRandom().nextDouble() - 0.5D) * sp, d.y * k + (le.getRandom().nextDouble() - 0.5D) * sp, d.z * k + (le.getRandom().nextDouble() - 0.5D) * sp);
                }
            }
        }
        if (crossed(LAST + 9.5F)) lv.playLocalSound(x, y, z, net.minecraft.sounds.SoundEvents.IRON_TRAPDOOR_OPEN, src, 0.9F, 1.75F, false);
        if (crossed(LAST + 15.5F) || crossed(SPUN + 1F)) lv.playLocalSound(x, y, z, net.minecraft.sounds.SoundEvents.IRON_TRAPDOOR_CLOSE, src, 0.9F, 1.55F, false);
        for (int i = 0; i < 3; i++) { // o vento de cada volta
            if (crossed(SPIN + 2F + 6F * i)) lv.playLocalSound(x, y, z, net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_SWEEP, src, 0.7F, 1.5F + 0.15F * i, false);
        }
    }

    /** O cartucho vermelho que pula fora quando ele engatilha. */
    private static void shells(PoseStack ps, MultiBufferSource buf, int light) {
        for (float s : SHELLS) {
            float t = clock - s;
            if (t < 0F || t > 24F) continue;
            float up = 18.5F + 2.3F * t - 0.32F * t * t;
            if (up < 0.4F) continue;
            Matrix4f m = new Matrix4f(ps.last().pose()).translate(6.5F + 1.05F * t, up, 5.5F - 0.35F * t).rotateX(t * 0.7F).rotateZ(t * 0.5F);
            VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(WHITE));
            box(vc, m, ps.last().normal(), -0.9F, 0.7F, 0.45F, 190, 30, 26, light);
            box(vc, m, ps.last().normal(), 0.7F, 1.1F, 0.5F, 214, 170, 60, light);
        }
    }

    private static void box(VertexConsumer vc, Matrix4f m, Matrix3f n, float x0, float x1, float h, int r, int g, int b, int light) {
        float[][] c = {{x0, -h, -h}, {x1, -h, -h}, {x1, h, -h}, {x0, h, -h}, {x0, -h, h}, {x1, -h, h}, {x1, h, h}, {x0, h, h}};
        int[][] f = {{0, 1, 2, 3}, {5, 4, 7, 6}, {3, 2, 6, 7}, {4, 5, 1, 0}, {1, 5, 6, 2}, {4, 0, 3, 7}};
        for (int[] q : f) {
            for (int i : q) {
                vc.vertex(m, c[i][0], c[i][1], c[i][2]).color(r, g, b, 255).uv(0.5F, 0.5F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                        .normal(n, 0F, 1F, 0F).endVertex();
            }
        }
    }

    private static void gunFaces(PoseStack ps, Matrix4f gun, VertexConsumer vc, int light, float pump) {
        Matrix4f m = new Matrix4f(ps.last().pose()).mul(gun);
        Matrix3f nm = m.normal(new Matrix3f());
        for (Face q : faces()) {
            float s = q.pump ? -3.2F * pump : 0F;
            Vector3f a = new Vector3f(q.v[3] - q.v[0], q.v[4] - q.v[1], q.v[5] - q.v[2]), b = new Vector3f(q.v[6] - q.v[0], q.v[7] - q.v[1], q.v[8] - q.v[2]);
            Vector3f n = nm.transform(a.cross(b)).normalize();
            for (int i = 0; i < 4; i++) {
                vc.vertex(m, q.v[i * 3] + s, q.v[i * 3 + 1], q.v[i * 3 + 2]).color(q.r, q.g, q.b, 255).uv(0.5F, 0.5F)
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n.x, n.y, n.z).endVertex();
            }
        }
    }

    /** O clarão na boca do cano (2 ticks). */
    private static void flash(PoseStack ps, Matrix4f gun, MultiBufferSource buf) {
        for (float s : SHOTS) {
            float t = clock - s;
            float dur = 1.5F;
            if (t < 0F || t > dur) continue;
            float k = 1F - 0.6F * t / dur, big = s == LAST ? 1.35F : 1F, len = 25F * k * big, w = 5.5F * k * big;
            Matrix4f m = new Matrix4f(ps.last().pose()).mul(gun);
            VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(WHITE));
            for (int i = 0; i < 11; i++) { // a estrela: labaredas pra todo lado, umas compridas e outras curtas
                float a = i * 2.4F + s, open = 0.35F + 0.17F * i, l = len * (0.5F + 0.38F * Mth.sin(i * 2.1F + s)), x = Mth.cos(open), r = Mth.sin(open);
                Vector3f d = new Vector3f(x, r * Mth.cos(a), r * Mth.sin(a)), q = new Vector3f(-r, x * Mth.cos(a), x * Mth.sin(a)).mul(w * 0.42F);
                float[][] v = {{25.9F, 0F, 0F}, {25.9F + d.x * l * 0.4F + q.x, d.y * l * 0.4F + q.y, d.z * l * 0.4F + q.z}, {25.9F + d.x * l, d.y * l, d.z * l},
                        {25.9F + d.x * l * 0.4F - q.x, d.y * l * 0.4F - q.y, d.z * l * 0.4F - q.z}};
                int[][] c = {{255, 246, 190}, {255, 186, 60}, {244, 96, 18}, {255, 186, 60}};
                for (int j = 0; j < 4; j++) {
                    vc.vertex(m, v[j][0], v[j][1], v[j][2]).color(c[j][0], c[j][1], c[j][2], 255).uv(0.5F, 0.5F).overlayCoords(OverlayTexture.NO_OVERLAY)
                            .uv2(LightTexture.FULL_BRIGHT).normal(ps.last().normal(), 0F, 1F, 0F).endVertex();
                }
            }
            for (int i = 0; i < 9; i++) { // por fora, línguas de fogo laranja compridas e abertas; por dentro, o miolo amarelo-claro
                float a = i * Mth.PI * 2F / 9F + s * 1.7F, y = Mth.cos(a), z = Mth.sin(a);
                boolean core = i % 3 == 0;
                float l = core ? len * 0.62F : len * (i % 3 == 1 ? 1F : 0.75F), ww = core ? w * 0.45F : w, sp = core ? 0F : l * (i % 3 == 1 ? 0.22F : 0.42F);
                float[][] v = {{25.9F, 0F, 0F}, {25.9F + l * 0.4F, y * ww + z * ww * 0.4F, z * ww - y * ww * 0.4F}, {25.9F + l, y * sp, z * sp},
                        {25.9F + l * 0.4F, core ? -y * ww : y * ww * 0.2F - z * ww * 0.4F, core ? -z * ww : z * ww * 0.2F + y * ww * 0.4F}};
                int[][] c = core ? new int[][] {{255, 255, 235}, {255, 238, 130}, {255, 214, 80}, {255, 238, 130}}
                        : new int[][] {{255, 220, 110}, {255, 150, 30}, {240, 78, 12}, {255, 176, 50}};
                for (int j = 0; j < 4; j++) {
                    vc.vertex(m, v[j][0], v[j][1], v[j][2]).color(c[j][0], c[j][1], c[j][2], 255).uv(0.5F, 0.5F).overlayCoords(OverlayTexture.NO_OVERLAY)
                            .uv2(LightTexture.FULL_BRIGHT).normal(ps.last().normal(), 0F, 1F, 0F).endVertex();
                }
            }
        }
    }

    // ------------------------------------------------------------------ os braços, com cotovelo

    private static final float SHOULDER_U = 22F, ELBOW_U = 18F, HAND_U = 13.5F;

    private static void arms(PoseStack ps, Matrix4f gun, LivingEntity le, MultiBufferSource buf, int light) {
        ResourceLocation tex = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(le).getTextureLocation(le);
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(tex));
        // a direita: pega ela pelo cano por cima do ombro e escorrega até o punho enquanto traz pra frente
        float grab = ease(clock / 5F) * (1F - ease((clock - END + 5F) / 5F)), slide = aim();
        Vector3f right = gun.transformPosition(new Vector3f(Mth.lerp(slide, 11F, -7.5F), Mth.lerp(slide, -2F, -3.1F), 0F));
        right = new Vector3f(6F, HAND_U, 0.5F).lerp(right, grab);
        // a esquerda: chega quando a arma já está na frente; engatilha puxando o guarda-mão
        float reach = ease((clock - 10F) / 7F) * (1F - ease((clock - STOW - 1F) / 7F));
        float p = pump(), on = 0F;
        on = Math.max(on, ease((clock - LAST - 4F) / 4F) * (1F - ease((clock - LAST - 21F) / 5F)));
        Vector3f left = gun.transformPosition(new Vector3f(Mth.lerp(on, 5F, 9.5F) - 3.2F * p, -5F, 0F));
        left.lerp(new Vector3f(-4.5F, 16.5F, 8F), spin()); // girando, a esquerda solta e fica esperando na frente
        left = new Vector3f(-6F, HAND_U, 0.5F).lerp(left, reach);
        arm(ps, vc, light, 1F, right, new Vector3f(0.8F, -0.8F, -0.5F));
        arm(ps, vc, light, -1F, left, new Vector3f(-0.5F, -1F, -0.1F));
    }

    private static void arm(PoseStack ps, VertexConsumer vc, int light, float side, Vector3f hand, Vector3f pole) {
        Vector3f s = new Vector3f(6F * side, SHOULDER_U, 0F);
        Vector3f d = new Vector3f(hand).sub(s);
        float dist = d.length(), l1 = SHOULDER_U - ELBOW_U, l2 = ELBOW_U - HAND_U;
        float k = Math.max(1F, dist / (l1 + l2) * 1.002F); // o que falta pra alcançar, o braço estica
        l1 *= k;
        l2 *= k;
        d.normalize();
        float a = (l1 * l1 - l2 * l2 + dist * dist) / (2F * dist), h = Mth.sqrt(Math.max(0F, l1 * l1 - a * a));
        Vector3f out = new Vector3f(pole).sub(new Vector3f(d).mul(d.dot(pole))).normalize();
        Vector3f elbow = new Vector3f(s).add(new Vector3f(d).mul(a)).add(out.mul(h));
        Vector3f a1 = new Vector3f(elbow).sub(s).normalize(), a2 = new Vector3f(hand).sub(elbow).normalize();
        Quaternionf q1 = new Quaternionf().rotationTo(new Vector3f(0F, -1F, 0F), a1);
        Quaternionf q2 = new Quaternionf().rotationTo(a1, a2).mul(q1);
        // o braço dele já vem em duas caixas: a de cima (com a manga) e a de baixo
        for (float[] q : LookoutPoseFx.armQuads(side > 0F, false)) part(ps, vc, light, q, s, q1, 6F * side, SHOULDER_U, k);
        for (float[] q : LookoutPoseFx.armQuads(side > 0F, true)) part(ps, vc, light, q, elbow, q2, 6F * side, ELBOW_U, k);
    }

    private static void part(PoseStack ps, VertexConsumer vc, int light, float[] q, Vector3f at, Quaternionf rot, float r0, float u0, float k) {
        int n = q.length / 5;
        if (n < 3) return;
        Vector3f[] p = new Vector3f[4];
        for (int i = 0; i < 4; i++) {
            int j = Math.min(i, n - 1) * 5;
            p[i] = rot.transform(new Vector3f(q[j] - r0, (q[j + 1] - u0) * k, q[j + 2])).add(at);
        }
        Vector3f nn = new Vector3f(p[1]).sub(p[0]).cross(new Vector3f(p[2]).sub(p[0]));
        if (nn.lengthSquared() < 1.0E-8F) return;
        nn = ps.last().normal().transform(nn.normalize());
        for (int i = 0; i < 4; i++) {
            int j = Math.min(i, n - 1) * 5;
            vc.vertex(ps.last().pose(), p[i].x, p[i].y, p[i].z).color(255, 255, 255, 255).uv(q[j + 3], q[j + 4]).overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(light).normal(nn.x, nn.y, nn.z).endVertex();
        }
    }
}
