/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.crossover;

import com.froggydude.entity.BloodFx;
import com.froggydude.entity.FroggyState;
import com.froggydude.entity.FroggydudeEntity;
import com.froggydude.init.ModEntityTypes;
import com.mojang.logging.LogUtils;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * (v0.7.106, LM 13/12) O Lookout3D pegando o FroggyDude com os golpes do mod dele, e o sapo apanhando igual ao jogador
 * (o teste de animação que o LM pediu antes da caçada: "Froggydude acertando o lookout e você versa. Pra ver se fica
 * igual do jogador").
 *
 * O servidor só toca o ato do Lookout3D no tempo certo (o mesmo do golpe num jogador, medido: LookOutEntity.set(Act,
 * etapa) por reflexão, sem o código dele), leva ele no salto até o sapo quando o golpe começa com um, e solta o
 * sangue, a poeira e o som de cada pancada. Onde o corpo do sapo fica e como ele se debate é do cliente
 * (client.cutscene.HeldPose), pelo número do golpe e a hora em que começou (FroggydudeEntity.setHeld).
 */
@Mod.EventBusSubscriber(modid = ModEntityTypes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LookoutHeld {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** Os golpes (iguais aos do cliente, HeldPose). */
    public static final int STOMP = 1, PIN = 2, POWERHOLD = 3, BARRAGE = 4, SLAM = 5, SWING = 6, SHOTGUN = 7;
    /**
     * A escopeta: os três tiros seguidos na língua (LM 28/12: "a língua é imune a balas (só faz partículas)"), o bote do sapo e o tiro que
     * pega ele no ar (client.cutscene.LookoutGun usa os mesmos ticks).
     */
    public static final int[] GUN_SHOTS = {24, 33, 42};
    public static final int GUN_POUNCE = 69, GUN_LAST = 80;
    /** Ele está com a escopeta (nas costas): vai pros clientes junto com os atributos dele, que o jogo já manda. */
    private static final java.util.UUID ARMED = java.util.UUID.fromString("0b7d9d54-52c1-4a0e-8d1e-5f0b8f7a3c11");

    public static boolean armed(net.minecraft.world.entity.LivingEntity l) {
        var at = l.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        return at != null && at.getModifier(ARMED) != null;
    }

    public static void arm(net.minecraft.world.entity.LivingEntity l, boolean on) {
        var at = l.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        if (at == null || on == armed(l)) return;
        if (on) at.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(ARMED, "escopeta nas costas", 0D,
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION));
        else at.removeModifier(ARMED);
    }
    /**
     * O contrário (o teste "você versa"): o FroggyDude fazendo os golpes dele NO Lookout3D, com o Lookout3D ficando
     * igual ao jogador que leva esses golpes (client.cutscene.PreyPose): a marreta (derrubado de bruços, os socos nas
     * costas), a língua (laçado, erguido, puxado pra boca) e a mordida.
     */
    public static final int MARRETA = 0x41, LINGUA = 0x42, MORDIDA = 0x43;

    /** O sapo é quem bate (o Lookout3D é a vítima). */
    public static boolean froggyHits(int move) {
        return move >= 0x40;
    }

    private static final class Run {
        final ServerLevel level;
        final FroggydudeEntity froggy;
        final Mob lookout;
        final int move;
        final long start;
        /** Onde o sapo está parado (os pés) e pra onde o Lookout3D olha (do Lookout3D pro sapo, no chão). */
        final Vec3 spot;
        final Vec3 fwd;
        /** O Lookout3D no começo (salto: de onde sai) e onde termina (na frente do sapo). */
        final Vec3 from;
        final Vec3 to;
        boolean over;
        /** O último tick do roteiro que já rodou (o começo roda na hora, no start; não repete). */
        int lastT = -1;
        /** O sapo voando pra trás com o soco final da sequência de socos: de onde, até onde e em quantos ticks. */
        @Nullable
        Vec3 flyFrom;
        @Nullable
        Vec3 flyTo;
        int flyAt;
        /** O tiro jogou o sapo longe: o corpo dele agora é da física (entity.Ragdoll). */
        boolean away;

        Run(ServerLevel level, FroggydudeEntity froggy, Mob lookout, int move, Vec3 from, Vec3 to) {
            this.level = level;
            this.froggy = froggy;
            this.lookout = lookout;
            this.move = move;
            this.start = level.getGameTime();
            this.spot = froggy.position();
            Vec3 d = new Vec3(froggy.getX() - to.x, 0D, froggy.getZ() - to.z);
            this.fwd = d.lengthSqr() < 1.0E-4D ? new Vec3(0D, 0D, 1D) : d.normalize();
            this.from = from;
            this.to = to;
        }

        int t() {
            return (int) (level.getGameTime() - start);
        }
    }

    private static final List<Run> RUNS = new ArrayList<>();

    private LookoutHeld() {
    }

    /** O sapo está nas mãos de uma cena destas (o cérebro dele fica parado, FroggydudeEntity no estado DUEL). */
    public static boolean controls(FroggydudeEntity froggy) {
        for (Run r : RUNS) {
            if (r.froggy == froggy) return true;
        }
        return false;
    }

    /** Quanto tempo o golpe dura (ticks), com o sapo largado no fim. */
    public static int length(int move) {
        return switch (move) {
            case STOMP -> 150;
            case PIN -> 195;
            case POWERHOLD -> 170;
            case BARRAGE -> 75;
            case SLAM -> 80;
            case SWING -> 100;
            case SHOTGUN -> 128;
            case MARRETA -> SMASH_START + SMASH_HIT_TICKS[SMASH_HIT_TICKS.length - 1] + 20;
            case LINGUA -> EAT_SWALLOW + 15;
            case MORDIDA -> 60;
            default -> 0;
        };
    }

    /** Os ticks das pancadas de cada golpe, em ordem (a câmera de vídeo da caçada corta e treme nelas). */
    public static int[] impacts(int move) {
        return switch (move) {
            case STOMP -> new int[] {19, 31, 43, 55, 67, 79, 91};
            case PIN -> new int[] {25, 41, 46, 51, 56, 61, 66, 71, 81, 86, 91, 96, 101, 106, 111, 116, 140};
            case POWERHOLD -> new int[] {24, 40, 56, 72, 88, 106};
            case BARRAGE -> new int[] {8, 12, 16, 20, 24, 28, 32, 36, 38};
            case SLAM -> new int[] {25, 48};
            case SWING -> new int[] {23, 37, 52, 64};
            case SHOTGUN -> new int[] {GUN_SHOTS[0], GUN_SHOTS[1], GUN_SHOTS[2], GUN_LAST};
            case MARRETA -> {
                int[] at = new int[SMASH_HIT_TICKS.length + 1];
                at[0] = POUNCE_LAND;
                for (int i = 0; i < SMASH_HIT_TICKS.length; i++) at[i + 1] = SMASH_START + SMASH_HIT_TICKS[i];
                yield at;
            }
            case MORDIDA -> new int[] {BITES[0] + 6, BITES[1] + 6, BITES[2] + 6};
            default -> new int[0];
        };
    }

    /** Onde o Lookout3D fica na frente do sapo quando o golpe pega (a distância do jogador na medida). */
    public static double reach(int move) {
        return switch (move) {
            case STOMP -> 0.35D;
            case PIN -> 1.0D;
            case POWERHOLD -> 0.73D;
            case BARRAGE -> 1.03D;
            case SLAM -> 1.3D;
            case SWING -> 1.25D;
            case SHOTGUN -> 4.5D; // de perto, ele pula pra trás enquanto saca
            case MARRETA -> 4.0D;
            case LINGUA -> 5.0D;
            case MORDIDA -> 1.7D;
            default -> 1.0D;
        };
    }

    /** O golpe começa com o salto dele até o sapo (25 ticks). */
    public static boolean leaps(int move) {
        return move == PIN || move == SLAM;
    }

    /**
     * Começa um golpe do Lookout3D no sapo. O Lookout3D sai de "from" (no salto) ou já está na frente do sapo, olhando
     * pra ele. false = não deu (o mod dele mudou: sem a animação, nada acontece).
     */
    public static boolean start(ServerLevel level, FroggydudeEntity froggy, Mob lookout, int move, Vec3 from) {
        Vec3 d = new Vec3(from.x - froggy.getX(), 0D, from.z - froggy.getZ());
        Vec3 dir = d.lengthSqr() < 1.0E-4D ? new Vec3(0D, 0D, -1D) : d.normalize();
        return start(level, froggy, lookout, move, from, froggy.position().add(dir.scale(move == SHOTGUN ? Math.max(reach(move), d.length()) : reach(move))));
    }

    /** O mesmo, com o lugar onde o Lookout3D fica já escolhido. */
    static boolean start(ServerLevel level, FroggydudeEntity froggy, Mob lookout, int move, Vec3 from, Vec3 to) {
        stop(froggy);
        Run r = new Run(level, froggy, lookout, move, from, to);
        lookout.setNoAi(true);
        lookout.setNoGravity(true);
        froggy.setTarget(null);
        froggy.getNavigation().stop();
        froggy.setFroggyState(FroggyState.DUEL);
        froggy.setDuelPose(FroggydudeEntity.DUEL_STAND);
        froggy.setHeld(move, lookout.getId());
        RUNS.add(r);
        place(r, 0);
        boolean ok = switch (move) {
            case MARRETA -> act(lookout, "IDLE", 0); // de frente pro sapo: o bote derruba de costas
            case LINGUA, MORDIDA -> act(lookout, "IDLE", 0);
            case STOMP -> act(lookout, "STOMP", 0);
            case PIN -> act(lookout, "JUMP", 0);
            case POWERHOLD -> act(lookout, "POWERHOLD", 0);
            case BARRAGE -> act(lookout, "BARRAGE", 0);
            case SLAM -> act(lookout, "LEAP", 0);
            case SWING -> act(lookout, "SWING", 0);
            case SHOTGUN -> act(lookout, "IDLE", 0);
            default -> false;
        };
        if (!ok) {
            stop(froggy);
            return false;
        }
        // o tick 0 do roteiro roda agora (o evento do servidor só vê este golpe no tick seguinte)
        script(r, 0);
        r.lastT = 0;
        return true;
    }

    /** Solta o sapo (volta ao normal) e devolve o Lookout3D parado. */
    public static void stop(FroggydudeEntity froggy) {
        RUNS.removeIf(r -> {
            if (r.froggy != froggy) return false;
            end(r);
            if (r.froggy.isAlive() && r.froggy.getFroggyState() == FroggyState.DUEL) r.froggy.setFroggyState(FroggyState.IDLE);
            return true;
        });
    }

    private static void end(Run r) {
        r.froggy.setHeld(0, -1);
        if (froggyHits(r.move)) {
            r.froggy.setCaptureId(-1);
            r.froggy.setTongueLength(0F);
            r.froggy.endSmashChant();
        }
        r.froggy.setNoGravity(false);
        r.lookout.setNoGravity(false);
        if (!r.over) act(r.lookout, "IDLE", 0);
        r.over = true;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || RUNS.isEmpty()) return;
        for (Run r : new ArrayList<>(RUNS)) {
            if (!r.froggy.isAlive() || r.lookout.isRemoved() || r.froggy.level() != r.level) {
                stop(r.froggy);
                continue;
            }
            int t = r.t();
            if (r.over) {
                // golpe acabou: o sapo fica onde caiu, parado, até a cena soltar ou começar outro
                if (!r.away) hold(r.froggy, r.froggy.position());
                continue;
            }
            place(r, t);
            if (t > r.lastT) {
                for (int k = r.lastT + 1; k <= t; k++) script(r, k); // nenhum tick do roteiro fica pra trás
                r.lastT = t;
            }
            // acabou: ele fica do jeito que o golpe deixou (deitado, caído) até a cena soltar ou começar outro
            if (t >= length(r.move)) r.over = true;
        }
    }

    /** O Lookout3D (no salto ou parado na frente) e o sapo no lugar, um de frente pro outro. */
    private static void place(Run r, int t) {
        if (froggyHits(r.move)) {
            placePrey(r, t);
            return;
        }
        if (r.move == SHOTGUN) {
            placeGun(r, t);
            return;
        }
        Vec3 l = r.to;
        if (leaps(r.move) && t < 25) {
            float k = t / 25F;
            Vec3 p = r.from.lerp(r.to, k);
            l = new Vec3(p.x, p.y + 4.0D * k * (1F - k), p.z); // o arco do pulo dele
        }
        r.lookout.setPos(l.x, l.y, l.z);
        r.lookout.setDeltaMovement(Vec3.ZERO);
        r.lookout.fallDistance = 0F;
        face(r.lookout, r.spot.x - l.x, r.spot.z - l.z);
        if (r.flyFrom != null && r.flyTo != null) {
            float k = Mth.clamp((t - r.flyAt) / 14F, 0F, 1F);
            float e = 1F - (1F - k) * (1F - k) * (1F - k); // sai rápido e freia arrastando
            Vec3 p = r.flyFrom.lerp(r.flyTo, e);
            hold(r.froggy, new Vec3(p.x, p.y + 0.9D * Mth.sin(k * Mth.PI) * (1F - k), p.z));
            if (k < 1F && t % 2 == 0) {
                r.level.sendParticles(ParticleTypes.CRIMSON_SPORE, p.x, p.y + 1.0D, p.z, 6, 0.2D, 0.4D, 0.2D, 0D);
            }
        } else {
            hold(r.froggy, r.spot);
        }
        r.froggy.faceDirection(l.x - r.froggy.getX(), l.z - r.froggy.getZ());
    }

    /**
     * A escopeta: ele pula pra trás sacando e atira na língua que vem vindo; o sapo recolhe ela, dá o bote e leva o último tiro no ar,
     * na cara dele.
     */
    private static void placeGun(Run r, int t) {
        float b = Mth.clamp(t / 9F, 0F, 1F);
        double hop = r.from.distanceToSqr(r.to) > 0.25D ? 0.35D * Mth.sin(b * Mth.PI) : 0D, back = 0D;
        for (int s : GUN_SHOTS) back += 0.06D * smooth((t - s) / 3D);
        back += 0.35D * smooth((t - GUN_LAST) / 5D);
        Vec3 l = r.from.lerp(r.to, smooth(b)).add(r.fwd.scale(-back)).add(0D, hop, 0D);
        r.lookout.setPos(l.x, l.y, l.z);
        r.lookout.setDeltaMovement(Vec3.ZERO);
        r.lookout.fallDistance = 0F;
        face(r.lookout, r.fwd.x, r.fwd.z);
        if (r.away) return;
        Vec3 f = r.spot;
        r.froggy.setXRot(0F);
        r.froggy.xRotO = 0F;
        if (t > GUN_POUNCE) {
            float k = (t - GUN_POUNCE) / (float) (GUN_LAST + 2 - GUN_POUNCE);
            Vec3 at = r.to.add(r.fwd.scale(2.1D));
            f = f.lerp(at, k).add(0D, 1.5D * Mth.sin(k * Mth.PI) + 0.35D * k, 0D);
        }
        hold(r.froggy, f);
        r.froggy.faceDirection(-r.fwd.x, -r.fwd.z);
    }

    private static void hold(FroggydudeEntity f, Vec3 at) {
        f.setNoGravity(true);
        f.setPos(at.x, at.y, at.z);
        f.setDeltaMovement(Vec3.ZERO);
        f.fallDistance = 0F;
    }

    private static void face(Mob m, double dx, double dz) {
        if (dx * dx + dz * dz < 1.0E-6D) return;
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90F;
        m.setYRot(yaw);
        m.yRotO = yaw;
        m.setYBodyRot(yaw);
        m.yBodyRotO = yaw;
        m.setYHeadRot(yaw);
        m.yHeadRotO = yaw;
        m.setXRot(0F);
    }

    // ---------------------------------------------------------------- o sapo batendo (o Lookout3D é a vítima)

    /** O bote da marreta: sai de longe, voa 16 ticks e cai em cima dele, que tomba de costas (como o jogador). */
    private static final int POUNCE_FROM = 4, POUNCE_LAND = 20;
    /** A marreta começa quando o bote cai. */
    public static final int SMASH_START = POUNCE_LAND;
    /**
     * (LM 13/12: "a marretada deve ter 4 fases: Lenta, media, rápida, extremamente rápida"; depois ficou em 3) Quantas pancadas em cada
     * fase e quantos ticks cada uma leva. O ciclo da animação "smash" tem 10 ticks na velocidade 1 e desce os dois
     * punhos na metade dele; a velocidade da animação acompanha a fase (FroggydudeEntity.mainAnimSpeed).
     */
    // (LM 13/12, depois do vídeo: "remover o extremamente rápida, ficou demais. E a lenta deve ser 50% mais rápida, a
    // média só 10% mais rápida [...] e a rápida deixa como tá") lenta 12 -> 8 ticks, média 8 -> 8/1,1, rápida 5
    private static final int[] SMASH_BLOWS = {4, 5, 6};
    private static final float[] SMASH_EVERY = {8F, 8F / 1.1F, 5F};
    /** O GeckoLib só começa a contar a animação nova depois da transição do controlador. */
    private static final int SMASH_LAG = FroggydudeEntity.MAIN_BLEND;
    /** O tick (desde o começo da marreta) de cada pancada, e a velocidade da animação em cada tick. */
    public static final int[] SMASH_HIT_TICKS;
    private static final float[] SMASH_SPEED;
    /** A fase (0 = lenta ... 3 = extremamente rápida) de cada pancada. */
    private static final int[] SMASH_HIT_PHASE;

    static {
        int total = 0;
        for (int b : SMASH_BLOWS) total += b;
        int[] hits = new int[total];
        int[] phases = new int[total];
        float[] speed = new float[400];
        double cycles = 0D;
        int done = 0;
        for (int t = 0; t < speed.length; t++) {
            int phase = 0;
            for (int acc = SMASH_BLOWS[0]; phase < SMASH_BLOWS.length - 1 && done >= acc; acc += SMASH_BLOWS[++phase]) {
                // acha a fase da próxima pancada
            }
            speed[t] = 10F / SMASH_EVERY[phase];
            if (t < SMASH_LAG || done >= total) continue;
            cycles += 1D / SMASH_EVERY[phase];
            if (cycles >= done + 0.5D) {
                hits[done] = t;
                phases[done] = phase;
                done++;
            }
        }
        SMASH_HIT_TICKS = hits;
        SMASH_HIT_PHASE = phases;
        SMASH_SPEED = speed;
    }

    /** A velocidade da animação da marreta a "t" ticks do começo dela (o cliente usa a mesma tabela do servidor). */
    public static float smashSpeed(float t) {
        int i = Mth.clamp((int) t, 0, SMASH_SPEED.length - 1);
        return SMASH_SPEED[i];
    }
    /** A língua: acerta, ergue, segura lá em cima, puxa pra boca, morde e solta. */
    public static final int TONGUE_HIT = 6;
    private static final int TONGUE_UP = 26, TONGUE_PULL = 46;
    /** Chega na boca: a língua solta e ele cai de costas ali (como o jogador derrubado pra arrancar o braço). */
    public static final int TONGUE_MOUTH = 58;
    /**
     * (LM 13/12: "ele come o braço dele, o sangue jorra. Igual para o jogador") o sapo pula pro lado do ombro, crava os
     * dentes (o "arm_rip", 40 ticks: morde no 8, arranca no 22), e come o braço ("arm_eat": mordidas no 6, 29 e 52,
     * engole no 80) - os mesmos tempos do golpe no jogador (FroggyCombatGoal).
     */
    public static final int RIP_START = TONGUE_MOUTH + 10, RIP_BITE = RIP_START + 8, RIP_TEAR = RIP_START + 22;
    public static final int EAT_START = RIP_START + 40, EAT_SWALLOW = EAT_START + 80;
    private static final int[] EAT_BITES = {6, 29, 52};
    /** As mordidas (o golpe "bite": a dentada no tick 6 de cada uma). */
    public static final int[] BITES = {0, 16, 32};

    /** Onde ficam os dois nos golpes do sapo (r.spot = onde o sapo começa; r.fwd = do Lookout3D pro sapo). */
    private static void placePrey(Run r, int t) {
        Vec3 toL = r.fwd.scale(-1D); // do sapo pro Lookout3D
        Vec3 l = r.to;
        Vec3 f = r.spot;
        double ly = r.to.y;
        switch (r.move) {
            case MARRETA -> {
                // (LM 13/12: "é de barriga pra cima, como o jogador") de frente pro sapo; o bote derruba ele de costas
                // (a cabeça pra longe do sapo: o desenho, PreyPose) e o sapo cai em pé nos pés dele: a marreta desce os
                // dois punhos 1,23 bloco na frente (medido na animação "smash"), no meio do peito (o corpo vai dos pés
                // até 1,9)
                Vec3 land = l;
                if (t < POUNCE_FROM) {
                    f = r.spot;
                } else if (t < POUNCE_LAND) {
                    float k = (t - POUNCE_FROM) / (float) (POUNCE_LAND - POUNCE_FROM);
                    Vec3 p = r.spot.lerp(land, k);
                    f = new Vec3(p.x, p.y + 1.3D * Mth.sin(k * Mth.PI), p.z);
                } else {
                    f = land;
                }
                face(r.lookout, -toL.x, -toL.z); // de frente pro sapo
            }
            case LINGUA -> {
                // a distância (do sapo) e a altura dos pés dele em cada trecho
                double d = 5.0D, h = 0D;
                if (t >= TONGUE_HIT && t < TONGUE_UP) {
                    double k = smooth((t - TONGUE_HIT) / (double) (TONGUE_UP - TONGUE_HIT));
                    d = Mth.lerp(k, 5.0D, 3.2D);
                    h = Mth.lerp(k, 0D, 3.6D);
                } else if (t >= TONGUE_UP && t < TONGUE_PULL) {
                    d = 3.2D;
                    h = 3.6D + 0.12D * Mth.sin((t - TONGUE_UP) * 0.45F);
                } else if (t >= TONGUE_PULL && t < TONGUE_MOUTH) {
                    double k = smooth((t - TONGUE_PULL) / (double) (TONGUE_MOUTH - TONGUE_PULL));
                    d = Mth.lerp(k, 3.2D, 1.15D);
                    h = Mth.lerp(k, 3.6D, 0.45D);
                } else if (t >= TONGUE_MOUTH) {
                    // solto na boca: cai ali mesmo, de costas (PreyPose), e fica no chão
                    double k = Math.min(1D, (t - TONGUE_MOUTH) / 3D);
                    d = 1.15D;
                    h = 0.45D * (1D - k * k);
                }
                l = r.spot.add(toL.scale(d)).add(0D, h, 0D);
                face(r.lookout, -toL.x, -toL.z);
                // a cabeça do sapo mira o peito dele (FroggydudeModel: a cabeça sobe até -50°, o resto é a língua)
                Vec3 mouth = r.spot.add(0D, r.froggy.getBbHeight() * 0.88D, 0D);
                Vec3 chest = l.add(0D, r.lookout.getBbHeight() * 0.6D, 0D);
                Vec3 dv = chest.subtract(mouth);
                float pitch = (float) (-Mth.atan2(dv.y, Math.sqrt(dv.x * dv.x + dv.z * dv.z)) * Mth.RAD_TO_DEG);
                r.froggy.setXRot(pitch);
                r.froggy.xRotO = pitch;
                if (t >= TONGUE_MOUTH) {
                    // pula pro lado dele e fica em cima, de frente pra cabeça: a boca desce 0,88 bloco na frente
                    // (medido no "arm_rip"), no ombro esquerdo (o corpo deitado vai dos pés até 1,9; o ombro a 1,35)
                    Vec3 feet = r.spot.add(toL.scale(1.15D));
                    Vec3 left = new Vec3(-toL.z, 0D, toL.x);
                    Vec3 beside = feet.add(toL.scale(0.47D)).add(left.scale(0.35D));
                    float k = Mth.clamp((t - TONGUE_MOUTH - 2) / 8F, 0F, 1F);
                    Vec3 p = r.spot.lerp(beside, k);
                    f = new Vec3(p.x, p.y + 0.6D * Mth.sin(k * Mth.PI), p.z);
                }
                if (t >= TONGUE_HIT && t < TONGUE_MOUTH) {
                    r.froggy.setTongueLength((float) dv.length());
                    // a captura do sapo (TongueCapture) solta quem a língua segura quando o combate para: aqui quem
                    // segura é a cena, então reafirma todo tick (o valor só vai pela rede quando muda)
                    r.froggy.setCaptureId(r.lookout.getId());
                }
            }
            case MORDIDA -> {
                // cada mordida empurra ele um pouco pra trás
                double back = 0D;
                for (int b : BITES) back += 0.28D * Mth.clamp((t - b - 6) / 4D, 0D, 1D);
                l = r.to.add(toL.scale(back));
                face(r.lookout, -toL.x, -toL.z);
            }
            default -> {
            }
        }
        r.lookout.setPos(l.x, l.y, l.z);
        r.lookout.setDeltaMovement(Vec3.ZERO);
        r.lookout.fallDistance = 0F;
        hold(r.froggy, f);
        r.froggy.faceDirection(toL.x, toL.z);
    }

    private static double smooth(double k) {
        k = Mth.clamp(k, 0D, 1D);
        return k * k * (3D - 2D * k);
    }

    private static void scriptPrey(Run r, int t) {
        Vec3 toL = r.fwd.scale(-1D);
        switch (r.move) {
            case MARRETA -> {
                if (t == 0) r.froggy.setDuelPose(FroggydudeEntity.DUEL_CROUCH);
                if (t == POUNCE_FROM) {
                    r.froggy.setDuelPose(FroggydudeEntity.DUEL_POUNCE);
                    sound(r, r.froggy.position(), com.froggydude.init.ModSounds.LEAP.get(), 1.4F, 1.0F);
                }
                if (t == POUNCE_LAND) {
                    r.froggy.setDuelPose(FroggydudeEntity.DUEL_SMASH);
                    r.froggy.onSmashStart();
                    Vec3 p = r.lookout.position().add(toL.scale(0.8D));
                    sound(r, p, SoundEvents.GENERIC_BIG_FALL, 1.8F, 0.7F);
                    r.level.sendParticles(ParticleTypes.POOF, p.x, p.y + 0.2D, p.z, 12, 0.7D, 0.1D, 0.7D, 0.04D);
                }
                int last = SMASH_HIT_TICKS.length - 1;
                for (int i = 0; i <= last; i++) {
                    if (t != SMASH_START + SMASH_HIT_TICKS[i]) continue;
                    // no peito; quanto mais rápida a fase, mais alto o som (o "tai tai tai" acelerando)
                    int phase = SMASH_HIT_PHASE[i];
                    Vec3 p = r.lookout.position().add(toL.scale(1.2D)).add(0D, 0.35D, 0D);
                    BloodFx.spray(r.level, p, new Vec3(0D, 1D, 0D), 5 + 2 * phase, 0.3F + 0.05F * phase);
                    r.froggy.onSmashHit();
                    sound(r, p, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.0F, 0.7F + 0.12F * phase);
                    if (i == last) BloodFx.pool(r.level, p.add(0D, -0.3D, 0D), 1.3F);
                }
                if (t == SMASH_START + SMASH_HIT_TICKS[last] + 8) {
                    r.froggy.endSmashChant();
                    r.froggy.setDuelPose(FroggydudeEntity.DUEL_READY);
                }
            }
            case LINGUA -> {
                if (t == 0) {
                    r.froggy.setDuelPose(FroggydudeEntity.DUEL_CAPTURE);
                    r.froggy.openMouth(TONGUE_MOUTH + 4);
                    r.froggy.onTongueOut();
                }
                if (t == TONGUE_HIT) {
                    r.froggy.setCaptureId(r.lookout.getId());
                    act(r.lookout, "STUN", 0);
                    sound(r, r.lookout.position().add(0D, 1.2D, 0D), SoundEvents.SLIME_ATTACK, 1.2F, 0.7F);
                }
                if (t == TONGUE_MOUTH) {
                    r.froggy.setCaptureId(-1);
                    r.froggy.setTongueLength(0F);
                    r.froggy.setDuelPose(FroggydudeEntity.DUEL_POUNCE);
                    act(r.lookout, "IDLE", 0);
                }
                if (t == TONGUE_MOUTH + 3) {
                    Vec3 p = r.lookout.position();
                    sound(r, p, SoundEvents.GENERIC_BIG_FALL, 1.6F, 0.75F);
                    r.level.sendParticles(ParticleTypes.POOF, p.x, p.y + 0.2D, p.z, 10, 0.6D, 0.1D, 0.6D, 0.04D);
                }
                // o ombro esquerdo dele, deitado de costas (os pés a 1,15 do sapo, a cabeça pra longe)
                Vec3 left = new Vec3(-toL.z, 0D, toL.x);
                Vec3 shoulder = r.spot.add(toL.scale(1.15D + 1.35D)).add(left.scale(0.35D)).add(0D, 0.3D, 0D);
                if (t == RIP_START) {
                    r.froggy.setDuelPose(FroggydudeEntity.DUEL_ARM_RIP);
                    r.froggy.openMouth(RIP_TEAR - RIP_START + 4);
                }
                if (t == RIP_BITE) {
                    // crava os dentes no ombro
                    r.froggy.onBiteHit();
                    BloodFx.spray(r.level, shoulder, new Vec3(0D, 1D, 0D), 10, 0.3F);
                } else if (t > RIP_BITE && t < RIP_TEAR - 1 && (t - RIP_BITE) % 2 == 0) {
                    // sacode a cabeça rasgando a carne
                    BloodFx.spray(r.level, shoulder, new Vec3(0D, 1D, 0D), 4, 0.25F);
                    r.froggy.openMouth(4);
                }
                if (t == RIP_TEAR) {
                    // arrancou: o braço vai pra boca dele (PreyPose esconde do corpo; o renderer do sapo desenha na boca)
                    Vec3 mouth = r.froggy.getFacePosition(1.0F);
                    Vec3 at = shoulder.add(mouth.subtract(shoulder).scale(0.55D));
                    r.froggy.bloodBurst(at, left.add(0D, 1.6D, 0D), 60, 0.5F, 1.6F);
                    BloodFx.pool(r.level, shoulder.add(0D, -0.3D, 0D), 1.4F);
                    sound(r, shoulder, SoundEvents.PLAYER_ATTACK_CRIT, 1.2F, 0.6F);
                    sound(r, shoulder, SoundEvents.SLIME_SQUISH, 1.4F, 0.6F);
                }
                if (t > RIP_TEAR && t <= RIP_TEAR + 18 && (t - RIP_TEAR) % 2 == 0) {
                    r.froggy.spawnMouthBlood(4);
                    r.froggy.openMouth(4);
                }
                // o ombro jorrando: forte logo depois, depois em golfadas
                if (t > RIP_TEAR && (t - RIP_TEAR <= 30 ? (t - RIP_TEAR) % 2 == 0 : (t - RIP_TEAR) % 7 == 0)) {
                    float k = t - RIP_TEAR <= 30 ? 1F : 0.5F;
                    BloodFx.spray(r.level, shoulder, left.scale(0.6D).add(0D, 1D, 0D), (int) (7 * k), 0.45F * k);
                }
                if (t == EAT_START) r.froggy.setDuelPose(FroggydudeEntity.DUEL_ARM_EAT);
                for (int bite : EAT_BITES) {
                    if (t == EAT_START + bite) {
                        r.froggy.onChew();
                        r.froggy.stainMouth(com.froggydude.entity.BloodType.RED.color, 0.2F);
                    } else if (t == EAT_START + bite + 2) {
                        r.froggy.spawnMouthBlood(8);
                    } else if (t > EAT_START + bite + 4 && t <= EAT_START + bite + 19 && (t - EAT_START - bite) % 2 == 0) {
                        r.froggy.spawnMouthBlood(3);
                    }
                }
                if (t == EAT_SWALLOW) r.froggy.setDuelPose(FroggydudeEntity.DUEL_READY);
            }
            case MORDIDA -> {
                for (int b : BITES) {
                    if (t == b) r.froggy.setDuelPose(FroggydudeEntity.DUEL_BITE);
                    if (t == b + 6) {
                        Vec3 p = r.lookout.position().add(0D, 1.55D, 0D).add(r.fwd.scale(0.25D));
                        BloodFx.spray(r.level, p, new Vec3(-r.fwd.x * 0.3D, 1D, -r.fwd.z * 0.3D), 14, 0.4F);
                        r.froggy.onBiteHit();
                        sound(r, p, SoundEvents.PLAYER_ATTACK_CRIT, 0.8F, 0.8F);
                    }
                    if (t == b + 12) r.froggy.setDuelPose(FroggydudeEntity.DUEL_READY);
                }
            }
            default -> {
            }
        }
    }

    // ---------------------------------------------------------------- o roteiro de cada golpe (ticks medidos)

    private static void script(Run r, int t) {
        if (froggyHits(r.move)) {
            scriptPrey(r, t);
            return;
        }
        switch (r.move) {
            case STOMP -> {
                if (t == 2) r.froggy.setDuelPose(FroggydudeEntity.DUEL_HELD);
                if (t == 63) act(r.lookout, "STOMP", 2);
                if (t == 141) act(r.lookout, "IDLE", 0);
                // os pisões no peito (medidos na animação dele: um a cada 12 ticks, o mesmo tempo do cliente, HeldPose)
                if (t >= 19 && t <= 91 && (t - 19) % 12 == 0) hit(r, 0.3D, 0.3D, 0.6F, true);
            }
            case PIN -> {
                if (t == 25) {
                    act(r.lookout, "PIN", 0);
                    r.froggy.setDuelPose(FroggydudeEntity.DUEL_HELD);
                    thud(r, 0.4D, 1.6F);
                }
                if (t == 37) act(r.lookout, "PIN", 1);
                if (t == 77) act(r.lookout, "PIN", 2);
                if (t == 118) act(r.lookout, "PIN", 3);
                if (t == 130) act(r.lookout, "PIN", 4);
                if (t == 171) act(r.lookout, "LAUGH", 0);
                // os socos na cara: um punho a cada 5 ticks (medido), e o soco final
                if ((t >= 41 && t <= 71 || t >= 81 && t <= 116) && (t - 41) % 5 == 0) hit(r, 0.9D, 0.3D, 0.5F, false);
                if (t == 140) {
                    hit(r, 0.9D, 0.3D, 1.0F, true);
                    BloodFx.pool(r.level, at(r, 0.9D, 0.05D), 1.4F);
                }
            }
            case POWERHOLD -> {
                if (t == 1) r.froggy.setDuelPose(FroggydudeEntity.DUEL_HELD);
                if (t >= 24 && t < 104 && (t - 24) % 16 == 0) squeeze(r, 0.4F);
                if (t == 104) act(r.lookout, "POWERHOLD", 1);
                if (t == 106) {
                    squeeze(r, 1.0F);
                    BloodFx.spray(r.level, at(r, 0.3D, 1.3D), new Vec3(0D, 1D, 0D), 40, 0.6F);
                    BloodFx.pool(r.level, at(r, 0.6D, 0.05D), 1.6F);
                }
                if (t == 160) act(r.lookout, "IDLE", 0);
            }
            case BARRAGE -> {
                if (t == 6) r.froggy.setDuelPose(FroggydudeEntity.DUEL_HELD);
                if (t >= 8 && t <= 36 && (t - 8) % 4 == 0) hit(r, 1.0D, 1.4D, 0.35F, false);
                if (t == 38) {
                    hit(r, 1.0D, 1.4D, 1.0F, true);
                    r.level.playSound(null, r.froggy.getX(), r.froggy.getY(), r.froggy.getZ(), SoundEvents.GENERIC_EXPLODE,
                            SoundSource.HOSTILE, 0.8F, 1.4F);
                    // o soco final joga ele longe (a medida: ~12 blocos, em pé, arrastando)
                    r.froggy.setHeld(0, -1);
                    r.froggy.setDuelPose(FroggydudeEntity.DUEL_STAND);
                    r.flyFrom = r.spot;
                    r.flyTo = r.spot.add(r.fwd.scale(LookoutHunt.hunts(r.froggy) ? 4.5D : 12D)); // (na caçada, perto: a briga continua)
                    r.flyAt = t;
                }
                if (t == 40) act(r.lookout, "IDLE", 0);
            }
            case SLAM -> {
                if (t == 25) act(r.lookout, "SLAM", 0);
                if (t == 25) thud(r, -1.3D, 1.2F);
                if (t == 26) r.froggy.setDuelPose(FroggydudeEntity.DUEL_HELD);
                if (t == 48) slamFx(r, 1.6D, 1.0F);
                if (t == 67) act(r.lookout, "IDLE", 0);
            }
            case SHOTGUN -> {
                if (t == 0) r.froggy.setDuelPose(FroggydudeEntity.DUEL_READY);
                if (t == (int) GunTongue.OUT - 2) { // (o corpo dele inteiro se mexe com ela: client.cutscene.HeldPose)
                    r.froggy.setDuelPose(FroggydudeEntity.DUEL_HELD);
                    r.froggy.openMouth((int) (GunTongue.IN - GunTongue.OUT) + 4);
                }
                if (t == (int) GunTongue.OUT) r.froggy.onTongueOut();
                for (int s : GUN_SHOTS) if (t == s - 1) tongueShot(r, s); // (1 tick antes: é o tempo de chegar em quem assiste, junto com o clarão)
                if (t == 31 || t == 57) sound(r, r.froggy.position().add(0D, 1.6D, 0D), SoundEvents.PLAYER_ATTACK_SWEEP, 1.1F, 0.6F); // as chicotadas
                if (t == GUN_SHOTS[2] + 5) r.froggy.speak(com.froggydude.entity.voice.VoiceSituation.DOWN_LOVE_PAIN); // nem sentiu
                if (t == (int) GunTongue.IN - 1) r.froggy.setDuelPose(FroggydudeEntity.DUEL_CROUCH);
                if (t == GUN_POUNCE) {
                    r.froggy.setDuelPose(FroggydudeEntity.DUEL_POUNCE);
                    sound(r, r.froggy.position(), com.froggydude.init.ModSounds.LEAP.get(), 1.4F, 1.0F);
                }
                if (t == GUN_LAST) {
                    shot(r);
                    r.away = true;
                    r.froggy.setNoGravity(false);
                    com.froggydude.entity.Ragdoll.blast(r.froggy, flight(r.level, r.froggy.position(), r.fwd).dir, GUN_PUSH, GUN_UP, 70);
                }
            }
            case SWING -> {
                if (t == 5) r.froggy.setDuelPose(FroggydudeEntity.DUEL_HELD);
                if (t == 23 || t == 37 || t == 52 || t == 64) slamFx(r, 1.7D, t == 64 ? 1.0F : 0.75F);
                if (t == 80) act(r.lookout, "LAUGH", 0);
            }
            default -> {
            }
        }
    }

    /** Um ponto na frente do Lookout3D (na direção do sapo), a "ahead" blocos e "up" de altura. */
    private static Vec3 at(Run r, double ahead, double up) {
        return new Vec3(r.to.x + r.fwd.x * ahead, r.to.y + up, r.to.z + r.fwd.z * ahead);
    }

    /** Pancada no corpo dele (soco, pisão): sangue saindo pra cima e o som. */
    private static void hit(Run r, double ahead, double up, float power, boolean heavy) {
        Vec3 p = at(r, ahead, up);
        BloodFx.spray(r.level, p, new Vec3(r.fwd.x * 0.4D, 1D, r.fwd.z * 0.4D), heavy ? 14 : 7, 0.25F + 0.2F * power);
        sound(r, p, heavy ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.0F, 0.8F + 0.2F * power);
        if (heavy) sound(r, p, SoundEvents.IRON_GOLEM_ATTACK, 0.9F, 0.8F);
    }

    /** O empurrão da escopeta: no aberto, uns 20 blocos. */
    private static final float GUN_PUSH = 1.85F, GUN_UP = 0.68F;

    /** Pra que lado o sapo voa mais longe (a até 40 graus da linha do tiro) e quantos blocos até bater ou cair. */
    record Flight(Vec3 dir, double far) {
    }

    static Flight flight(ServerLevel level, Vec3 from, Vec3 fwd) {
        Flight best = new Flight(fwd, -1D);
        for (int deg : new int[] {0, 10, -10, 20, -20, 30, -30, 40, -40}) {
            Vec3 d = fwd.yRot(deg * Mth.DEG_TO_RAD);
            double far = flies(level, from, d);
            if (far > best.far + 1.5D) best = new Flight(d, far);
            if (best.far > 14D) break; // já é longe
        }
        return best;
    }

    /** A conta do voo (a física de uma criatura no ar), até uma parede ou o chão. */
    private static double flies(ServerLevel level, Vec3 from, Vec3 d) {
        double h = GUN_PUSH, v = GUN_UP, far = 0D;
        Vec3 p = from;
        for (int t = 0; t < 60; t++) {
            for (int k = 0; k < 3; k++) { // em pedaços: num tick ele anda quase 2 blocos
                p = p.add(d.x * h / 3D, v / 3D, d.z * h / 3D);
                if (!level.isLoaded(net.minecraft.core.BlockPos.containing(p)) || !level.noCollision(new net.minecraft.world.phys.AABB(p.x - 0.3D, p.y, p.z - 0.3D, p.x + 0.3D, p.y + 1.8D, p.z + 0.3D))) return far;
                far += h / 3D;
            }
            v = (v - 0.08D) * 0.98D;
            h *= 0.91D;
        }
        return far;
    }

    /**
     * Pra onde o Lookout3D pula enquanto saca: em volta do sapo, no ângulo mais perto de onde ele já está que tenha chão reto entre
     * os dois e caminho livre pro sapo voar longe (num mato fechado ele batia no primeiro barranco, a 4 blocos). null = aqui não dá.
     */
    @Nullable
    static Vec3 gunSpot(ServerLevel level, FroggydudeEntity froggy, Mob lookout, java.util.function.Predicate<net.minecraft.core.BlockPos> floor) {
        Vec3 u = lookout.position().subtract(froggy.position()).multiply(1D, 0D, 1D);
        if (u.lengthSqr() < 0.01D) return null;
        double len = Math.max(reach(SHOTGUN), u.length());
        u = u.normalize();
        for (int k = 0; k < 13; k++) {
            Vec3 d = u.yRot((k + 1) / 2 * 20 * (k % 2 == 0 ? 1 : -1) * Mth.DEG_TO_RAD);
            boolean flat = true;
            for (double q = -1D; q <= len + 1D && flat; q += 0.5D) {
                flat = floor.test(net.minecraft.core.BlockPos.containing(froggy.getX() + d.x * q, froggy.getY() + 0.1D, froggy.getZ() + d.z * q));
            }
            // de onde ele vai levar o tiro (placeGun: no ar, na cara do Lookout3D)
            if (flat && flight(level, froggy.position().add(d.scale(len - 2.4D)).add(0D, 1.1D, 0D), d.scale(-1D)).far > 9D) return froggy.position().add(d.scale(len));
        }
        return null;
    }

    /** O tiro pega na ponta da língua: voa pedaço, e ela nem sente. */
    private static void tongueShot(Run r, int t) {
        Vec3 mouth = r.froggy.position().add(0D, r.froggy.getBbHeight() * 0.88D, 0D).add(r.fwd.scale(-0.3D));
        float[][] line = GunTongue.points(t, (float) r.froggy.position().subtract(r.lookout.position()).horizontalDistance());
        Vec3 tip = GunTongue.world(mouth, r.fwd.scale(-1D), line[GunTongue.GOMOS]).lerp(GunTongue.world(mouth, r.fwd.scale(-1D), line[GunTongue.GOMOS - 1]), 0.5D);
        r.level.sendParticles(new net.minecraft.core.particles.ItemParticleOption(ParticleTypes.ITEM, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.PORKCHOP)),
                tip.x, tip.y, tip.z, 45, 0.22D, 0.22D, 0.22D, 0.1D);
        BloodFx.spray(r.level, tip, r.fwd.add(0D, 1.2D, 0D), 30, 0.3F, 0xD0585A);
        sound(r, tip, SoundEvents.SLIME_SQUISH, 1.4F, 1.15F);
        sound(r, tip, SoundEvents.SLIME_BLOCK_HIT, 1.2F, 0.7F);
    }

    /** O tiro pega no corpo, à queima-roupa: a carne voa pra trás dele (o som e o clarão da arma são do cliente, LookoutGun). */
    private static void shot(Run r) {
        Vec3 p = r.froggy.position().add(0D, 1.0D, 0D), away = r.fwd.add(0D, 0.45D, 0D);
        BloodFx.burst(r.level, p, away, 70, 0.75F, BloodFx.RED, r.froggy);
        BloodFx.spray(r.level, p, away, 40, 0.8F);
        sound(r, p, SoundEvents.PLAYER_ATTACK_CRIT, 1.3F, 0.6F);
        sound(r, p, SoundEvents.SLIME_SQUISH, 1.3F, 0.5F);
    }

    /** O abraço apertando: estalo e sangue saindo do corpo. */
    private static void squeeze(Run r, float power) {
        Vec3 p = at(r, 0.3D, 1.2D);
        BloodFx.spray(r.level, p, new Vec3(0D, 1D, 0D), (int) (6 + 20 * power), 0.2F + 0.3F * power);
        sound(r, p, SoundEvents.SKELETON_HURT, 0.6F + 0.4F * power, 0.6F);
        if (power >= 1F) sound(r, p, SoundEvents.PLAYER_ATTACK_CRIT, 1.2F, 0.6F);
    }

    /** O corpo batendo no chão (o giro e o erguer-e-esmagar): poeira do chão, sangue, o baque. */
    private static void slamFx(Run r, double ahead, float power) {
        Vec3 p = at(r, ahead, 0.1D);
        BlockState ground = r.level.getBlockState(net.minecraft.core.BlockPos.containing(p.x, p.y - 0.5D, p.z));
        if (!ground.isAir()) {
            r.level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), p.x, p.y, p.z, (int) (40 * power),
                    0.7D, 0.15D, 0.7D, 0.15D);
        }
        r.level.sendParticles(ParticleTypes.POOF, p.x, p.y + 0.2D, p.z, (int) (14 * power), 0.8D, 0.1D, 0.8D, 0.05D);
        r.level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, p.x, p.y + 0.1D, p.z, (int) (4 * power), 0.6D, 0.05D, 0.6D, 0.01D);
        BloodFx.spray(r.level, p.add(0D, 0.3D, 0D), new Vec3(0D, 1D, 0D), (int) (12 * power), 0.35F);
        BloodFx.pool(r.level, p, 0.9F * power);
        sound(r, p, SoundEvents.GENERIC_BIG_FALL, 1.6F, 0.75F);
        sound(r, p, SoundEvents.ANVIL_LAND, 0.35F * power, 0.5F);
    }

    /** Ele cai do salto: o baque no chão. */
    private static void thud(Run r, double ahead, float vol) {
        Vec3 p = at(r, ahead, 0.1D);
        r.level.sendParticles(ParticleTypes.POOF, p.x, p.y + 0.2D, p.z, 10, 0.6D, 0.1D, 0.6D, 0.04D);
        sound(r, p, SoundEvents.GENERIC_BIG_FALL, vol, 0.7F);
    }

    private static void sound(Run r, Vec3 p, SoundEvent s, float vol, float pitch) {
        r.level.playSound(null, p.x, p.y, p.z, s, SoundSource.HOSTILE, vol, pitch);
    }

    // ---------------------------------------------------------------- o ato do mod dele (por reflexão)

    private static boolean actWarned;

    /**
     * Toca o ato do Lookout3D: LookOutEntity.set(Act, etapa), privado; o ato vai sincronizado pra quem assiste e o
     * desenho dele toca o golpe daquela etapa. Só a animação: o resto quem faz é esta cena.
     */
    static boolean act(Entity lookout, String act, int stage) {
        try {
            Class<?> actCls = Class.forName("com.pkfl.lookout3d.entity.Act", false, lookout.getClass().getClassLoader());
            Object value = actCls.getMethod("valueOf", String.class).invoke(null, act);
            java.lang.reflect.Method set = null;
            for (Class<?> c = lookout.getClass(); c != null && set == null; c = c.getSuperclass()) {
                try {
                    set = c.getDeclaredMethod("set", actCls, int.class);
                } catch (NoSuchMethodException ignored) {
                    // sobe pra classe de cima
                }
            }
            if (set == null) throw new NoSuchMethodException("set(Act, int)");
            set.setAccessible(true);
            set.invoke(lookout, value, stage);
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            if (!actWarned) {
                actWarned = true;
                LOGGER.info("[FroggyDude] Lookout3D: sem os atos do mod dele ({})", e.toString());
            }
            return false;
        }
    }
}
