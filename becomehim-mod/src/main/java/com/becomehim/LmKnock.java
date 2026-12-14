package com.becomehim;

import com.becomehim.network.LmNetwork;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.FlyingAnimal;

import javax.annotation.Nullable;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Derrubado: quem leva o golpe do FroggyDude cai de lado, fica no chão e levanta rolando
 * (medido nos vídeos: cai em ~0,13 s, fica ~1,4 s, levanta em ~0,45 s - o mesmo do
 * "knockdown" do Epic Fight). Vale pra mob e pra jogador (o amigo também cai).
 * O servidor conta o tempo e trava quem está no chão; quem vê recebe o estado e desenha.
 */
public final class LmKnock {

    /** Caindo de lado. */
    public static final int FALL = 3;
    /** No chão (o normal; os socos e a mordida seguram mais tempo). */
    public static final int DOWN = 28;
    /** Levantando rolando. */
    public static final int ROLL = 9;

    private static final UUID SLOW_ID = UUID.fromString("0c6f2d61-8f3a-4c55-b7a2-3e9b1d4c7a90");

    /**
     * Um derrubado: idade em ticks, quanto tempo fica no chão, pra que lado caiu, o rumo do
     * corpo e se caiu de costas (cara pro céu) em vez de de lado.
     */
    public static final class State {
        public int age;
        public int down;
        public final int side;
        /** O rumo do corpo deitado (arrastado pela boca, vai virando com quem segura). */
        public float yaw;
        public final boolean back;

        public State(int age, int down, int side, float yaw, boolean back) {
            this.age = age;
            this.down = down;
            this.side = side;
            this.yaw = yaw;
            this.back = back;
        }

        public int total() {
            return FALL + down + ROLL;
        }

        public boolean done() {
            return age >= total();
        }

        /** Ainda caindo ou deitado (o levantar rolando já solta o corpo). */
        public boolean lying() {
            return age < FALL + down;
        }

        /**
         * Quanto o corpo está tombado, em graus, de 0 (em pé) a 90 (deitado); no levantar
         * continua girando pro mesmo lado até dar a volta (90 -> 360).
         */
        public float angle(float partial) {
            float t = age + partial;
            float a;
            if (t < FALL) {
                float k = t / FALL;
                a = 90F * k * k;
            } else if (t < FALL + down) {
                a = 90F;
            } else {
                float k = Mth.clamp((t - FALL - down) / ROLL, 0F, 1F);
                a = 90F + 270F * (k * k * (3F - 2F * k));
            }
            return a;
        }
    }

    private static final Map<LivingEntity, State> SERVER = new IdentityHashMap<>();

    private LmKnock() {
    }

    /** Dá pra derrubar? (bicho voador e chefão não caem de lado no ar). */
    public static boolean canKnock(LivingEntity e) {
        if (!e.isAlive() || e.isNoGravity() || e.isPassenger() || e.isVehicle()) return false;
        if (e instanceof EnderDragon || e instanceof WitherBoss || e instanceof Ghast || e instanceof Phantom
                || e instanceof Bat || e instanceof FlyingAnimal) return false;
        if (e instanceof ServerPlayer p && (p.isSpectator() || p.isCreative() || p.isFallFlying())) return false;
        return true;
    }

    /**
     * Servidor: derruba (ou, se já está no chão, segura lá pelo menos mais "down" ticks).
     * from = quem bateu (cai pro lado de fora do golpe).
     */
    public static void knock(LivingEntity victim, Entity from, int down) {
        start(victim, from, down, false);
    }

    /**
     * Servidor: derruba de costas (a queda do céu: a vítima cai deitada de costas na hora e ele
     * senta no peito dela). O corpo deita na direção de quem caiu em cima.
     */
    public static void knockBack(LivingEntity victim, Entity from, int down) {
        start(victim, from, down, true);
    }

    /**
     * (0.7.4) Servidor: derruba de barriga pra cima com os pés pro lado de quem bate (a marreta). Já deitado de
     * costas, vira pra esse lado também.
     */
    public static void knockBackFeet(LivingEntity victim, Entity from, int down) {
        State s = start(victim, from, down, true);
        if (s == null || !s.back) return;
        float want = backYaw(victim, from) + 180F;
        if (Math.abs(Mth.wrapDegrees(s.yaw - want)) > 1F) {
            s.yaw = want;
            LmNetwork.sendKnock(victim, s);
        }
    }

    /**
     * Servidor: agarrado pela boca. Deita (de costas, ou de lado o bicho de quatro) com o corpo no
     * rumo de quem segura; o "steer" de cada tick mantém no chão enquanto segurar.
     */
    public static State grab(LivingEntity victim, Entity from, float holderYaw) {
        State s = start(victim, from, 20, upright(victim));
        if (s == null) return null;
        s.yaw = s.back ? holderYaw : holderYaw + 180F;
        LmNetwork.sendKnock(victim, s);
        return s;
    }

    /** Servidor, todo tick de quem segura: o rumo novo e continua no chão pelo menos "keep" ticks. */
    public static void steer(LivingEntity victim, float yaw, int keep) {
        State s = SERVER.get(victim);
        if (s == null || !s.lying()) return;
        s.yaw = yaw;
        int want = s.age + keep - FALL;
        if (want > s.down) s.down = want;
    }

    /** Servidor: soltou (ou arremessou): fica deitado mais "down" ticks e levanta rolando. */
    public static void letGo(LivingEntity victim, int down) {
        State s = SERVER.get(victim);
        if (s == null || !s.lying()) return;
        s.down = Math.max(0, s.age - FALL) + down;
        LmNetwork.sendKnock(victim, s);
    }

    @Nullable
    private static State start(LivingEntity victim, Entity from, int down, boolean back) {
        if (victim.level().isClientSide() || !canKnock(victim)) return null;
        State s = SERVER.get(victim);
        if (s != null && s.lying()) {
            int want = s.age + down - FALL;
            if (want > s.down) s.down = want;
        } else {
            s = back ? new State(0, down, 1, backYaw(victim, from), true)
                    : new State(0, down, sideAwayFrom(victim, from), victim.yBodyRot, false);
            SERVER.put(victim, s);
            slow(victim, true);
        }
        LmNetwork.sendKnock(victim, s);
        return s;
    }

    /** Corpo em pé (gente, zumbi, aldeão, creeper...) cai de costas; bicho de quatro cai de lado. */
    public static boolean upright(LivingEntity e) {
        return e.getBbHeight() >= e.getBbWidth() * 2.4F;
    }

    /** De costas: o rumo do corpo é o de costas pra quem caiu em cima (a cabeça deita pro lado dele). */
    public static float backYaw(LivingEntity victim, Entity from) {
        double dx = victim.getX() - from.getX(), dz = victim.getZ() - from.getZ();
        if (dx * dx + dz * dz < 1.0E-4D) return victim.yBodyRot;
        return (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90F;
    }

    public static State get(LivingEntity e) {
        return SERVER.get(e);
    }

    public static boolean lying(LivingEntity e) {
        State s = SERVER.get(e);
        return s != null && s.lying();
    }

    /** Servidor, todo tick do mundo: conta o tempo, segura no lugar e solta quem levantou. */
    public static void tick(ServerLevel level) {
        Iterator<Map.Entry<LivingEntity, State>> it = SERVER.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<LivingEntity, State> en = it.next();
            LivingEntity e = en.getKey();
            if (e.level() != level) continue;
            State s = en.getValue();
            s.age++;
            if (!e.isAlive() || e.isRemoved() || s.done()) {
                slow(e, false);
                it.remove();
                continue;
            }
            hold(e, s);
        }
    }

    private static void hold(LivingEntity e, State s) {
        // o corpo não vira no chão (quem desenha tomba em volta do rumo da queda)
        e.setYRot(s.yaw);
        e.setYBodyRot(s.yaw);
        e.setYHeadRot(s.yaw);
        if (!s.lying()) return;
        if (e instanceof Mob m) {
            m.getNavigation().stop();
            m.setXxa(0F);
            m.setZza(0F);
            m.setJumping(false);
            if (m instanceof Creeper c) c.setSwellDir(-1);
        }
    }

    /** Sem andar enquanto está no chão (a física continua: o empurrão do golpe ainda leva). */
    private static void slow(LivingEntity e, boolean on) {
        AttributeInstance speed = e.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        if (speed.getModifier(SLOW_ID) != null) speed.removeModifier(SLOW_ID);
        if (on) speed.addTransientModifier(new AttributeModifier(SLOW_ID, "BecomeHim derrubado", -1D,
                AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    /** Alguém passou a ver esse bicho: se está derrubado, conta pra ele. */
    public static void sendTo(ServerPlayer viewer, Entity target) {
        if (target instanceof LivingEntity e) {
            State s = SERVER.get(e);
            if (s != null) LmNetwork.sendKnockTo(viewer, e, s);
        }
    }

    public static void forget(Entity e) {
        if (e instanceof LivingEntity le && SERVER.remove(le) != null) slow(le, false);
    }

    public static void clear() {
        SERVER.clear();
    }

    /** O lado pra onde cai: pra longe de quem bateu (pela direita ou esquerda do corpo). */
    public static int sideAwayFrom(LivingEntity victim, Entity from) {
        if (from == null) return victim.getRandom().nextBoolean() ? 1 : -1;
        float yaw = victim.yBodyRot * Mth.DEG_TO_RAD;
        // direita do corpo
        double rx = -Mth.cos(yaw), rz = -Mth.sin(yaw);
        double dx = victim.getX() - from.getX(), dz = victim.getZ() - from.getZ();
        return dx * rx + dz * rz >= 0D ? 1 : -1;
    }
}
