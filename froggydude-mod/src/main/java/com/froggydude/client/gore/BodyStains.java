/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.client.gore;

import com.froggydude.config.FroggyClientConfig;
import com.froggydude.config.GoreLevel;
import com.froggydude.init.ModEntityTypes;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * (v0.7.106, LM 13/12: "O froggydude e o lookout3d precisam ficar com sangue na área atingida (dependendo do dano, o
 * gore aumenta. Depende da configuração do nível de gore do mod froggydude)") Sangue grudado no corpo do FroggyDude e
 * do Lookout3D, no lugar do golpe.
 *
 * Os dois usam o desenho de textura do jogador (64x64: cara, peito, costas, braços e pernas nos mesmos lugares), então
 * cada golpe pinta a região certa de um mapa 64x64 de sangue, e por cima do modelo vão quadradinhos de uma textura
 * fixa branca pintada pela cor do vértice, um por pixel sujo (o mesmo jeito do sangue na skin do jogador, que funciona
 * no celular: nada de textura gerada na hora). Quem desenha o modelo manda as faces pro Recorder (posição já na pose,
 * UV de 0 a 1); ele guarda os quadradinhos e solta todos de uma vez no fim (sem trocar de buffer no meio do desenho).
 *
 * Quanto: cada golpe pinta pelo "dano" dele vezes o nível de gore (Leve não suja o corpo, como na skin do jogador;
 * Extremo suja quase o dobro). Some devagar depois de um tempo sem apanhar.
 */
@Mod.EventBusSubscriber(modid = ModEntityTypes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class BodyStains {

    public static final int N = 64;
    static final ResourceLocation DOT = new ResourceLocation(ModEntityTypes.MOD_ID, "textures/misc/stain_dot.png");

    /**
     * As regiões do corpo, em retângulos {x0, y0, x1, y1} da parte de DENTRO do desenho do jogador (cara, peito...). O
     * sangue é guardado no lugar da camada de fora correspondente (o chapéu, a jaqueta...): na hora de desenhar ele vai
     * na camada de fora onde ela tem pixel e na pele onde ela é vazia (igual ao sangue na skin do jogador).
     */
    public enum Region {
        FACE(new int[][] {{8, 8, 16, 16}}),
        HEAD(new int[][] {{0, 8, 32, 16}, {8, 0, 24, 8}}),
        CHEST(new int[][] {{20, 20, 28, 32}}),
        BACK(new int[][] {{32, 20, 40, 32}}),
        /** O ombro esquerdo: a frente e as costas do lado esquerdo do peito e a lateral (onde fica o toco sem braço). */
        LEFT_SHOULDER(new int[][] {{24, 20, 28, 26}, {28, 20, 32, 30}, {32, 20, 36, 26}}),
        RIGHT_ARM(new int[][] {{40, 20, 56, 32}}),
        LEFT_ARM(new int[][] {{32, 52, 48, 64}}),
        LEGS(new int[][] {{0, 20, 16, 32}, {16, 52, 32, 64}});

        final int[][] rects;

        Region(int[][] rects) {
            this.rects = rects;
        }
    }

    private static final class Stain {
        final int[] argb = new int[N * N];
        float total;
        long lastHit;
    }

    private static final Map<Integer, Stain> STAINS = new HashMap<>();
    private static final Recorder SHARED = new Recorder();
    private static final RandomSource RNG = RandomSource.create();

    private BodyStains() {
    }

    private static GoreLevel gore() {
        return FroggyClientConfig.gore();
    }

    /** Este corpo tem sangue grudado (e o gore deixa aparecer). */
    public static boolean has(Entity e) {
        Stain s = STAINS.get(e.getId());
        return s != null && s.total > 0.5F && gore().skinStains();
    }

    /** Os ids dos corpos sujos agora (pra quem desenha o Lookout3D por conta própria). */
    public static Iterable<Integer> stained() {
        return STAINS.keySet();
    }

    /**
     * Um golpe acertou: espirra sangue na região, mais quanto maior o "dano" (0,3 = arranhão ... 2 = arrancou) e o
     * nível de gore. As gotas mais longe do centro escorrem pra baixo.
     */
    public static void splash(Entity e, Region region, float damage) {
        GoreLevel g = gore();
        if (!g.skinStains() || damage <= 0F) return;
        Stain s = STAINS.computeIfAbsent(e.getId(), k -> new Stain());
        float amount = damage * g.amount;
        int drops = Mth.clamp((int) (5 + 14 * amount), 3, 60);
        // o borrão cresce com o golpe (em pixels da textura) e as gotas de fora escorrem pra baixo
        float radius = 0.9F + 2.2F * Math.min(2.5F, amount);
        int color = 0x8A0000 + (RNG.nextInt(30) << 16);
        int area = 0;
        for (int[] rc : region.rects) area += (rc[2] - rc[0]) * (rc[3] - rc[1]);
        for (int[] rc : region.rects) {
            int n = Math.max(1, Math.round(drops * (rc[2] - rc[0]) * (rc[3] - rc[1]) / (float) area));
            float cx = rc[0] + (rc[2] - rc[0]) * (0.2F + 0.6F * RNG.nextFloat());
            float cy = rc[1] + (rc[3] - rc[1]) * (0.2F + 0.6F * RNG.nextFloat());
            for (int i = 0; i < n; i++) {
                float ang = RNG.nextFloat() * Mth.TWO_PI;
                float r = radius * (float) Math.sqrt(RNG.nextFloat());
                int tx = Mth.floor(cx + r * Mth.cos(ang)), ty = Mth.floor(cy + r * Mth.sin(ang));
                if (tx < rc[0] || tx >= rc[2] || ty < rc[1] || ty >= rc[3]) continue;
                int drip = r > radius * 0.6F && RNG.nextFloat() < 0.35F
                        ? 1 + RNG.nextInt(Math.max(1, (int) (2 * amount) + 1)) : 0;
                for (int d = 0; d <= drip && ty + d < rc[3]; d++) {
                    paint(s, tx, ty + d, color, d == 0 ? 0.55F + 0.3F * RNG.nextFloat() : 0.45F);
                }
            }
        }
        s.total += amount;
        s.lastHit = e.level().getGameTime();
    }

    /** Põe sangue num pixel: mais sangue = mais opaco e mais escuro (seco por cima). */
    private static void paint(Stain s, int tx, int ty, int rgb, float add) {
        if (tx < 0 || ty < 0 || tx >= N || ty >= N) return;
        int o = BloodStains.outerOf(tx, ty);
        int i = o >= 0 ? o : ty * N + tx;
        int old = s.argb[i];
        float a = Math.min(0.95F, (old >>> 24) / 255F + add);
        float dark = (old >>> 24) > 0 ? 0.88F : 1F;
        int r = (int) (((rgb >> 16) & 255) * dark), gC = (int) (((rgb >> 8) & 255) * dark), b = (int) ((rgb & 255) * dark);
        s.argb[i] = ((int) (a * 255F) << 24) | (r << 16) | (gC << 8) | b;
    }

    /** Some devagar (depois de 1 min sem apanhar, em 1 min); some na hora se o corpo sumiu do mundo. */
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || STAINS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            STAINS.clear();
            return;
        }
        if (mc.level.getGameTime() % 20 != 0) return;
        long now = mc.level.getGameTime();
        for (Iterator<Map.Entry<Integer, Stain>> it = STAINS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Stain> en = it.next();
            Entity e = mc.level.getEntity(en.getKey());
            Stain s = en.getValue();
            if (e == null || e.isRemoved()) {
                it.remove();
                continue;
            }
            // na água ou na chuva sai rápido (em uns 3 s), até no Extremo; seco, some depois de 1 min sem apanhar
            boolean wet = e.isInWaterRainOrBubble();
            if (!wet && (gore().stainsStick() || now - s.lastHit < 1200)) continue;
            int fade = wet ? 80 : 5;
            boolean any = false;
            for (int i = 0; i < s.argb.length; i++) {
                int a = s.argb[i] >>> 24;
                if (a == 0) continue;
                a = Math.max(0, a - fade);
                s.argb[i] = a == 0 ? 0 : (a << 24) | (s.argb[i] & 0xFFFFFF);
                any |= a > 0;
            }
            if (!any) it.remove();
        }
    }

    // ---------------------------------------------------------------- desenhar

    /** Um gravador de faces pra um corpo sujo (null = limpo). Mande as faces do modelo e depois chame flush. */
    @Nullable
    public static Recorder recorder(Entity e, ResourceLocation texture) {
        Stain s = STAINS.get(e.getId());
        if (s == null || s.total < 0.5F || !gore().skinStains() || e.isInvisible()) return null;
        // um gravador só, reaproveitado (nada de memória nova a cada quadro); ocupado = um novo
        Recorder r = SHARED.busy ? new Recorder() : SHARED;
        return r.begin(s, SkinAlpha.of(texture));
    }

    /**
     * Recebe as faces de um modelo (o VertexConsumer que o modelo usa pra desenhar, nos dois jeitos: o completo de uma
     * vez e o encadeado) e guarda um quadradinho por pixel sujo, um fio pra fora da face.
     */
    public static final class Recorder implements VertexConsumer {
        private static final float LIFT = 0.004F;
        private Stain stain;
        /** Gravando (entre recorder() e flush()). */
        private boolean busy;
        /** Onde a textura tem pixel (null = não deu pra ler: tudo na pele). */
        @Nullable
        private boolean[] opaque;
        private final float[] x = new float[4], y = new float[4], z = new float[4], u = new float[4], v = new float[4];
        private float nx, ny, nz;
        private int light, overlay;
        private int n;
        /** Os quadradinhos: x, y, z, nx, ny, nz, cor, luz, overlay (4 cantos cada). */
        private float[] out = new float[9 * 4 * 256];
        private int used;
        // o vértice encadeado sendo montado
        private float cx, cy, cz, cu, cv, cnx, cny, cnz;
        private int cl, co;

        Recorder() {
        }

        private Recorder begin(Stain s, @Nullable boolean[] opaque) {
            this.stain = s;
            this.opaque = opaque;
            this.n = 0;
            this.used = 0;
            this.busy = true;
            return this;
        }

        /** O sangue que vai neste pixel da face (0 = nada): na camada de fora onde ela tem pixel, senão na pele. */
        private int color(int tx, int ty) {
            if (tx < 0 || ty < 0 || tx >= N || ty >= N) return 0;
            int o = BloodStains.outerOf(tx, ty);
            if (o >= 0) {
                if (opaque != null && (opaque[o] || !opaque[ty * N + tx])) return 0;
                return stain.argb[o];
            }
            int i = ty * N + tx;
            return opaque != null && opaque[i] ? stain.argb[i] : 0;
        }

        @Override
        public void vertex(float px, float py, float pz, float r, float g, float b, float a, float tu, float tv, int ov,
                           int li, float qx, float qy, float qz) {
            push(px, py, pz, tu, tv, ov, li, qx, qy, qz);
        }

        private void push(float px, float py, float pz, float tu, float tv, int ov, int li, float qx, float qy, float qz) {
            x[n] = px;
            y[n] = py;
            z[n] = pz;
            u[n] = tu;
            v[n] = tv;
            nx = qx;
            ny = qy;
            nz = qz;
            light = li;
            overlay = ov;
            if (++n == 4) {
                n = 0;
                face();
            }
        }

        private int corner(float cu0, float cv0) {
            for (int i = 0; i < 4; i++) {
                if (Math.abs(u[i] - cu0) < 1.0E-4F && Math.abs(v[i] - cv0) < 1.0E-4F) return i;
            }
            return -1;
        }

        private void face() {
            float u0 = Math.min(Math.min(u[0], u[1]), Math.min(u[2], u[3])), u1 = Math.max(Math.max(u[0], u[1]), Math.max(u[2], u[3]));
            float v0 = Math.min(Math.min(v[0], v[1]), Math.min(v[2], v[3])), v1 = Math.max(Math.max(v[0], v[1]), Math.max(v[2], v[3]));
            int a = corner(u0, v0), b = corner(u1, v0), c = corner(u1, v1), d = corner(u0, v1);
            if (a < 0 || b < 0 || c < 0 || d < 0) return;
            int tx0 = Math.round(u0 * N), tx1 = Math.round(u1 * N), ty0 = Math.round(v0 * N), ty1 = Math.round(v1 * N);
            if (tx1 <= tx0 || ty1 <= ty0) return;
            float w = tx1 - tx0, h = ty1 - ty0;
            for (int ty = ty0; ty < ty1; ty++) {
                for (int tx = tx0; tx < tx1; tx++) {
                    if (tx < 0 || ty < 0 || tx >= N || ty >= N) continue;
                    int argb = color(tx, ty);
                    if ((argb >>> 24) == 0) continue;
                    float s0 = (tx - tx0) / w, s1 = (tx + 1 - tx0) / w, t0 = (ty - ty0) / h, t1 = (ty + 1 - ty0) / h;
                    put(a, b, c, d, s0, t0, argb);
                    put(a, b, c, d, s1, t0, argb);
                    put(a, b, c, d, s1, t1, argb);
                    put(a, b, c, d, s0, t1, argb);
                }
            }
        }

        private void put(int a, int b, int c, int d, float s, float t, int argb) {
            if (used + 9 > out.length) out = java.util.Arrays.copyOf(out, out.length * 2);
            out[used++] = Mth.lerp(t, Mth.lerp(s, x[a], x[b]), Mth.lerp(s, x[d], x[c])) + nx * LIFT;
            out[used++] = Mth.lerp(t, Mth.lerp(s, y[a], y[b]), Mth.lerp(s, y[d], y[c])) + ny * LIFT;
            out[used++] = Mth.lerp(t, Mth.lerp(s, z[a], z[b]), Mth.lerp(s, z[d], z[c])) + nz * LIFT;
            out[used++] = nx;
            out[used++] = ny;
            out[used++] = nz;
            out[used++] = Float.intBitsToFloat(argb);
            out[used++] = Float.intBitsToFloat(light);
            out[used++] = Float.intBitsToFloat(overlay);
        }

        /** Solta os quadradinhos guardados (uma troca de buffer só, no fim). */
        public void flush(MultiBufferSource buffers) {
            busy = false;
            if (used == 0) return;
            VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(DOT));
            for (int i = 0; i < used; i += 9) {
                int argb = Float.floatToRawIntBits(out[i + 6]);
                vc.vertex(out[i], out[i + 1], out[i + 2], ((argb >> 16) & 255) / 255F, ((argb >> 8) & 255) / 255F,
                        (argb & 255) / 255F, (argb >>> 24) / 255F, 0.5F, 0.5F, Float.floatToRawIntBits(out[i + 8]),
                        Float.floatToRawIntBits(out[i + 7]), out[i + 3], out[i + 4], out[i + 5]);
            }
            used = 0;
        }

        /** Desiste sem desenhar (o desenho deu erro no meio). */
        public void discard() {
            busy = false;
            used = 0;
        }

        // o jeito encadeado (vertex().color().uv().overlayCoords().uv2().normal().endVertex())
        @Override
        public VertexConsumer vertex(double px, double py, double pz) {
            cx = (float) px;
            cy = (float) py;
            cz = (float) pz;
            return this;
        }

        @Override
        public VertexConsumer color(int r, int g, int b, int a) {
            return this;
        }

        @Override
        public VertexConsumer uv(float tu, float tv) {
            cu = tu;
            cv = tv;
            return this;
        }

        @Override
        public VertexConsumer overlayCoords(int ou, int ov) {
            co = ou | (ov << 16);
            return this;
        }

        @Override
        public VertexConsumer uv2(int lu, int lv) {
            cl = lu | (lv << 16);
            return this;
        }

        @Override
        public VertexConsumer normal(float qx, float qy, float qz) {
            cnx = qx;
            cny = qy;
            cnz = qz;
            return this;
        }

        @Override
        public void endVertex() {
            push(cx, cy, cz, cu, cv, co, cl, cnx, cny, cnz);
        }

        @Override
        public void defaultColor(int r, int g, int b, int a) {
        }

        @Override
        public void unsetDefaultColor() {
        }
    }

    /** Joga fora tudo que recebe. */
    private static final VertexConsumer NOWHERE = new VertexConsumer() {
        @Override
        public VertexConsumer vertex(double px, double py, double pz) {
            return this;
        }

        @Override
        public VertexConsumer color(int r, int g, int b, int a) {
            return this;
        }

        @Override
        public VertexConsumer uv(float tu, float tv) {
            return this;
        }

        @Override
        public VertexConsumer overlayCoords(int ou, int ov) {
            return this;
        }

        @Override
        public VertexConsumer uv2(int lu, int lv) {
            return this;
        }

        @Override
        public VertexConsumer normal(float qx, float qy, float qz) {
            return this;
        }

        @Override
        public void endVertex() {
        }

        @Override
        public void defaultColor(int r, int g, int b, int a) {
        }

        @Override
        public void unsetDefaultColor() {
        }
    };

    /**
     * Um MultiBufferSource que não desenha nada: só manda as faces do PRIMEIRO tipo de desenho pedido (o corpo) pro
     * gravador. Pra passar o modelo de novo só pra achar onde fica o sangue, sem desenhar o corpo duas vezes.
     */
    public static MultiBufferSource capture(Recorder rec) {
        return new MultiBufferSource() {
            @Nullable
            private RenderType first;

            @Override
            public VertexConsumer getBuffer(RenderType type) {
                if (first == null) first = type;
                return type == first ? rec : NOWHERE;
            }
        };
    }

    /**
     * Um MultiBufferSource que, além de desenhar normal, manda as faces do PRIMEIRO tipo de desenho pedido (a textura
     * do corpo; as camadas de sangue/brilho por cima repetem a mesma geometria) pro gravador. Pra desenhar o
     * Lookout3D com o renderer dele e pegar as faces junto.
     */
    public static MultiBufferSource tee(MultiBufferSource real, Recorder rec) {
        return new MultiBufferSource() {
            @Nullable
            private RenderType first;

            @Override
            public VertexConsumer getBuffer(RenderType type) {
                VertexConsumer base = real.getBuffer(type);
                if (first == null) first = type;
                if (type != first) return base;
                return new VertexConsumer() {
                    @Override
                    public VertexConsumer vertex(double px, double py, double pz) {
                        base.vertex(px, py, pz);
                        rec.vertex(px, py, pz);
                        return this;
                    }

                    @Override
                    public VertexConsumer color(int r, int g, int b, int a) {
                        base.color(r, g, b, a);
                        return this;
                    }

                    @Override
                    public VertexConsumer uv(float tu, float tv) {
                        base.uv(tu, tv);
                        rec.uv(tu, tv);
                        return this;
                    }

                    @Override
                    public VertexConsumer overlayCoords(int ou, int ov) {
                        base.overlayCoords(ou, ov);
                        rec.overlayCoords(ou, ov);
                        return this;
                    }

                    @Override
                    public VertexConsumer uv2(int lu, int lv) {
                        base.uv2(lu, lv);
                        rec.uv2(lu, lv);
                        return this;
                    }

                    @Override
                    public VertexConsumer normal(float qx, float qy, float qz) {
                        base.normal(qx, qy, qz);
                        rec.normal(qx, qy, qz);
                        return this;
                    }

                    @Override
                    public void endVertex() {
                        base.endVertex();
                        rec.endVertex();
                    }

                    @Override
                    public void vertex(float px, float py, float pz, float r, float g, float b, float a, float tu,
                                       float tv, int ov, int li, float qx, float qy, float qz) {
                        base.vertex(px, py, pz, r, g, b, a, tu, tv, ov, li, qx, qy, qz);
                        rec.vertex(px, py, pz, r, g, b, a, tu, tv, ov, li, qx, qy, qz);
                    }

                    @Override
                    public void defaultColor(int r, int g, int b, int a) {
                        base.defaultColor(r, g, b, a);
                    }

                    @Override
                    public void unsetDefaultColor() {
                        base.unsetDefaultColor();
                    }
                };
            }
        };
    }
}
