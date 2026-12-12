/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.crossover;

import com.froggydude.entity.FroggyState;
import com.froggydude.entity.FroggydudeEntity;
import com.froggydude.init.ModEntityTypes;
import com.froggydude.init.ModSounds;
import com.froggydude.network.DuelPacket;
import com.froggydude.network.ModNetwork;
import com.froggydude.world.FroggyKeeper;
import com.froggydude.world.FroggyWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;

/**
 * (v0.7.102) /froggydude vs lookout3d: o encontro do FroggyDude com o caçador do LookOut3D (só com o mod dele).
 *
 * Cena de TESTE (LM 12/12: "faça uma cena curta, do lookout3d se encontrando com o froggydude"), ~15 s, vista só por
 * quem digitou. A arena fica 12 blocos na frente dele: o FroggyDude agachado de um lado, o Lookout3D chega andando do
 * outro. Ele fareja, vira, se contorce (os estalos e gemidos da raiva de verdade, FroggyFrenzyGoal), grita, dispara
 * no galope e pula; no meio do pulo, corte seco pro preto e o título. A luta (e quem vence: DuelOdds) vem depois.
 *
 * Os dois ficam sem IA e sem levar dano durante a cena; quem manda é o tempo daqui (os ticks abaixo, que o cliente
 * também usa pra câmera: client.cutscene.DuelCamera). O Lookout3D da cena some no preto: ele é só ator.
 */
@Mod.EventBusSubscriber(modid = ModEntityTypes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LookoutDuel {

    /** Marca o Lookout3D da cena (sobrou de um mundo fechado no meio: some ao carregar). */
    public static final String TAG = "froggydude_duel";

    // ---- o roteiro (ticks desde o começo; 20 = 1 s) ----
    /** O Lookout3D anda até a marca. */
    public static final int WALK_END = 80;
    /** O FroggyDude fareja e vira pra ele. */
    public static final int SNIFF = 55, TURN = 62, TURN_END = 72;
    /** Os planos da câmera: aberto, por cima do ombro dele, close no Lookout3D, a cara do sapo, o lado da corrida. */
    public static final int SHOT2 = 70, SHOT3 = 115, SHOT4 = 150, SHOT5 = 222;
    /** O coração (o caçador chegando perto). */
    public static final int[] HEART_AT = {115, 130, 145};
    /** Contorção (2,25 s de animação), o grito, a disparada, o pulo. */
    public static final int CONTORT = 150, ROAR = 205, RUN = 222, POUNCE = 240;
    /** Corte pro preto no meio do pulo; o Lookout3D sai; o título; o FroggyDude volta ao normal; acabou. */
    public static final int CUT = 252, VANISH = 260, TITLE = 258, TITLE_END = 304, RESET = 300, END = 308;

    /** Os sons da dobra, nos mesmos ticks da raiva de verdade (FroggyFrenzyGoal). */
    private static final int[] CRACK_AT = {3, 10, 12, 18, 22, 25, 31, 37, 45, 51};
    private static final int CONTORT_SOUND_AT = 8;
    private static final int[] GRUNT_AT = {11, 45};

    /** Onde fica cada um, a partir do centro da arena (C) e da direção u (do sapo pro Lookout3D). */
    private static final double FROGGY_AT = -6.0D, LOOKOUT_FROM = 16.0D, LOOKOUT_TO = 7.0D, AHEAD = 12.0D;
    /** O Lookout3D dá uns passos pra frente quando o sapo dispara; o sapo pula de 4 blocos. */
    private static final double LOOKOUT_STEP = 0.08D, POUNCE_FROM = 4.0D, POUNCE_HEIGHT = 1.8D;

    @Nullable
    private static Run run;

    private LookoutDuel() {
    }

    private static final class Run {
        final ServerPlayer viewer;
        final ServerLevel level;
        final FroggydudeEntity froggy;
        final Mob lookout;
        final long start;
        final Vec3 center, fwd, u;
        double froggyY, lookoutY;
        boolean lookoutGone;

        Run(ServerPlayer viewer, ServerLevel level, FroggydudeEntity froggy, Mob lookout, long start, Vec3 center, Vec3 fwd) {
            this.viewer = viewer;
            this.level = level;
            this.froggy = froggy;
            this.lookout = lookout;
            this.start = start;
            this.center = center;
            this.fwd = fwd;
            this.u = new Vec3(-fwd.z, 0, fwd.x);
            this.froggyY = center.y;
            this.lookoutY = center.y;
        }

        Vec3 along(double k) {
            return center.add(u.scale(k));
        }
    }

    /** A cena está mandando nesse FroggyDude (FroggydudeEntity.tick: sem ela, ele sai do estado DUEL). */
    public static boolean controls(FroggydudeEntity froggy) {
        return run != null && run.froggy == froggy;
    }

    public static boolean running() {
        return run != null;
    }

    // ---------------------------------------------------------------- começo

    /** Começa a cena pra {@code viewer}. Devolve o motivo de não começar (null = começou). */
    @Nullable
    public static Component start(ServerPlayer viewer) {
        if (!Lookout3DCompat.loaded()) return Component.translatable("froggydude.cmd.vs.no_mod");
        if (run != null) return Component.translatable("froggydude.cmd.vs.busy");
        ServerLevel level = viewer.serverLevel();
        MinecraftServer server = level.getServer();

        float yaw = viewer.getYRot() * Mth.DEG_TO_RAD;
        Vec3 fwd = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw)).normalize();
        Vec3 base = viewer.position().add(fwd.scale(AHEAD));
        Double cy = ground(level, base.x, base.z, viewer.getY());
        if (cy == null) return Component.translatable("froggydude.cmd.vs.no_space");
        Vec3 center = new Vec3(base.x, cy, base.z);
        Vec3 u = new Vec3(-fwd.z, 0, fwd.x);
        Vec3 f0 = center.add(u.scale(FROGGY_AT)), l0 = center.add(u.scale(LOOKOUT_FROM));
        Double fy = ground(level, f0.x, f0.z, cy), ly = ground(level, l0.x, l0.z, cy);
        if (fy == null || ly == null) return Component.translatable("froggydude.cmd.vs.no_space");

        // o FroggyDude: o do mundo (um por mundo), ou um novo
        FroggydudeEntity froggy = FroggyKeeper.find(server);
        if (froggy != null) {
            FroggyState s = froggy.getFroggyState();
            if (froggy.isReviving() || !(s == FroggyState.IDLE || s == FroggyState.CHASE || s == FroggyState.TAUNT
                    || s == FroggyState.BUILD)) {
                return Component.translatable("froggydude.cmd.vs.froggy_busy");
            }
            if (froggy.level() != level) {
                if (!FroggyKeeper.bringNear(froggy, viewer, 8.0D, 20.0D, FroggyKeeper.Sight.ANY)) {
                    return Component.translatable("froggydude.cmd.vs.froggy_busy");
                }
                froggy = FroggyKeeper.find(server); // trocar de dimensão cria uma entidade nova
                if (froggy == null || froggy.level() != level) return Component.translatable("froggydude.cmd.vs.froggy_busy");
            }
            froggy.teleportTo(f0.x, fy, f0.z);
        } else {
            froggy = ModEntityTypes.FROGGYDUDE.get().create(level);
            if (froggy == null) return Component.translatable("froggydude.cmd.vs.froggy_busy");
            // sem a cutscene de entrada no meio desta (FroggyKeeper.onJoin)
            FroggyWorldData data = FroggyWorldData.get(server);
            data.introDone = true;
            data.setDirty();
            froggy.moveTo(f0.x, fy, f0.z, 0F, 0F);
            froggy.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(f0.x, fy, f0.z)), MobSpawnType.COMMAND, null, null);
            level.addFreshEntity(froggy);
        }

        // o Lookout3D: o ator da cena (o que já estiver no mundo fica onde está)
        Mob lookout = Lookout3DCompat.create(level);
        if (lookout == null) return Component.translatable("froggydude.cmd.vs.no_entity", String.valueOf(Lookout3DCompat.modId()));
        lookout.moveTo(l0.x, ly, l0.z, 0F, 0F);
        try {
            lookout.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(l0.x, ly, l0.z)), MobSpawnType.COMMAND, null, null);
        } catch (RuntimeException ignored) {
            // o mod dele pode querer coisas que a cena não tem; o ator fica do jeito que nasceu
        }
        lookout.setNoAi(true);
        lookout.setInvulnerable(true);
        lookout.setPersistenceRequired();
        lookout.setSilent(false);
        lookout.addTag(TAG);
        if (!level.addFreshEntity(lookout)) return Component.translatable("froggydude.cmd.vs.no_entity", Lookout3DCompat.idOf(lookout));

        froggy.setTarget(null);
        froggy.getNavigation().stop();
        froggy.setDuelPose(FroggydudeEntity.DUEL_CROUCH);
        froggy.setFroggyState(FroggyState.DUEL);
        ModNetwork.sendRelease(viewer); // se estava preso/pego, solta

        run = new Run(viewer, level, froggy, lookout, level.getGameTime(), center, fwd);
        run.froggyY = fy;
        run.lookoutY = ly;
        place(run, 0);
        ModNetwork.sendDuel(viewer, new DuelPacket(DuelPacket.START, froggy.getId(), lookout.getId(), run.start,
                center.x, center.y, center.z, (float) fwd.x, (float) fwd.z));
        return null;
    }

    // ---------------------------------------------------------------- a cena

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || run == null) return;
        Run r = run;
        int t = (int) (r.level.getGameTime() - r.start);
        if (!r.viewer.isAlive() || r.viewer.hasDisconnected() || r.viewer.level() != r.level || !r.froggy.isAlive()
                || r.froggy.level() != r.level || (!r.lookoutGone && r.lookout.isRemoved()) || t > END + 40) {
            finish(r);
            return;
        }
        place(r, t);
        sounds(r, t);
        if (t == VANISH && !r.lookoutGone) {
            r.lookoutGone = true;
            r.lookout.discard();
        }
        if (t == RESET) {
            r.froggy.setDuelPose(FroggydudeEntity.DUEL_CROUCH);
        }
        if (t >= END) finish(r);
    }

    /** Onde cada um está no tick {@code t}, virado pra onde, e em que pose. */
    private static void place(Run r, int t) {
        Vec3 lk = lookoutAt(r, t);
        if (!r.lookoutGone) {
            r.lookoutY = smoothGround(r.level, lk, r.lookoutY);
            setPos(r.lookout, lk.x, r.lookoutY, lk.z);
            face(r.lookout, -r.u.x, -r.u.z);
        }

        FroggydudeEntity f = r.froggy;
        Vec3 fp;
        double lift = 0D;
        if (t < RUN) {
            fp = r.along(FROGGY_AT);
        } else {
            Vec3 strike = lookoutAt(r, POUNCE).subtract(r.u.scale(POUNCE_FROM));
            if (t < POUNCE) {
                double s = (t - RUN) / (double) (POUNCE - RUN);
                fp = r.along(FROGGY_AT).lerp(strike, s * s * (3 - 2 * s) * 0.35D + s * 0.65D);
            } else if (t < CUT) {
                double s = (t - POUNCE) / (double) (CUT - POUNCE);
                fp = strike.lerp(lookoutAt(r, CUT).subtract(r.u.scale(0.8D)), s);
                lift = POUNCE_HEIGHT * Math.sin(Math.PI * Math.min(1D, s * 0.85D + 0.08D));
            } else {
                // depois do corte: no chão, onde caiu (ninguém vê; volta ao normal ali)
                fp = lookoutAt(r, CUT).subtract(r.u.scale(0.8D));
            }
        }
        r.froggyY = smoothGround(r.level, fp, r.froggyY);
        setPos(f, fp.x, r.froggyY + lift, fp.z);
        f.setDeltaMovement(Vec3.ZERO);
        f.fallDistance = 0F;

        // virado: de costas pro caminho até farejar, depois de frente pro Lookout3D
        double turn = Mth.clamp((t - TURN) / (double) (TURN_END - TURN), 0D, 1D);
        turn = turn * turn * (3 - 2 * turn);
        float from = yawOf(-r.u.x + r.fwd.x * 0.6D, -r.u.z + r.fwd.z * 0.6D), to = yawOf(r.u.x, r.u.z);
        float yaw = Mth.rotLerp((float) turn, from, to);
        f.faceDirection(-Mth.sin(yaw * Mth.DEG_TO_RAD), Mth.cos(yaw * Mth.DEG_TO_RAD));

        byte pose;
        if (t >= CUT) pose = FroggydudeEntity.DUEL_CROUCH;
        else if (t >= POUNCE) pose = FroggydudeEntity.DUEL_POUNCE;
        else if (t >= RUN) pose = FroggydudeEntity.DUEL_RUN;
        else if (t >= ROAR) pose = FroggydudeEntity.DUEL_ROAR;
        else if (t >= CONTORT) pose = FroggydudeEntity.DUEL_CONTORT;
        else pose = FroggydudeEntity.DUEL_CROUCH;
        if (f.getDuelPose() != pose) f.setDuelPose(pose);
    }

    /** O Lookout3D: anda da beira até a marca, para; quando o sapo dispara, vem uns passos pra cima dele. */
    private static Vec3 lookoutAt(Run r, int t) {
        if (t < WALK_END) {
            double s = t / (double) WALK_END;
            return r.along(Mth.lerp(s, LOOKOUT_FROM, LOOKOUT_TO));
        }
        double step = t < RUN ? 0D : Math.min(t, CUT) - RUN;
        return r.along(LOOKOUT_TO - step * LOOKOUT_STEP);
    }

    private static void sounds(Run r, int t) {
        ServerLevel lv = r.level;
        FroggydudeEntity f = r.froggy;
        // os passos pesados do caçador chegando
        if (t < WALK_END && t % 10 == 0) at(lv, r.lookout, SoundEvents.WARDEN_STEP, 1.2F, 0.7F);
        if (t >= RUN && t < CUT && (t - RUN) % 9 == 4) at(lv, r.lookout, SoundEvents.WARDEN_STEP, 1.4F, 0.6F);
        if (t == SNIFF) f.playSound(ModSounds.SNIFF.get(), 2.0F, 1.0F);
        for (int h : HEART_AT) if (t == h) at(lv, r.lookout, SoundEvents.WARDEN_HEARTBEAT, 2.0F, 0.8F);
        // a contorção (os sons da raiva de verdade, nos mesmos tempos)
        int c = t - CONTORT;
        if (c >= 0 && t < ROAR) {
            if (c == CONTORT_SOUND_AT) f.playSound(ModSounds.CONTORT.get(), 2.5F, 1.0F);
            for (int k : CRACK_AT) if (c == k) f.playSound(ModSounds.CONTORT_CRACK.get(), 1.6F, 0.9F + f.getRandom().nextFloat() * 0.2F);
            for (int g : GRUNT_AT) if (c == g) f.vocalize(ModSounds.CONTORT_GRUNT.get(), 1.6F);
        }
        if (t == ROAR) {
            f.playScream(60);
            f.playSound(ModSounds.CONTORT_CRACK.get(), 1.6F, 1.0F);
        }
        if (t == RUN) f.playSound(ModSounds.FRENZY_RUN.get(), 2.0F, 1.0F);
        if (t >= RUN && t < POUNCE && (t - RUN) % 6 == 0) f.playSound(ModSounds.GALLOP.get(), 1.5F, 1.0F);
        if (t == POUNCE) f.playSound(ModSounds.LEAP.get(), 2.0F, 1.0F);
    }

    private static void at(ServerLevel lv, Entity e, SoundEvent s, float vol, float pitch) {
        lv.playSound(null, e.getX(), e.getY(), e.getZ(), s, SoundSource.HOSTILE, vol, pitch);
    }

    // ---------------------------------------------------------------- fim

    private static void finish(Run r) {
        if (run == r) run = null;
        if (!r.lookoutGone && !r.lookout.isRemoved()) r.lookout.discard();
        r.lookoutGone = true;
        if (r.froggy.isAlive() && r.froggy.getFroggyState() == FroggyState.DUEL) {
            r.froggy.setDuelPose(FroggydudeEntity.DUEL_CROUCH);
            r.froggy.setFroggyState(FroggyState.IDLE);
        }
        if (!r.viewer.hasDisconnected()) ModNetwork.sendDuel(r.viewer, DuelPacket.end());
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) {
        if (run != null) finish(run);
    }

    /** Quem assiste não leva dano no meio da cena (está sem controle nenhum). */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (run != null && event.getEntity() == run.viewer) event.setCanceled(true);
    }

    /** Um ator que sobrou de um mundo fechado no meio da cena: some. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !event.loadedFromDisk()) return;
        if (event.getEntity().getTags().contains(TAG)) event.setCanceled(true);
    }

    // ---------------------------------------------------------------- utilidades

    /** O chão em (x, z) perto da altura {@code ref}: bloco firme com 2 de ar em cima. Null se não tiver. */
    @Nullable
    private static Double ground(ServerLevel level, double x, double z, double ref) {
        int bx = Mth.floor(x), bz = Mth.floor(z), top = Mth.floor(ref) + 6, bottom = Mth.floor(ref) - 8;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = top; y >= bottom; y--) {
            p.set(bx, y, bz);
            if (!level.getBlockState(p).isFaceSturdy(level, p, net.minecraft.core.Direction.UP)) continue;
            if (!level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()) continue;
            if (!level.getBlockState(p.above(2)).getCollisionShape(level, p.above(2)).isEmpty()) continue;
            if (!level.getFluidState(p.above()).isEmpty()) continue;
            return (double) (y + 1);
        }
        return null;
    }

    /** O chão debaixo de {@code at}, suavizado (sem pulo de um bloco num tick só); sem chão, fica na altura de antes. */
    private static double smoothGround(ServerLevel level, Vec3 at, double prev) {
        Double g = ground(level, at.x, at.z, prev);
        if (g == null) return prev;
        return Math.abs(g - prev) <= 0.05D ? g : prev + Mth.clamp(g - prev, -0.35D, 0.35D);
    }

    private static void setPos(Entity e, double x, double y, double z) {
        e.setPos(x, y, z);
    }

    private static float yawOf(double dx, double dz) {
        return (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90F;
    }

    private static void face(Mob m, double dx, double dz) {
        float yaw = yawOf(dx, dz);
        m.setYRot(yaw);
        m.yRotO = yaw;
        m.setYBodyRot(yaw);
        m.yBodyRotO = yaw;
        m.setYHeadRot(yaw);
        m.yHeadRotO = yaw;
        m.setXRot(0F);
    }
}
