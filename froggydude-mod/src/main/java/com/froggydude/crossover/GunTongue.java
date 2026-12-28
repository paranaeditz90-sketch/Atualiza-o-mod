/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.crossover;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A língua viva na cena da escopeta (LM 28/12: "Consegue ser cirúrgico na língua? Ela fica muito parada, como se nem tivesse ação pelo
 * froggydude assim como no vídeo"). Medida quadro a quadro no vídeo dele: ela sobe em gomos e balança como cobra; no tiro a ponta estoura e
 * ela encolhe num toco em 2 ticks; cresce de novo em zigue-zague em uns 8; e desce em chicotada pra cima dele. É imune: sempre volta.
 *
 * <p>A mesma conta no servidor (onde a ponta estoura) e no desenho (client.GunTongueRender, client.cutscene.HeldPose).</p>
 */
public final class GunTongue {

    public static final int GOMOS = 5;
    /** Quando ela começa a sair e quando já voltou inteira pra boca. */
    public static final float OUT = 11F, IN = 65F;

    /**
     * Tick, comprimento (blocos, com os dois a 5 de distância), ângulo na boca e na ponta (graus: 0 = reto pra cima do Lookout3D, 90 = pro
     * alto, mais que 90 = pra trás).
     */
    private static final float[][] KEYS = {
            {11F, 0F, 20F, 20F},
            {13F, 1.4F, 18F, 40F},    // sai da boca
            {16F, 3.4F, 48F, 100F},   // e sobe
            {19F, 4.8F, 72F, 112F},
            {22F, 5.0F, 62F, 66F},    // inclina pra ele
            {24F, 4.8F, 44F, 34F},    // tiro 1, na descida
            {25.2F, 2.8F, 62F, 58F},
            {26.4F, 0.9F, 88F, 84F},  // o toco
            {28F, 1.7F, 62F, 138F},   // zigue-zague crescendo
            {29.6F, 2.5F, 96F, 40F},
            {31.2F, 3.5F, 40F, 4F},
            {33F, 3.9F, 9F, -6F},     // chicotada na horizontal: tiro 2, na boca do cano
            {34.2F, 1.9F, 14F, 30F},
            {35.4F, 1.2F, 50F, 84F},
            {37.2F, 2.6F, 86F, 18F},  // o gancho por cima
            {39.2F, 4.4F, 104F, 78F},
            {40.8F, 4.9F, 96F, 104F}, // toda pra trás
            {42F, 4.8F, 66F, 40F},    // tiro 3, voltando
            {43.2F, 2.7F, 30F, 8F},
            {44.6F, 0.9F, 84F, 80F},  // o toco outra vez
            {46.6F, 1.8F, 116F, 48F},
            {49F, 3.4F, 100F, 128F},
            {52F, 5.0F, 84F, 96F},    // inteira de novo, como se nada
            {55F, 5.1F, 58F, 72F},
            {57F, 5.3F, 36F, 32F},
            {58.4F, 5.6F, 29F, 2F}, // a última chicotada passa por cima da cabeça dele
            {60.4F, 4.2F, 40F, 74F},
            {62.6F, 1.8F, 50F, 86F},
            {65F, 0F, 30F, 30F},
    };

    private GunTongue() {
    }

    public static boolean out(float t) {
        return t > OUT && t < IN;
    }

    /** {comprimento, ângulo na boca, ângulo na ponta} agora (curva suave passando pelas chaves). */
    public static float[] at(float t) {
        int n = KEYS.length;
        if (t <= KEYS[0][0]) return new float[] {KEYS[0][1], KEYS[0][2], KEYS[0][3]};
        if (t >= KEYS[n - 1][0]) return new float[] {KEYS[n - 1][1], KEYS[n - 1][2], KEYS[n - 1][3]};
        int i = 0;
        while (KEYS[i + 1][0] <= t) i++;
        float[] a = KEYS[Math.max(0, i - 1)], b = KEYS[i], c = KEYS[i + 1], d = KEYS[Math.min(n - 1, i + 2)];
        float k = (t - b[0]) / (c[0] - b[0]);
        float[] out = new float[3];
        for (int j = 0; j < 3; j++) out[j] = Mth.catmullrom(k, a[j + 1], b[j + 1], c[j + 1], d[j + 1]);
        out[0] = Math.max(0F, out[0]);
        return out;
    }

    /** O quanto a cabeça dele levanta (graus): quase sempre encara o Lookout3D; só vai pra trás quando a língua vai (medido no vídeo). */
    public static float head(float t) {
        float up = at(t)[1];
        return up < 90F ? Math.max(-6F, up * 0.3F) : Math.min(58F, 27F + (up - 90F) * 1.7F);
    }

    /** O balanço pros lados (graus, na ponta; + = pra esquerda dele). */
    public static float sway(float t) {
        return 30F * Mth.sin(t * 0.33F) + 10F * Mth.sin(t * 0.81F + 1F);
    }

    /**
     * Os pontos da língua, da boca (0,0,0) até a ponta: {pra frente, pra cima, pro lado esquerdo dele} em blocos. dist = a distância entre os
     * dois (a chicotada chega no cano dele de qualquer distância).
     */
    public static float[][] points(float t, float dist) {
        float[] k = at(t);
        float step = k[0] * Mth.clamp((dist - 1.3F) / 3.7F, 0.75F, 1.45F) / GOMOS, sway = sway(t);
        float[][] p = new float[GOMOS + 1][3];
        for (int i = 0; i < GOMOS; i++) {
            float s = (i + 0.5F) / GOMOS;
            // a onda corre da boca pra ponta, maior na ponta
            float a = Mth.lerp((float) Math.pow(s, 0.85D), k[1], k[2]) + (6F + 20F * s) * Mth.sin(i * 1.7F - t * 0.85F);
            if (i == 0) a = Mth.lerp(0.35F, head(t) + 8F, a); // sai reto da boca e dobra na primeira junta
            a *= Mth.DEG_TO_RAD;
            float side = sway * s * Mth.DEG_TO_RAD + 0.24F * s * Mth.sin(i * 1.3F - t * 0.6F);
            float c = Mth.cos(side);
            p[i + 1][0] = p[i][0] + step * Mth.cos(a) * c;
            p[i + 1][1] = p[i][1] + step * Mth.sin(a) * c;
            p[i + 1][2] = p[i][2] + step * Mth.sin(side);
        }
        return p;
    }

    /** Um ponto dela no mundo: from = a boca, fwd = pra onde ele olha (no chão). */
    public static Vec3 world(Vec3 from, Vec3 fwd, float[] p) {
        return from.add(fwd.x * p[0] + fwd.z * p[2], p[1], fwd.z * p[0] - fwd.x * p[2]);
    }
}
