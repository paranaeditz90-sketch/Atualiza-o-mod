/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.client.cutscene;

import com.froggydude.entity.FroggydudeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationProcessor;

import javax.annotation.Nullable;

/**
 * (v0.7.106, LM 13/12: "o froggydude mod vai ter as mesmas animações que o jogador tem quando lookout3d pega ele")
 * O FroggyDude agarrado pelo Lookout3D, desenhado igual ao jogador nos golpes do mod dele.
 *
 * Como foi medido: o jogador levou cada golpe no jogo (cinetest MovesScene) e, a cada quadro, foi anotado onde o corpo
 * dele estava em relação ao Lookout3D (os pés: na frente, do lado, em cima) e pra onde o corpo apontava. As chaves
 * abaixo são essa medida, de tick em tick nos trechos rápidos (o giro por cima da cabeça) e espaçadas nos parados,
 * no tempo do golpe (tick 0 = o golpe começou). O corpo inteiro vai pra lá (FroggydudeRenderer.applyRotations), e os
 * braços, pernas e cabeça se debatem como os do jogador (limbs, aqui; FroggydudeModel).
 *
 * Referencial das chaves: o Lookout3D olhando pra -z (o mesmo do modelo antes de virar pro rumo dele): f = pra frente
 * dele, s = pro lado direito dele, u = pra cima; o giro (x, y, z, w) é o do corpo nesse referencial (em pé de frente
 * pra ele = 180° em Y).
 */
public final class HeldPose {

    /** Os golpes (FroggydudeEntity.heldMove): no chão (pisão, salto e soco), abraço, socos, erguer e esmagar, girar. */
    public static final int STOMP = 1, PIN = 2, POWERHOLD = 3, BARRAGE = 4, SLAM = 5, SWING = 6;

    private HeldPose() {
    }

    // t, f, s, u, qx, qy, qz, qw
    private static final float[] STOMP_K = {
            0F, -0.05F, -0.00F, 0.01F, -0.000F, -0.999F, 0.046F, -0.001F,
            1F, -0.07F, -0.00F, 0.02F, -0.000F, -0.996F, 0.087F, -0.001F,
            2F, -0.11F, -0.00F, 0.03F, -0.000F, -0.983F, 0.185F, -0.001F,
            3F, -0.25F, -0.00F, 0.08F, -0.000F, -0.899F, 0.437F, -0.001F,
            4F, -0.33F, -0.00F, 0.10F, -0.001F, -0.837F, 0.547F, -0.001F,
            5F, -0.44F, -0.00F, 0.12F, -0.001F, -0.772F, 0.636F, -0.001F,
            6F, -0.55F, -0.00F, 0.14F, -0.001F, -0.708F, 0.706F, -0.001F,
            8F, -0.55F, -0.00F, 0.14F, -0.001F, -0.707F, 0.707F, -0.001F,
            63F, -0.55F, -0.00F, 0.14F, -0.001F, -0.707F, 0.707F, -0.001F,
            66F, -0.55F, -0.00F, 0.14F, -0.001F, -0.707F, 0.707F, -0.001F,
            70F, -0.55F, -0.00F, 0.14F, -0.001F, -0.707F, 0.707F, -0.001F,
            96F, -0.50F, -0.00F, 0.16F, 0.048F, -0.705F, 0.705F, -0.049F,
            100F, -0.51F, -0.00F, 0.16F, 0.046F, -0.705F, 0.706F, -0.048F,
            104F, -0.55F, -0.00F, 0.14F, -0.001F, -0.707F, 0.707F, -0.001F,
            141F, -0.55F, -0.00F, 0.14F, -0.001F, -0.707F, 0.707F, -0.001F,
    };
    private static final float[] PIN_K = {
            25F, 1.02F, -0.13F, 0.01F, 0.006F, -0.993F, 0.059F, 0.106F,
            26F, 0.73F, -0.06F, 0.02F, 0.008F, -0.991F, 0.102F, 0.083F,
            27F, 0.46F, -0.01F, 0.03F, 0.010F, -0.985F, 0.158F, 0.062F,
            28F, 0.07F, 0.02F, 0.05F, 0.010F, -0.955F, 0.294F, 0.034F,
            29F, -0.15F, 0.02F, 0.07F, 0.008F, -0.922F, 0.386F, 0.019F,
            30F, -0.45F, 0.01F, 0.10F, 0.001F, -0.849F, 0.529F, 0.004F,
            31F, -0.68F, -0.01F, 0.13F, -0.003F, -0.750F, 0.662F, -0.003F,
            32F, -0.74F, -0.01F, 0.14F, -0.003F, -0.707F, 0.707F, -0.003F,
            34F, -0.74F, -0.01F, 0.14F, -0.003F, -0.707F, 0.707F, -0.003F,
            64F, -0.74F, -0.01F, 0.14F, -0.003F, -0.707F, 0.707F, -0.003F,
    };
    private static final float[] POWERHOLD_K = {
            0F, 0.01F, 0.00F, 0.00F, -0.000F, -1.000F, 0.005F, -0.005F,
            2F, 0.03F, 0.00F, 0.00F, -0.000F, -1.000F, 0.017F, -0.005F,
            4F, 0.09F, 0.00F, 0.00F, -0.000F, -0.999F, 0.044F, -0.005F,
            18F, 0.09F, 0.00F, 0.00F, -0.000F, -0.999F, 0.043F, -0.005F,
            20F, 0.03F, 0.00F, 0.00F, -0.001F, -1.000F, 0.027F, -0.005F,
            22F, -0.03F, 0.02F, 0.01F, -0.020F, -0.998F, 0.054F, -0.006F,
            24F, -0.06F, 0.05F, 0.01F, -0.047F, -0.995F, 0.085F, -0.009F,
            26F, -0.06F, 0.05F, 0.04F, -0.043F, -0.992F, 0.121F, -0.010F,
            28F, -0.06F, 0.02F, 0.05F, -0.020F, -0.991F, 0.131F, -0.007F,
            30F, -0.06F, -0.01F, 0.02F, 0.011F, -0.995F, 0.101F, -0.003F,
            32F, -0.06F, -0.05F, 0.01F, 0.038F, -0.996F, 0.087F, -0.001F,
            34F, -0.06F, -0.06F, 0.03F, 0.049F, -0.992F, 0.114F, 0.001F,
            36F, -0.06F, -0.05F, 0.05F, 0.040F, -0.990F, 0.134F, 0.001F,
            38F, -0.06F, -0.02F, 0.03F, 0.015F, -0.994F, 0.109F, -0.003F,
            40F, -0.06F, 0.01F, 0.01F, -0.011F, -0.996F, 0.088F, -0.005F,
            42F, -0.06F, 0.04F, 0.02F, -0.037F, -0.994F, 0.101F, -0.008F,
            44F, -0.06F, 0.06F, 0.05F, -0.049F, -0.990F, 0.130F, -0.011F,
            46F, -0.06F, 0.05F, 0.04F, -0.041F, -0.992F, 0.121F, -0.010F,
            48F, -0.06F, 0.02F, 0.02F, -0.017F, -0.996F, 0.091F, -0.006F,
            50F, -0.06F, -0.01F, 0.01F, 0.009F, -0.996F, 0.090F, -0.004F,
            52F, -0.06F, -0.03F, 0.03F, 0.028F, -0.993F, 0.111F, -0.001F,
            54F, -0.06F, -0.06F, 0.05F, 0.046F, -0.990F, 0.134F, 0.002F,
            56F, -0.06F, -0.06F, 0.03F, 0.046F, -0.993F, 0.113F, 0.001F,
            58F, -0.06F, -0.03F, 0.01F, 0.027F, -0.996F, 0.086F, -0.002F,
            60F, -0.06F, 0.00F, 0.02F, -0.003F, -0.995F, 0.103F, -0.005F,
            62F, -0.06F, 0.04F, 0.05F, -0.032F, -0.991F, 0.132F, -0.009F,
            64F, -0.06F, 0.06F, 0.04F, -0.049F, -0.992F, 0.119F, -0.010F,
            66F, -0.06F, 0.05F, 0.01F, -0.046F, -0.995F, 0.088F, -0.009F,
            68F, -0.06F, 0.03F, 0.02F, -0.025F, -0.995F, 0.096F, -0.007F,
            70F, -0.06F, -0.01F, 0.04F, 0.006F, -0.992F, 0.129F, -0.004F,
            72F, -0.06F, -0.05F, 0.04F, 0.041F, -0.992F, 0.116F, 0.000F,
            74F, -0.06F, -0.06F, 0.01F, 0.049F, -0.995F, 0.087F, -0.000F,
            76F, -0.06F, -0.05F, 0.02F, 0.037F, -0.994F, 0.100F, -0.001F,
            78F, -0.06F, -0.01F, 0.05F, 0.010F, -0.991F, 0.131F, -0.003F,
            80F, -0.06F, 0.02F, 0.04F, -0.021F, -0.992F, 0.123F, -0.007F,
            82F, -0.06F, 0.05F, 0.01F, -0.044F, -0.995F, 0.090F, -0.009F,
            84F, -0.06F, 0.06F, 0.02F, -0.049F, -0.994F, 0.093F, -0.009F,
            86F, -0.06F, 0.04F, 0.04F, -0.035F, -0.991F, 0.126F, -0.009F,
            88F, -0.06F, 0.01F, 0.04F, -0.007F, -0.992F, 0.128F, -0.005F,
            90F, -0.06F, -0.03F, 0.02F, 0.025F, -0.995F, 0.096F, -0.002F,
            92F, -0.06F, -0.06F, 0.01F, 0.045F, -0.995F, 0.089F, -0.001F,
            94F, -0.06F, -0.06F, 0.04F, 0.047F, -0.992F, 0.121F, 0.001F,
            96F, -0.06F, -0.04F, 0.05F, 0.030F, -0.991F, 0.132F, -0.000F,
            98F, -0.06F, -0.00F, 0.02F, 0.001F, -0.995F, 0.102F, -0.004F,
            100F, -0.06F, 0.03F, 0.01F, -0.029F, -0.996F, 0.086F, -0.007F,
            102F, -0.06F, 0.06F, 0.03F, -0.047F, -0.992F, 0.113F, -0.010F,
            104F, -0.06F, 0.06F, 0.05F, -0.047F, -0.990F, 0.133F, -0.011F,
            106F, -0.06F, 0.05F, 0.04F, -0.041F, -0.988F, 0.147F, -0.009F,
            108F, -0.07F, 0.05F, 0.04F, -0.039F, -0.988F, 0.149F, -0.009F,
            110F, -0.22F, 0.02F, -0.17F, 0.013F, -0.974F, 0.228F, 0.003F,
            112F, -0.35F, -0.00F, -0.34F, 0.056F, -0.950F, 0.308F, 0.014F,
            114F, -0.41F, -0.00F, -0.19F, 0.063F, -0.896F, 0.438F, 0.033F,
            116F, -0.54F, -0.01F, 0.14F, 0.073F, -0.715F, 0.692F, 0.071F,
            118F, -0.55F, -0.00F, 0.21F, 0.073F, -0.703F, 0.703F, 0.073F,
            160F, -0.55F, -0.00F, 0.14F, 0.073F, -0.703F, 0.703F, 0.073F,
    };
    private static final float[] BARRAGE_K = {
            6F, 1.25F, -0.13F, 0.00F, 0.001F, -0.999F, 0.030F, 0.045F,
            8F, 1.01F, -0.02F, 0.00F, -0.008F, -0.999F, 0.053F, 0.009F,
            10F, 1.03F, -0.02F, 0.00F, -0.017F, -0.997F, 0.078F, 0.009F,
            12F, 1.03F, -0.02F, 0.00F, 0.010F, -0.997F, 0.080F, 0.011F,
            14F, 1.03F, -0.02F, 0.00F, 0.016F, -0.996F, 0.082F, 0.012F,
            16F, 1.03F, -0.02F, 0.00F, 0.018F, -0.996F, 0.088F, 0.012F,
            18F, 1.03F, -0.02F, 0.00F, 0.017F, -0.996F, 0.082F, 0.012F,
            20F, 1.02F, -0.02F, 0.00F, 0.015F, -0.997F, 0.076F, 0.011F,
            22F, 1.03F, -0.02F, 0.00F, -0.014F, -0.995F, 0.094F, 0.009F,
            24F, 1.03F, -0.02F, 0.00F, -0.008F, -0.996F, 0.088F, 0.009F,
            26F, 1.02F, -0.02F, 0.00F, -0.002F, -0.997F, 0.081F, 0.010F,
            28F, 1.03F, -0.02F, 0.00F, -0.006F, -0.995F, 0.099F, 0.010F,
            30F, 1.03F, -0.02F, 0.00F, -0.003F, -0.996F, 0.093F, 0.010F,
            32F, 1.02F, -0.02F, 0.00F, -0.001F, -0.996F, 0.087F, 0.010F,
            34F, 1.03F, -0.02F, 0.00F, 0.027F, -0.994F, 0.104F, 0.013F,
            36F, 1.03F, -0.02F, 0.00F, -0.003F, -0.995F, 0.098F, 0.009F,
            38F, 1.02F, -0.02F, 0.00F, -0.014F, -0.996F, 0.092F, 0.009F,
    };
    private static final float[] SLAM_K = {
            26F, 1.29F, -0.02F, -0.06F, -0.001F, 0.995F, -0.099F, -0.008F,
            36F, 1.17F, -0.02F, 0.01F, -0.001F, 0.993F, -0.119F, -0.008F,
            36F, 1.17F, -0.02F, 0.01F, -0.001F, 0.993F, -0.119F, -0.008F,
            37F, 0.95F, -0.01F, 0.05F, -0.002F, 0.958F, -0.287F, -0.007F,
            38F, 0.49F, -0.01F, 0.21F, 0.006F, 0.743F, -0.670F, -0.018F,
            39F, 0.48F, -0.01F, 0.39F, 0.029F, 0.751F, -0.659F, -0.046F,
            40F, 0.53F, -0.01F, 0.74F, 0.069F, 0.802F, -0.583F, -0.108F,
            41F, 0.55F, -0.01F, 0.88F, 0.082F, 0.819F, -0.551F, -0.135F,
            42F, 0.60F, -0.01F, 1.06F, 0.095F, 0.838F, -0.509F, -0.170F,
            43F, 0.62F, -0.01F, 1.08F, 0.097F, 0.841F, -0.502F, -0.176F,
            44F, 0.67F, -0.01F, 1.02F, 0.093F, 0.834F, -0.519F, -0.162F,
            45F, 0.69F, -0.01F, 0.92F, 0.086F, 0.824F, -0.541F, -0.144F,
            46F, 0.74F, -0.01F, 0.64F, 0.058F, 0.788F, -0.606F, -0.089F,
            47F, 0.76F, -0.01F, 0.46F, 0.038F, 0.761F, -0.645F, -0.057F,
            48F, 0.80F, -0.01F, 0.18F, -0.004F, 0.701F, -0.713F, -0.007F,
            49F, 0.80F, -0.01F, 0.24F, -0.006F, 0.683F, -0.731F, -0.005F,
            50F, 0.80F, -0.01F, 0.32F, -0.006F, 0.663F, -0.749F, -0.005F,
            51F, 0.80F, -0.01F, 0.36F, -0.006F, 0.653F, -0.757F, -0.005F,
            52F, 0.80F, -0.01F, 0.33F, -0.006F, 0.661F, -0.750F, -0.005F,
            53F, 0.80F, -0.01F, 0.25F, -0.006F, 0.679F, -0.734F, -0.005F,
            54F, 0.80F, -0.01F, 0.17F, -0.005F, 0.700F, -0.714F, -0.005F,
            55F, 0.80F, -0.01F, 0.14F, -0.005F, 0.707F, -0.707F, -0.005F,
            56F, 0.80F, -0.01F, 0.14F, -0.005F, 0.707F, -0.707F, -0.005F,
            57F, 0.80F, -0.01F, 0.14F, -0.005F, 0.707F, -0.707F, -0.005F,
            58F, 0.80F, -0.01F, 0.14F, -0.005F, 0.711F, -0.704F, -0.005F,
            59F, 0.82F, -0.01F, 0.13F, -0.005F, 0.732F, -0.681F, -0.006F,
            60F, 0.87F, -0.01F, 0.12F, -0.005F, 0.792F, -0.611F, -0.006F,
            61F, 0.94F, -0.01F, 0.10F, -0.004F, 0.860F, -0.509F, -0.007F,
            62F, 1.03F, -0.02F, 0.07F, -0.003F, 0.925F, -0.381F, -0.007F,
            63F, 1.11F, -0.02F, 0.04F, -0.002F, 0.970F, -0.244F, -0.007F,
            64F, 1.18F, -0.02F, 0.02F, -0.001F, 0.992F, -0.125F, -0.008F,
            65F, 1.23F, -0.02F, 0.01F, -0.000F, 0.999F, -0.034F, -0.008F,
            66F, 1.25F, -0.02F, 0.00F, -0.000F, 1.000F, -0.007F, -0.008F,
    };
    private static final float[] SWING_K = {
            5F, 1.25F, 0.01F, 0.00F, 0.000F, 0.999F, -0.044F, 0.005F,
            7F, 1.25F, 0.01F, 0.00F, 0.000F, 0.999F, -0.050F, 0.005F,
            8F, 1.25F, 0.01F, 0.01F, 0.010F, 1.000F, -0.024F, -0.003F,
            9F, 1.23F, 0.03F, 0.04F, 0.069F, 0.997F, 0.008F, -0.046F,
            10F, 1.15F, 0.07F, 0.28F, 0.365F, 0.898F, 0.014F, -0.246F,
            11F, 1.07F, 0.09F, 0.50F, -0.065F, 0.990F, 0.014F, 0.126F,
            12F, 0.77F, 0.10F, 1.08F, -0.532F, 0.380F, 0.047F, 0.755F,
            13F, 0.53F, 0.10F, 1.36F, -0.439F, 0.221F, 0.063F, 0.869F,
            14F, 0.03F, 0.13F, 1.65F, -0.179F, 0.122F, 0.069F, 0.974F,
            15F, -0.16F, 0.16F, 1.66F, -0.057F, 0.150F, 0.063F, 0.985F,
            16F, -0.42F, 0.26F, 1.61F, 0.163F, -0.007F, -0.004F, 0.987F,
            17F, -0.52F, 0.46F, 1.57F, 0.129F, -0.544F, -0.235F, 0.795F,
            18F, -0.52F, 0.72F, 1.48F, -0.076F, -0.786F, -0.443F, 0.425F,
            19F, -0.45F, 0.73F, 1.51F, -0.090F, -0.758F, -0.440F, 0.474F,
            20F, 0.14F, 0.22F, 1.70F, -0.077F, 0.020F, -0.031F, 0.996F,
            21F, 0.76F, 0.22F, 1.43F, -0.539F, 0.018F, -0.005F, 0.842F,
            22F, 0.96F, 0.59F, 0.50F, -0.645F, -0.190F, -0.419F, 0.610F,
            23F, 0.93F, 0.59F, 0.50F, -0.628F, -0.205F, -0.443F, 0.606F,
            24F, 0.88F, 0.55F, 0.58F, -0.674F, -0.165F, -0.397F, 0.601F,
            25F, 0.86F, 0.54F, 0.63F, -0.697F, -0.146F, -0.374F, 0.594F,
            26F, 0.86F, 0.55F, 0.84F, -0.748F, -0.110F, -0.345F, 0.556F,
            27F, 0.79F, 0.53F, 1.14F, -0.743F, -0.101F, -0.295F, 0.592F,
            28F, 0.54F, 0.43F, 1.42F, -0.564F, -0.137F, -0.202F, 0.789F,
            29F, 0.19F, 0.31F, 1.63F, -0.323F, -0.154F, -0.122F, 0.926F,
            30F, -0.08F, 0.22F, 1.68F, -0.154F, -0.148F, -0.080F, 0.974F,
            31F, -0.47F, 0.11F, 1.65F, 0.069F, -0.006F, -0.016F, 0.997F,
            32F, -0.59F, 0.07F, 1.60F, 0.144F, 0.000F, 0.017F, 0.989F,
            33F, -0.92F, 0.01F, 1.43F, 0.047F, 0.671F, 0.375F, 0.638F,
            34F, -1.02F, -0.06F, 1.36F, -0.070F, 0.806F, 0.481F, 0.337F,
            35F, -0.30F, 0.12F, 1.59F, -0.074F, 0.281F, 0.150F, 0.945F,
            36F, 0.85F, 0.14F, 1.41F, -0.531F, -0.049F, -0.009F, 0.846F,
            37F, 1.15F, -0.23F, 0.64F, -0.658F, 0.163F, 0.339F, 0.652F,
            38F, 1.12F, -0.32F, 0.43F, -0.625F, 0.205F, 0.445F, 0.607F,
            39F, 1.08F, -0.28F, 0.50F, -0.653F, 0.182F, 0.424F, 0.601F,
            40F, 1.05F, -0.26F, 0.59F, -0.687F, 0.154F, 0.397F, 0.590F,
            41F, 1.02F, -0.23F, 0.83F, -0.731F, 0.117F, 0.343F, 0.578F,
            42F, 0.92F, -0.17F, 1.14F, -0.693F, 0.112F, 0.254F, 0.665F,
            43F, 0.65F, -0.06F, 1.42F, -0.513F, 0.129F, 0.168F, 0.832F,
            44F, 0.28F, 0.06F, 1.61F, -0.283F, 0.139F, 0.103F, 0.943F,
            45F, -0.09F, 0.16F, 1.66F, -0.058F, 0.097F, 0.062F, 0.992F,
            46F, -0.41F, 0.25F, 1.61F, 0.156F, -0.007F, 0.002F, 0.988F,
            47F, -0.55F, 0.56F, 1.52F, 0.048F, -0.649F, -0.346F, 0.676F,
            48F, -0.46F, 0.72F, 1.51F, -0.083F, -0.767F, -0.436F, 0.463F,
            49F, 0.09F, 0.35F, 1.62F, -0.185F, -0.310F, -0.154F, 0.920F,
            50F, 0.88F, 0.28F, 1.29F, -0.653F, -0.001F, -0.053F, 0.756F,
            51F, 0.97F, 0.55F, 0.62F, -0.682F, -0.170F, -0.377F, 0.603F,
            52F, 0.90F, 0.57F, 0.55F, -0.659F, -0.178F, -0.412F, 0.603F,
            53F, 0.86F, 0.54F, 0.65F, -0.705F, -0.140F, -0.367F, 0.590F,
            54F, 0.86F, 0.55F, 0.79F, -0.741F, -0.114F, -0.347F, 0.564F,
            55F, 0.76F, 0.51F, 1.20F, -0.715F, -0.110F, -0.273F, 0.633F,
            56F, 0.59F, 0.45F, 1.39F, -0.595F, -0.134F, -0.209F, 0.765F,
            57F, 0.11F, 0.28F, 1.65F, -0.272F, -0.154F, -0.109F, 0.944F,
            58F, -0.16F, 0.20F, 1.68F, -0.107F, -0.143F, -0.068F, 0.982F,
            59F, -0.69F, 0.14F, 1.57F, 0.069F, 0.568F, 0.176F, 0.801F,
            60F, -0.94F, 0.11F, 1.44F, -0.018F, 0.884F, 0.362F, 0.296F,
            61F, -0.99F, -0.05F, 1.38F, -0.065F, 0.813F, 0.471F, 0.335F,
            62F, -0.51F, 0.12F, 1.61F, -0.020F, 0.362F, 0.244F, 0.899F,
            63F, 1.04F, 0.05F, 1.22F, -0.649F, -0.007F, 0.063F, 0.758F,
            64F, 1.22F, -0.24F, 0.59F, -0.705F, 0.149F, 0.332F, 0.609F,
            65F, 1.14F, -0.32F, 0.34F, -0.604F, 0.222F, 0.447F, 0.621F,
            66F, 1.13F, -0.30F, 0.37F, -0.617F, 0.211F, 0.437F, 0.619F,
            68F, 1.10F, -0.25F, 0.43F, -0.648F, 0.183F, 0.411F, 0.615F,
            70F, 1.10F, -0.25F, 0.43F, -0.648F, 0.183F, 0.411F, 0.615F,
            72F, 1.10F, -0.26F, 0.43F, -0.648F, 0.172F, 0.410F, 0.618F,
            74F, 1.20F, -0.41F, 0.36F, -0.624F, -0.075F, 0.395F, 0.670F,
            76F, 1.42F, -0.73F, 0.21F, -0.448F, -0.559F, 0.284F, 0.638F,
            78F, 1.61F, -1.01F, 0.08F, -0.195F, -0.854F, 0.123F, 0.467F,
            80F, 1.72F, -1.18F, 0.01F, -0.015F, -0.950F, 0.010F, 0.311F,
    };

    @Nullable
    private static float[] keys(int move) {
        return switch (move) {
            case STOMP -> STOMP_K;
            case PIN -> PIN_K;
            case POWERHOLD -> POWERHOLD_K;
            case BARRAGE -> BARRAGE_K;
            case SLAM -> SLAM_K;
            case SWING -> SWING_K;
            default -> null;
        };
    }

    /** {f, s, u, qx, qy, qz, qw} no tick t do golpe, ou null antes da primeira chave (ainda não foi pego). */
    @Nullable
    static float[] body(int move, float t) {
        float[] k = keys(move);
        if (k == null || k.length < 8 || t < k[0]) return null;
        int n = k.length / 8;
        if (t >= k[(n - 1) * 8]) return slice(k, n - 1, n - 1, 0F);
        int i = 0;
        while (i + 1 < n && k[(i + 1) * 8] <= t) i++;
        float a = k[i * 8], b = k[(i + 1) * 8];
        return slice(k, i, i + 1, b > a ? (t - a) / (b - a) : 0F);
    }

    private static float[] slice(float[] k, int i, int j, float w) {
        float[] out = new float[7];
        for (int c = 0; c < 3; c++) out[c] = Mth.lerp(w, k[i * 8 + 1 + c], k[j * 8 + 1 + c]);
        Quaternionf qa = new Quaternionf(k[i * 8 + 4], k[i * 8 + 5], k[i * 8 + 6], k[i * 8 + 7]);
        Quaternionf qb = new Quaternionf(k[j * 8 + 4], k[j * 8 + 5], k[j * 8 + 6], k[j * 8 + 7]);
        qa.slerp(qb, w).normalize();
        out[3] = qa.x;
        out[4] = qa.y;
        out[5] = qa.z;
        out[6] = qa.w;
        return out;
    }

    /**
     * No lugar do giro normal do corpo (FroggydudeRenderer.applyRotations): leva o corpo inteiro pras mãos de quem
     * segura. true = fez (o giro normal não entra).
     */
    public static boolean applyBody(FroggydudeEntity f, PoseStack ps, float partial) {
        int move = f.heldMove();
        if (move == 0 || move >= 0x40) return false;
        Entity l = f.level().getEntity(f.heldBy());
        if (l == null) return false;
        float time = f.heldTime(partial);
        float[] b = body(move, time);
        if (b == null) return false;
        b[2] -= sink(move) * hit(move, time)[0];
        float lyaw = Mth.rotLerp(partial, l.yRotO, l.getYRot());
        Quaternionf base = Axis.YP.rotationDegrees(180F - lyaw);
        Vector3f off = base.transform(new Vector3f(b[1], b[2], -b[0]));
        double x = Mth.lerp(partial, l.xo, l.getX()) + off.x - Mth.lerp(partial, f.xo, f.getX());
        double y = Mth.lerp(partial, l.yo, l.getY()) + off.y - Mth.lerp(partial, f.yo, f.getY());
        double z = Mth.lerp(partial, l.zo, l.getZ()) + off.z - Mth.lerp(partial, f.zo, f.getZ());
        float inv = 1F / FroggydudeEntity.MODEL_SCALE; // o poseStack já está na escala do modelo
        ps.translate(x * inv, y * inv, z * inv);
        ps.mulPose(base);
        ps.mulPose(new Quaternionf(b[3], b[4], b[5], b[6]));
        return true;
    }

    // ---------------------------------------------------------------- braços, pernas e cabeça

    /**
     * Os membros (graus, no sentido do jogador: braço X- sobe pra frente, Z+ abre pro lado; perna X+ vai pra trás;
     * cabeça X+ olha pra baixo): {braço dir. X, braço dir. Z, braço esq. X, braço esq. Z, perna dir., perna esq., cabeça}.
     * Medidos no jogador agarrado: quanto e em que ritmo cada um se debate em cada trecho do golpe.
     */
    static float[] limbs(int move, float t) {
        return switch (move) {
            case STOMP -> stomp(t);
            case PIN -> pin(t);
            case POWERHOLD -> powerhold(t);
            case BARRAGE -> barrage(t);
            case SLAM -> slam(t);
            case SWING -> swing(t);
            default -> NEUTRAL;
        };
    }

    // ---------------------------------------------------------------- (LM 13/12) o sapo reage a cada pancada

    /*
     * LM: "Há golpes no lookout3d que precisam que o froggydude aja. Como os socos que ele da na cara". Os ticks em que
     * o pé ou o punho do Lookout3D chega no corpo (medidos quadro a quadro na animação dele, tocando com o sapo):
     * o pisão a cada 12 ticks; os socos na cara do salto, um punho a cada 5 ticks, e o soco final (140); a sequência
     * de socos em pé, um a cada 4 ticks.
     */
    static final float[] STOMP_HITS = {19F, 31F, 43F, 55F, 67F, 79F, 91F};
    static final float[] PIN_HITS = {41F, 46F, 51F, 56F, 61F, 66F, 71F, 81F, 86F, 91F, 96F, 101F, 106F, 111F, 116F, 140F};
    static final float[] BARRAGE_HITS = {8F, 12F, 16F, 20F, 24F, 28F, 32F, 36F, 38F};

    @Nullable
    private static float[] hits(int move) {
        return switch (move) {
            case STOMP -> STOMP_HITS;
            case PIN -> PIN_HITS;
            case BARRAGE -> BARRAGE_HITS;
            default -> null;
        };
    }

    /** Quanto o corpo afunda no chão (blocos) no tranco de cada pancada. */
    private static float sink(int move) {
        return switch (move) {
            case STOMP -> 0.06F;
            case PIN -> 0.035F;
            default -> 0F;
        };
    }

    /**
     * O tranco agora: {força 0-1 (sobe num tick, volta em 6), lado da última pancada (+1/-1, alternando: um punho e
     * o outro), força da última (o soco final vale mais)}.
     */
    static float[] hit(int move, float t) {
        float[] h = hits(move);
        if (h == null) return new float[] {0F, 1F, 1F};
        float best = 0F;
        float side = 1F;
        float big = 1F;
        for (int i = 0; i < h.length; i++) {
            float d = t - h[i];
            if (d < 0F) break;
            side = (i % 2 == 0) ? 1F : -1F;
            big = i == h.length - 1 && move == PIN ? 1.6F : 1F;
            if (d < 7F) best = d < 1F ? d : Math.max(best, 1F - (d - 1F) / 6F);
            else best = 0F;
        }
        return new float[] {best, side, big};
    }

    /** Põe o tranco da pancada nos membros: a cabeça vira pro lado do soco ou dá o solavanco do pisão. */
    private static float[] react(int move, float t, float[] v) {
        float[] h = hit(move, t);
        float p = h[0] * h[2];
        if (p <= 0F) return v;
        float[] o = v.clone();
        switch (move) {
            case STOMP -> {
                o[6] += -28F * p; // a cabeça levanta do chão com a pancada no peito
                o[0] += 25F * p;
                o[2] += 25F * p;
                o[4] -= 20F * p; // os joelhos sobem
                o[5] -= 20F * p;
            }
            case PIN, BARRAGE -> {
                o[6] += (move == PIN ? 8F : -10F) * p; // o queixo vai junto
                o[0] += 15F * p;
                o[2] += 15F * p;
            }
            default -> {
            }
        }
        return o;
    }

    /** A cabeça virando de lado com o soco (giro em Y), alternando o lado a cada punho. */
    private static float headTurn(int move, float t) {
        if (move != PIN && move != BARRAGE) return 0F;
        float[] h = hit(move, t);
        return h[1] * (move == PIN ? 38F : 28F) * Math.min(1.3F, h[0] * h[2]);
    }

    private static final float[] NEUTRAL = {0F, 0F, 0F, 0F, 0F, 0F, 0F};
    /** Mole, deitado: os braços largados do lado. */
    private static final float[] LIMP = {0F, 11F, -12F, -11F, 0F, 0F, 0F};
    /** Mole depois da pancada no chão: os braços abertos. */
    private static final float[] SPLAT = {0F, 72F, -12F, -57F, 0F, 0F, 0F};

    private static float wave(float t, float period, float phase) {
        return Mth.sin(t * Mth.TWO_PI / period + phase);
    }

    private static float[] mix(float[] a, float[] b, float w) {
        w = Mth.clamp(w, 0F, 1F);
        w = w * w * (3F - 2F * w);
        float[] o = new float[a.length];
        for (int i = 0; i < a.length; i++) o[i] = Mth.lerp(w, a[i], b[i]);
        return o;
    }

    /** Deitado se debatendo: os braços pra cima (se protegendo), as pernas chutando, a cabeça levantando. */
    private static float[] struggleLying(float t, float armBase, float armAmp) {
        return new float[] {armBase + armAmp * wave(t, 9F, 0F), 11F + 9F * (0.5F + 0.5F * wave(t, 13F, 0F)),
                armBase + armAmp * wave(t, 9F, 2.1F), -11F - 9F * (0.5F + 0.5F * wave(t, 13F, 1F)),
                -22F + 20F * wave(t, 8F, 0F), -22F - 20F * wave(t, 8F, 0F),
                -9F - 14F * Math.max(0F, wave(t, 12.5F, 0F))};
    }

    private static float[] stomp(float t) {
        float[] up = {-100F, 11F, -100F, -11F, -12F, -17F, -9F};
        if (t < 6F) return mix(new float[] {-49F, 11F, -66F, -11F, -3F, -26F, -9F}, up, t / 6F);
        if (t < 63F) return mix(up, struggleLying(t, -115F, 18F), (t - 6F) / 4F);
        float[] late = struggleLying(t, -112F, 22F);
        late[0] = -67F + 5F * wave(t, 8F, 0F); // virado de lado: um braço embaixo, o outro se defendendo
        if (t < 99F) return late;
        return mix(late, LIMP, (t - 99F) / 7F);
    }

    private static float[] pin(float t) {
        if (t < 25F) return NEUTRAL;
        float[] fight = {-116F + 18F * wave(t, 8F, 0F), 10F, -116F + 18F * wave(t, 8F, Mth.PI), -10F,
                -8F + 25F * wave(t, 8F, 0F), -8F - 25F * wave(t, 8F, 0F), 6F + 3F * wave(t, 8F, 1F)};
        if (t < 31F) return mix(new float[] {-69F, 10F, -69F, -10F, 0F, 0F, 9F}, fight, (t - 25F) / 6F);
        if (t < 132F) return fight;
        return mix(fight, LIMP, (t - 132F) / 6F);
    }

    private static float[] powerhold(float t) {
        float[] grip = {-43F, 8F, -34F, -8F, 0F, 7F, -13F};
        if (t < 4F) return mix(NEUTRAL, grip, t / 4F);
        float[] fight = {-98F + 8F * wave(t, 8F, 0F), 10F, -75F + 40F * wave(t, 8F, 1.3F), -10F,
                -13F + 15F * wave(t, 8F, 0F), -10F - 14F * wave(t, 8F, 0F), -9F + 3F * wave(t, 8F, 0.5F)};
        if (t < 104F) return mix(grip, fight, (t - 20F) / 6F);
        float[] buckle = {-30F, 8F, -18F, -8F, -53F, -32F, 13F};
        if (t < 112F) return mix(fight, buckle, (t - 104F) / 8F);
        return mix(buckle, new float[] {6F, 8F, -9F, -8F, 0F, 0F, -6F}, (t - 112F) / 5F);
    }

    private static float[] barrage(float t) {
        float[] guard = {-95F + 8F * wave(t, 4F, 0F), 10F, -90F + 8F * wave(t, 4F, 1F), -10F, -7F, 5F,
                -8F + 4F * wave(t, 4F, 0F)};
        if (t < 26F) return mix(new float[] {-98F, 10F, -102F, -10F, -7F, 5F, 0F}, guard, t / 6F);
        float[] down = {-17F, 10F, -18F, -10F, -13F, 10F, 0F};
        if (t < 38F) return mix(guard, down, (t - 26F) / 12F);
        // o soco final: voa pra trás com os braços e as pernas pra frente
        return mix(down, new float[] {-55F, 40F, -55F, -40F, -35F, -20F, -25F}, (t - 38F) / 3F);
    }

    private static float[] slam(float t) {
        float[] grab = {-131F, 6F, -121F, -6F, -14F, 20F, -42F};
        if (t < 36.5F) return grab;
        float[] flail = {10F * wave(t, 4F, 0F), 70F + 13F * wave(t, 4F, 0F), -12F + 20F * wave(t, 4F, 1.5F),
                -58F - 13F * wave(t, 4F, 1F), 15F * wave(t, 4F, 0F), -15F * wave(t, 4F, 0F), 10F * wave(t, 4F, 2F)};
        if (t < 46F) return mix(grab, flail, (t - 36.5F) / 2F);
        if (t < 58F) return mix(flail, SPLAT, (t - 46F) / 2F);
        return mix(SPLAT, NEUTRAL, (t - 58F) / 8F);
    }

    /** As pancadas no chão do giro por cima da cabeça (ticks do golpe). */
    static final float[] SWING_HITS = {23F, 37F, 52F, 64F};

    private static float[] swing(float t) {
        if (t < 7F) return mix(NEUTRAL, new float[] {-92F, 12F, -92F, -12F, 0F, 0F, -12F}, t / 7F);
        float[] flail = {-160F + 25F * wave(t, 7F, 0F), 18F + 14F * wave(t, 7F, 0.5F), -165F + 22F * wave(t, 7F, 2F),
                -18F - 14F * wave(t, 7F, 1.5F), 0F, -25F + 38F * wave(t, 7F, 1F), -15F + 15F * wave(t, 7F, 1F)};
        if (t < 64F) {
            float hit = 0F;
            for (float h : SWING_HITS) {
                if (t >= h - 1F && t < h + 3F) hit = Math.max(hit, 1F - Math.abs(t - h) / 3F);
            }
            float[] base = mix(new float[] {-92F, 12F, -92F, -12F, 0F, 0F, -12F}, flail, (t - 7F) / 3F);
            return hit > 0F ? mix(base, new float[] {-30F, 60F, -40F, -80F, 0F, -5F, -5F}, hit) : base;
        }
        if (t < 72F) return mix(flail, SPLAT, (t - 64F) / 2F);
        return mix(SPLAT, NEUTRAL, (t - 72F) / 7F);
    }

    /**
     * Os membros no modelo (FroggydudeModel.setCustomAnimations), por cima da animação "held" (tudo reto). true = está
     * agarrado (o resto dos ajustes da cabeça não entra).
     */
    public static boolean applyLimbs(FroggydudeEntity f, AnimationProcessor<FroggydudeEntity> proc, float partial) {
        int move = f.heldMove();
        if (move == 0 || move >= 0x40 || f.level().getEntity(f.heldBy()) == null) return false;
        float t = f.heldTime(partial);
        if (move == com.froggydude.crossover.LookoutHeld.SHOTGUN) return f.getFroggyState() == com.froggydude.entity.FroggyState.DUEL && tongueBody(proc, t);
        if (body(move, t) == null) return false;
        float[] v = react(move, t, limbs(move, t));
        set(proc.getBone("right_arm"), v[0], 0F, v[1]);
        set(proc.getBone("left_arm"), v[2], 0F, v[3]);
        set(proc.getBone("right_leg"), v[4], 0F, 0F);
        set(proc.getBone("left_leg"), v[5], 0F, 0F);
        set(proc.getBone("head"), v[6], headTurn(move, t), 0F);
        return true;
    }

    /**
     * A língua viva da escopeta: é ele que joga ela (LM 28/12: "como se nem tivesse ação pelo froggydude"). Tudo sai do ângulo dela na boca:
     * pro alto, ele joga o tronco e a cabeça pra trás; na chicotada, vai todo pra frente. As pernas abertas, os braços soltos, e um tranco
     * em cada tiro que ela leva.
     */
    private static boolean tongueBody(AnimationProcessor<FroggydudeEntity> proc, float t) {
        float w = ease((t - com.froggydude.crossover.GunTongue.OUT + 2F) / 4F) * (1F - ease((t - com.froggydude.crossover.GunTongue.IN + 3F) / 4F));
        if (w <= 0F) return false;
        float up = com.froggydude.crossover.GunTongue.at(t)[1], sway = com.froggydude.crossover.GunTongue.sway(t), hit = 0F;
        for (int s : com.froggydude.crossover.LookoutHeld.GUN_SHOTS) if (t >= s) hit = Math.max(hit, Math.min(1F, (t - s) / 0.8F) * (1F - ease((t - s - 1F) / 5F)));
        float back = Mth.clamp((up - 45F) / 55F, -0.8F, 1.1F); // -0,8 = chicoteando pra frente; 1 = jogado pra trás
        float lean = -17F * back - 9F * hit, whip = Math.max(0F, -back);
        toward(proc.getBone("waist"), w, lean, -0.55F * sway, 5F * Mth.sin(t * 0.33F + 0.6F));
        toward(proc.getBone("head"), w, -com.froggydude.crossover.GunTongue.head(t) - lean * 0.6F - 12F * hit, 0.3F * sway, -0.3F * sway);
        float wave = t * 0.52F;
        toward(proc.getBone("right_arm"), w, -18F + 26F * Mth.sin(wave) + 48F * whip, 0F, 64F + 15F * Mth.sin(wave + 1.3F) + 24F * hit);
        toward(proc.getBone("left_arm"), w, -18F + 26F * Mth.sin(wave + 2.6F) + 48F * whip, 0F, -64F - 15F * Mth.sin(wave + 3.6F) - 24F * hit);
        toward(proc.getBone("right_leg"), w, 9F * back + 6F, 0F, 11F);
        toward(proc.getBone("left_leg"), w, 9F * back - 8F, 0F, -11F);
        return true;
    }

    private static float ease(float x) {
        x = Mth.clamp(x, 0F, 1F);
        return x * x * (3F - 2F * x);
    }

    /** Leva o osso da animação de agora pro ângulo pedido (graus, no sentido do json), o tanto w. */
    private static void toward(@Nullable CoreGeoBone b, float w, float x, float y, float z) {
        if (b == null) return;
        b.setRotX(Mth.lerp(w, b.getRotX(), -x * Mth.DEG_TO_RAD));
        b.setRotY(Mth.lerp(w, b.getRotY(), -y * Mth.DEG_TO_RAD));
        b.setRotZ(Mth.lerp(w, b.getRotZ(), z * Mth.DEG_TO_RAD));
    }

    /** Graus no sentido do json das animações (o do jogador); o GeckoLib guarda X e Y com o sinal trocado. */
    private static void set(@Nullable CoreGeoBone b, float x, float y, float z) {
        if (b == null) return;
        b.setRotX(-x * Mth.DEG_TO_RAD);
        b.setRotY(-y * Mth.DEG_TO_RAD);
        b.setRotZ(z * Mth.DEG_TO_RAD);
    }
}
